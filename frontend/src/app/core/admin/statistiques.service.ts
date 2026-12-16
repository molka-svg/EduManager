import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';

import { API_URL } from '../api.config';
import { Statistiques } from './statistiques.models';

@Injectable({ providedIn: 'root' })
export class StatistiquesService {
  private readonly http = inject(HttpClient);

  charger(): Observable<Statistiques> {
    return this.http.get<Statistiques>(`${API_URL}/admin/statistiques`);
  }
}
