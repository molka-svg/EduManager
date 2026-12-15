import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';

import { API_URL } from '../api.config';
import {
  Compte,
  CreationCompte,
  FiltresComptes,
  ModificationCompte,
  PageReponse,
  ResumeComptes,
} from './comptes.models';

/** Appels à l'API de gestion des comptes (réservée à l'administrateur). */
@Injectable({ providedIn: 'root' })
export class ComptesService {
  private readonly http = inject(HttpClient);
  private readonly url = `${API_URL}/admin/comptes`;

  lister(filtres: FiltresComptes): Observable<PageReponse<Compte>> {
    let params = new HttpParams().set('page', filtres.page).set('taille', filtres.taille);
    if (filtres.recherche.trim()) params = params.set('recherche', filtres.recherche.trim());
    if (filtres.role) params = params.set('role', filtres.role);
    if (filtres.actif) params = params.set('actif', filtres.actif);
    return this.http.get<PageReponse<Compte>>(this.url, { params });
  }

  resume(): Observable<ResumeComptes> {
    return this.http.get<ResumeComptes>(`${this.url}/resume`);
  }

  creer(compte: CreationCompte): Observable<Compte> {
    return this.http.post<Compte>(this.url, compte);
  }

  modifier(id: string, compte: ModificationCompte): Observable<Compte> {
    return this.http.put<Compte>(`${this.url}/${id}`, compte);
  }

  changerStatut(id: string, actif: boolean): Observable<Compte> {
    return this.http.patch<Compte>(`${this.url}/${id}/statut`, { actif });
  }

  reinitialiserMotDePasse(id: string, motDePasse: string): Observable<void> {
    return this.http.put<void>(`${this.url}/${id}/mot-de-passe`, { motDePasse });
  }
}

/** Mot de passe provisoire aléatoire : 12 caractères, au moins une lettre et un chiffre. */
export function genererMotDePasse(): string {
  const lettres = 'abcdefghijkmnpqrstuvwxyzABCDEFGHJKLMNPQRSTUVWXYZ'; // sans l, o, I, O (confusions)
  const chiffres = '23456789';                                         // sans 0 et 1
  const tous = lettres + chiffres;
  const aleatoire = new Uint32Array(12);
  crypto.getRandomValues(aleatoire);
  const caracteres = Array.from(aleatoire, (n, i) =>
    i === 0 ? lettres[n % lettres.length] : i === 1 ? chiffres[n % chiffres.length] : tous[n % tous.length],
  );
  // On mélange pour que la lettre et le chiffre garantis ne soient pas toujours au début
  for (let i = caracteres.length - 1; i > 0; i--) {
    const j = aleatoire[i] % (i + 1);
    [caracteres[i], caracteres[j]] = [caracteres[j], caracteres[i]];
  }
  return caracteres.join('');
}
