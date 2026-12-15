import { HttpClient } from '@angular/common/http';
import { Injectable, computed, inject, signal } from '@angular/core';
import { Router } from '@angular/router';
import { Observable, tap } from 'rxjs';

import { API_URL } from '../api.config';
import {
  ACCUEIL_PAR_ROLE,
  ConnexionResponse,
  Role,
  Session,
  UtilisateurConnecte,
} from './auth.models';

const CLE_STOCKAGE = 'edumanager.session';

/**
 * Gère la session de l'utilisateur :
 *  - connexion (appel API, stockage du jeton) ;
 *  - déconnexion (suppression du jeton : l'API est sans état) ;
 *  - déconnexion automatique à l'expiration du jeton.
 */
@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly http = inject(HttpClient);
  private readonly router = inject(Router);

  private readonly session = signal<Session | null>(this.lireSession());
  private minuteurExpiration?: ReturnType<typeof setTimeout>;

  /** Utilisateur connecté, ou null. */
  readonly utilisateur = computed(() => this.session()?.utilisateur ?? null);
  readonly estConnecte = computed(() => this.session() !== null);
  readonly role = computed<Role | null>(() => this.utilisateur()?.role ?? null);

  constructor() {
    this.programmerExpiration();
  }

  get jeton(): string | null {
    return this.session()?.jeton ?? null;
  }

  connecter(email: string, motDePasse: string): Observable<ConnexionResponse> {
    return this.http
      .post<ConnexionResponse>(`${API_URL}/auth/connexion`, { email: email.trim(), motDePasse })
      .pipe(
        tap((reponse) =>
          this.enregistrer({
            jeton: reponse.jeton,
            expiration: new Date(reponse.expiration).getTime(),
            utilisateur: reponse.utilisateur,
          }),
        ),
      );
  }

  changerMotDePasse(motDePasseActuel: string, nouveauMotDePasse: string): Observable<void> {
    return this.http.put<void>(`${API_URL}/auth/mot-de-passe`, { motDePasseActuel, nouveauMotDePasse });
  }

  /** Recharge les informations de l'utilisateur depuis l'API. */
  rafraichirUtilisateur(): Observable<UtilisateurConnecte> {
    return this.http.get<UtilisateurConnecte>(`${API_URL}/auth/moi`).pipe(
      tap((utilisateur) => {
        const s = this.session();
        if (s) this.enregistrer({ ...s, utilisateur });
      }),
    );
  }

  deconnecter(raison?: 'expiree'): void {
    clearTimeout(this.minuteurExpiration);
    localStorage.removeItem(CLE_STOCKAGE);
    this.session.set(null);
    this.router.navigate(['/connexion'], raison ? { queryParams: { session: raison } } : {});
  }

  /** Page d'accueil correspondant au rôle connecté. */
  accueil(): string {
    const role = this.role();
    return role ? ACCUEIL_PAR_ROLE[role] : '/connexion';
  }

  // ------------------------------------------------------------------

  private enregistrer(session: Session): void {
    localStorage.setItem(CLE_STOCKAGE, JSON.stringify(session));
    this.session.set(session);
    this.programmerExpiration();
  }

  private lireSession(): Session | null {
    try {
      const brut = localStorage.getItem(CLE_STOCKAGE);
      if (!brut) return null;
      const session = JSON.parse(brut) as Session;
      if (!session.jeton || !session.utilisateur || session.expiration <= Date.now()) {
        localStorage.removeItem(CLE_STOCKAGE);
        return null;
      }
      return session;
    } catch {
      localStorage.removeItem(CLE_STOCKAGE);
      return null;
    }
  }

  private programmerExpiration(): void {
    clearTimeout(this.minuteurExpiration);
    const s = this.session();
    if (!s) return;
    const delai = s.expiration - Date.now();
    // setTimeout est limité à ~24,8 jours ; nos jetons durent quelques heures
    this.minuteurExpiration = setTimeout(() => this.deconnecter('expiree'), Math.max(delai, 0));
  }
}
