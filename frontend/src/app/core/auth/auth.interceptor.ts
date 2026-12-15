import { HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { catchError, throwError } from 'rxjs';

import { API_URL } from '../api.config';
import { AuthService } from './auth.service';

/**
 * Ajoute le jeton JWT à chaque appel de notre API
 * et déconnecte l'utilisateur si l'API répond 401 (jeton expiré ou invalide).
 */
export const authInterceptor: HttpInterceptorFn = (requete, suivant) => {
  const auth = inject(AuthService);
  const versNotreApi = requete.url.startsWith(API_URL);
  const jeton = auth.jeton;

  const requeteFinale =
    versNotreApi && jeton
      ? requete.clone({ setHeaders: { Authorization: `Bearer ${jeton}` } })
      : requete;

  return suivant(requeteFinale).pipe(
    catchError((erreur: HttpErrorResponse) => {
      const estConnexion = requete.url.endsWith('/auth/connexion');
      if (versNotreApi && erreur.status === 401 && !estConnexion && auth.estConnecte()) {
        auth.deconnecter('expiree');
      }
      return throwError(() => erreur);
    }),
  );
};
