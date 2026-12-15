import { Role } from '../auth/auth.models';

export type Niveau = 'L1' | 'L2' | 'L3' | 'M1' | 'M2';
export const NIVEAUX: Niveau[] = ['L1', 'L2', 'L3', 'M1', 'M2'];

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

export interface PageReponse<T> {
  contenu: T[];
  page: number;
  taille: number;
  total: number;
  totalPages: number;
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
