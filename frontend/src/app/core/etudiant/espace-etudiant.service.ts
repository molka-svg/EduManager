import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';

import { PageReponse } from '../admin/commun.models';
import { API_URL } from '../api.config';
import { TelechargementService } from '../telechargement.service';
import {
  FiltresCatalogue,
  FormationCatalogue,
  FormationDetail,
  MesNotes,
  MonInscription,
  TableauDeBordEtudiant,
} from './espace-etudiant.models';

/**
 * Appels à /api/etudiant. Aucun identifiant d'étudiant n'est envoyé :
 * le backend le lit dans le jeton JWT (RG-06).
 */
@Injectable({ providedIn: 'root' })
export class EspaceEtudiantService {
  private readonly http = inject(HttpClient);
  private readonly telechargements = inject(TelechargementService);
  private readonly url = `${API_URL}/etudiant`;

  /** BF-71 : mon relevé de notes en PDF. */
  releve(nomFichier: string): Observable<void> {
    return this.telechargements.telecharger(`${this.url}/notes/releve`, nomFichier);
  }

  tableauDeBord(): Observable<TableauDeBordEtudiant> {
    return this.http.get<TableauDeBordEtudiant>(`${this.url}/tableau-de-bord`);
  }

  catalogue(f: FiltresCatalogue): Observable<PageReponse<FormationCatalogue>> {
    let params = new HttpParams().set('page', f.page).set('taille', f.taille).set('tri', f.tri);
    if (f.recherche.trim()) params = params.set('recherche', f.recherche.trim());
    if (f.categorie) params = params.set('categorie', f.categorie);
    if (f.prixMax) params = params.set('prixMax', f.prixMax);
    if (f.periode === 'a-venir') params = params.set('aVenir', true);
    if (f.disponibles) params = params.set('disponibles', true);
    return this.http.get<PageReponse<FormationCatalogue>>(`${this.url}/formations`, { params });
  }

  categories(): Observable<string[]> {
    return this.http.get<string[]>(`${this.url}/formations/categories`);
  }

  formation(id: string): Observable<FormationDetail> {
    return this.http.get<FormationDetail>(`${this.url}/formations/${encodeURIComponent(id)}`);
  }

  mesInscriptions(): Observable<MonInscription[]> {
    return this.http.get<MonInscription[]>(`${this.url}/inscriptions`);
  }

  inscrire(formationId: string): Observable<MonInscription> {
    return this.http.post<MonInscription>(`${this.url}/inscriptions`, { formationId });
  }

  annuler(inscriptionId: string): Observable<MonInscription> {
    return this.http.patch<MonInscription>(
      `${this.url}/inscriptions/${encodeURIComponent(inscriptionId)}/annulation`, {});
  }

  mesNotes(): Observable<MesNotes> {
    return this.http.get<MesNotes>(`${this.url}/notes`);
  }
}
