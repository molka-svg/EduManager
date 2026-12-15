import { Role } from '../auth/auth.models';
import { Niveau } from './commun.models';

export { NIVEAUX } from './commun.models';
export type { Niveau, PageReponse } from './commun.models';

/** Un compte tel que renvoyé par GET /api/admin/comptes (CompteResume côté backend). */
export interface Compte {
  id: string;
  email: string;
  role: Role;
  actif: boolean;
  dateCreation: string;
  profilId: string | null;
  prenom: string;
  nom: string;
  niveau: Niveau | null;
  specialite: string | null;
  connexionGoogle: boolean;
}

export interface ResumeComptes {
  total: number;
  administrateurs: number;
  formateurs: number;
  etudiants: number;
  inactifs: number;
}

export interface FiltresComptes {
  recherche: string;
  role: Role | '';
  actif: 'true' | 'false' | '';
  page: number;
  taille: number;
}

export interface CreationCompte {
  role: Role;
  email: string;
  prenom?: string;
  nom?: string;
  niveau?: Niveau | null;
  specialite?: string;
  motDePasse: string;
}

export interface ModificationCompte {
  email: string;
  prenom?: string;
  nom?: string;
  niveau?: Niveau | null;
  specialite?: string;
}
