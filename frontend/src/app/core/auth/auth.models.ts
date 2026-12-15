export type Role = 'ADMIN' | 'FORMATEUR' | 'ETUDIANT';

/** Utilisateur connecté, tel que renvoyé par l'API (jamais de mot de passe). */
export interface UtilisateurConnecte {
  id: string;
  email: string;
  role: Role;
  prenom: string;
  nom: string;
}

export interface ConnexionResponse {
  jeton: string;
  expiration: string;
  utilisateur: UtilisateurConnecte;
}

/** Ce qui est gardé dans le navigateur entre deux visites. */
export interface Session {
  jeton: string;
  expiration: number;
  utilisateur: UtilisateurConnecte;
}

/** Format des erreurs renvoyées par l'API (GestionnaireErreurs côté backend). */
export interface ErreurApi {
  statut: number;
  message: string;
  erreurs: Record<string, string>;
}

/** Page d'accueil de chaque rôle. */
export const ACCUEIL_PAR_ROLE: Record<Role, string> = {
  ADMIN: '/admin',
  FORMATEUR: '/formateur',
  ETUDIANT: '/etudiant',
};

export const LIBELLE_ROLE: Record<Role, string> = {
  ADMIN: 'Administration',
  FORMATEUR: 'Formateur',
  ETUDIANT: 'Étudiant',
};
