
import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';

import { API_URL } from '../api.config';

import {
  FormationFormateur,
  EtudiantInscrit
} from './espace-formateur.models';

@Injectable({ providedIn: 'root' })
export class EspaceFormateurService {

  private readonly http = inject(HttpClient);
  private readonly url = `${API_URL}/formateur`;

  mesFormations(): Observable<FormationFormateur[]> {
    return this.http.get<FormationFormateur[]>(
      `${this.url}/formations`
    );
  }

  etudiantsInscrits(): Observable<EtudiantInscrit[]> {
    return this.http.get<EtudiantInscrit[]>(
      `${this.url}/etudiants`
    );
  }
}
