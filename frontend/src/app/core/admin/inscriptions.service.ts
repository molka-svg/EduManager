import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';

import { API_URL } from '../api.config';
import { TelechargementService, nomAvecDate } from '../telechargement.service';
import { PageReponse } from './commun.models';
import { FiltresInscriptions, FormationOption, Inscription, StatsInscriptions } from './inscriptions.models';

/** Appels à /api/admin/inscriptions (BF-40 à BF-46). */
@Injectable({ providedIn: 'root' })
export class InscriptionsService {
  private readonly http = inject(HttpClient);
  private readonly telechargements = inject(TelechargementService);
  private readonly url = `${API_URL}/admin/inscriptions`;

  lister(f: FiltresInscriptions): Observable<PageReponse<Inscription>> {
    const params = this.parametres(f).set('page', f.page).set('taille', f.taille);
    return this.http.get<PageReponse<Inscription>>(this.url, { params });
  }

  /** BF-70 : export CSV de la liste, avec les filtres affichés (toutes les pages). */
  exporter(f: FiltresInscriptions): Observable<void> {
    return this.telechargements.telecharger(`${this.url}/export`, nomAvecDate('inscriptions', 'csv'), this.parametres(f));
  }

  private parametres(f: FiltresInscriptions): HttpParams {
    let params = new HttpParams();
    if (f.recherche.trim()) params = params.set('recherche', f.recherche.trim());
    if (f.formationId) params = params.set('formationId', f.formationId);
    if (f.etudiantId) params = params.set('etudiantId', f.etudiantId);
    if (f.statut) params = params.set('statut', f.statut);
    return params;
  }

  stats(): Observable<StatsInscriptions> {
    return this.http.get<StatsInscriptions>(`${this.url}/stats`);
  }

  formations(): Observable<FormationOption[]> {
    return this.http.get<FormationOption[]>(`${this.url}/formations`);
  }

  inscrire(etudiantId: string, formationId: string): Observable<Inscription> {
    return this.http.post<Inscription>(this.url, { etudiantId, formationId });
  }

  annuler(id: string): Observable<Inscription> {
    return this.http.patch<Inscription>(`${this.url}/${id}/annulation`, {});
  }
}
