import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';

import { API_URL } from '../api.config';
import { PageReponse } from './commun.models';
import {
  FicheFormation,
  FiltresFormations,
  FormateurOption,
  Formation,
  FormationRequete,
  StatsFormations,
} from './formations.models';

/** Appels à /api/admin/formations (BF-30 à BF-37, BF-53, BF-55). */
@Injectable({ providedIn: 'root' })
export class FormationsService {
  private readonly http = inject(HttpClient);
  private readonly url = `${API_URL}/admin/formations`;

  lister(f: FiltresFormations): Observable<PageReponse<Formation>> {
    let params = new HttpParams().set('page', f.page).set('taille', f.taille).set('tri', f.tri);
    if (f.recherche.trim()) params = params.set('recherche', f.recherche.trim());
    if (f.categorie) params = params.set('categorie', f.categorie);
    if (f.statut) params = params.set('statut', f.statut);
    if (f.formateurId) params = params.set('formateurId', f.formateurId);
    if (f.prixMin !== '') params = params.set('prixMin', f.prixMin);
    if (f.prixMax !== '') params = params.set('prixMax', f.prixMax);
    if (f.debutDu) params = params.set('debutDu', f.debutDu);
    if (f.debutAu) params = params.set('debutAu', f.debutAu);
    return this.http.get<PageReponse<Formation>>(this.url, { params });
  }

  stats(): Observable<StatsFormations> {
    return this.http.get<StatsFormations>(`${this.url}/stats`);
  }

  formateurs(): Observable<FormateurOption[]> {
    return this.http.get<FormateurOption[]>(`${this.url}/formateurs`);
  }

  fiche(id: string): Observable<FicheFormation> {
    return this.http.get<FicheFormation>(`${this.url}/${id}`);
  }

  creer(formation: FormationRequete): Observable<Formation> {
    return this.http.post<Formation>(this.url, formation);
  }

  modifier(id: string, formation: FormationRequete): Observable<Formation> {
    return this.http.put<Formation>(`${this.url}/${id}`, formation);
  }

  archiver(id: string): Observable<Formation> {
    return this.http.patch<Formation>(`${this.url}/${id}/archivage`, {});
  }

  desarchiver(id: string): Observable<Formation> {
    return this.http.patch<Formation>(`${this.url}/${id}/desarchivage`, {});
  }

  supprimer(id: string): Observable<void> {
    return this.http.delete<void>(`${this.url}/${id}`);
  }
}
