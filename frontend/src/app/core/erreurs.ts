import { HttpErrorResponse } from '@angular/common/http';

import { ErreurApi } from './auth/auth.models';

/** Transforme une erreur HTTP en message compréhensible pour l'utilisateur. */
export function messageErreur(erreur: unknown): string {
  if (erreur instanceof HttpErrorResponse) {
    if (erreur.status === 0) {
      return 'Impossible de joindre le serveur. Vérifiez que le backend est démarré.';
    }
    const corps = erreur.error as Partial<ErreurApi> | null;
    if (corps?.message) return corps.message;
    if (erreur.status === 403) return "Vous n'avez pas les droits pour cette action.";
  }
  return 'Une erreur inattendue est survenue. Réessayez dans un instant.';
}

/** Messages d'erreur par champ renvoyés par l'API (validation). */
export function erreursChamps(erreur: unknown): Record<string, string> {
  if (erreur instanceof HttpErrorResponse) {
    return (erreur.error as Partial<ErreurApi> | null)?.erreurs ?? {};
  }
  return {};
}
