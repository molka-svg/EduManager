import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';

import { API_URL } from '../api.config';
import { PageReponse } from './commun.models';
import { Etudiant, EtudiantRequete, FicheEtudiant, FiltresEtudiants, StatsEtudiants } from './etudiants.models';

/** Appels à /api/admin/etudiants (BF-10 à BF-16). */
@Injectable({ providedIn: 'root' })
export class EtudiantsService {
  private readonly http = inject(HttpClient);
  private readonly url = `${API_URL}/admin/etudiants`;

  lister(f: FiltresEtudiants): Observable<PageReponse<Etudiant>> {
    let params = new HttpParams().set('page', f.page).set('taille', f.taille).set('tri', f.tri);
    if (f.recherche.trim()) params = params.set('recherche', f.recherche.trim());
    if (f.niveau) params = params.set('niveau', f.niveau);
    if (f.statut) params = params.set('statut', f.statut);
    return this.http.get<PageReponse<Etudiant>>(this.url, { params });
  }

  stats(): Observable<StatsEtudiants> {
    return this.http.get<StatsEtudiants>(`${this.url}/stats`);
  }

  fiche(id: string): Observable<FicheEtudiant> {
    return this.http.get<FicheEtudiant>(`${this.url}/${id}`);
  }

  creer(etudiant: EtudiantRequete): Observable<Etudiant> {
    return this.http.post<Etudiant>(this.url, etudiant);
  }

  modifier(id: string, etudiant: EtudiantRequete): Observable<Etudiant> {
    return this.http.put<Etudiant>(`${this.url}/${id}`, etudiant);
  }

  supprimer(id: string): Observable<void> {
    return this.http.delete<void>(`${this.url}/${id}`);
  }
}
