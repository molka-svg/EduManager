import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';

import { API_URL } from '../api.config';
import { PageReponse } from './commun.models';
import { FicheFormateur, Formateur, FormateurRequete, FiltresFormateurs, StatsFormateurs } from './formateurs.models';

/** Appels à /api/admin/formateurs (BF-20 à BF-25). */
@Injectable({ providedIn: 'root' })
export class FormateursService {
  private readonly http = inject(HttpClient);
  private readonly url = `${API_URL}/admin/formateurs`;

  lister(f: FiltresFormateurs): Observable<PageReponse<Formateur>> {
    let params = new HttpParams().set('page', f.page).set('taille', f.taille);
    if (f.recherche.trim()) params = params.set('recherche', f.recherche.trim());
    if (f.specialite) params = params.set('specialite', f.specialite);
    if (f.statut) params = params.set('statut', f.statut);
    return this.http.get<PageReponse<Formateur>>(this.url, { params });
  }

  stats(): Observable<StatsFormateurs> {
    return this.http.get<StatsFormateurs>(`${this.url}/stats`);
  }

  fiche(id: string): Observable<FicheFormateur> {
    return this.http.get<FicheFormateur>(`${this.url}/${id}`);
  }

  creer(formateur: FormateurRequete): Observable<Formateur> {
    return this.http.post<Formateur>(this.url, formateur);
  }

  modifier(id: string, formateur: FormateurRequete): Observable<Formateur> {
    return this.http.put<Formateur>(`${this.url}/${id}`, formateur);
  }

  supprimer(id: string): Observable<void> {
    return this.http.delete<void>(`${this.url}/${id}`);
  }
}
