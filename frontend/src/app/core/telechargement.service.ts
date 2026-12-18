import { HttpClient, HttpErrorResponse, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable, catchError, from, map, switchMap, throwError } from 'rxjs';

/**
 * Téléchargement d'un fichier produit par l'API (export CSV, relevé PDF).
 * On passe par HttpClient (et non par un simple lien) pour que l'intercepteur ajoute
 * le jeton JWT : un lien <a href> n'enverrait pas l'en-tête Authorization.
 */
@Injectable({ providedIn: 'root' })
export class TelechargementService {
  private readonly http = inject(HttpClient);

  telecharger(url: string, nomFichier: string, params?: HttpParams): Observable<void> {
    return this.http.get(url, { params, responseType: 'blob' }).pipe(
      map((fichier) => enregistrer(fichier, nomFichier)),
      // En cas d'erreur, le corps est un Blob : on le relit en JSON pour retrouver le message de l'API
      catchError((e: unknown) => {
        if (e instanceof HttpErrorResponse && e.error instanceof Blob) {
          return from(e.error.text()).pipe(
            switchMap((texte) => throwError(() => new HttpErrorResponse({
              error: lireJson(texte), status: e.status, statusText: e.statusText, url: e.url ?? undefined,
            }))),
          );
        }
        return throwError(() => e);
      }),
    );
  }
}

/** "etudiants" -> "etudiants-2026-12-18.csv" (date du jour, heure locale). */
export function nomAvecDate(base: string, extension: string): string {
  const d = new Date();
  const jour = `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`;
  return `${base}-${jour}.${extension}`;
}

/** "Léa", "Dupont" -> "releve-notes-lea-dupont.pdf" */
export function nomReleve(prenom: string, nom: string): string {
  const texte = `${prenom}-${nom}`.normalize('NFD').replace(/\p{M}/gu, '').toLowerCase()
    .replace(/[^a-z0-9]+/g, '-').replace(/^-+|-+$/g, '');
  return `releve-notes${texte ? '-' + texte : ''}.pdf`;
}

/** Propose le fichier au navigateur, comme un téléchargement classique. */
function enregistrer(fichier: Blob, nom: string): void {
  const url = URL.createObjectURL(fichier);
  const lien = document.createElement('a');
  lien.href = url;
  lien.download = nom;
  document.body.appendChild(lien);
  lien.click();
  lien.remove();
  // Laisse au navigateur le temps de démarrer le téléchargement avant de libérer la mémoire
  setTimeout(() => URL.revokeObjectURL(url), 1000);
}

function lireJson(texte: string): unknown {
  try {
    return JSON.parse(texte);
  } catch {
    return null;
  }
}
