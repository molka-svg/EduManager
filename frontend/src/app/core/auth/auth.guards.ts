import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';

import { Role } from './auth.models';
import { AuthService } from './auth.service';

/** Page privée : il faut être connecté. Sinon, retour à la connexion puis à la page demandée. */
export const authGuard: CanActivateFn = (_route, etat) => {
  const auth = inject(AuthService);
  if (auth.estConnecte()) return true;
  return inject(Router).createUrlTree(['/connexion'], { queryParams: { retour: etat.url } });
};

/**
 * Page réservée à certains rôles, définis dans la route : data: { roles: ['ADMIN'] }.
 * Attention : ce contrôle améliore seulement l'affichage ; la vraie protection est faite
 * par le backend (Spring Security), qui refuse toute requête non autorisée.
 */
export const roleGuard: CanActivateFn = (route) => {
  const auth = inject(AuthService);
  const rolesAutorises = (route.data['roles'] as Role[] | undefined) ?? [];
  const role = auth.role();
  if (role && rolesAutorises.includes(role)) return true;
  return inject(Router).createUrlTree(['/acces-refuse']);
};

/** Page de connexion : inutile si l'on est déjà connecté. */
export const inviteGuard: CanActivateFn = () => {
  const auth = inject(AuthService);
  return auth.estConnecte() ? inject(Router).parseUrl(auth.accueil()) : true;
};
