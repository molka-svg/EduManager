import { StatutProfil } from './commun.models';

/** Une ligne de la liste (FormateurResume côté backend). */
export interface Formateur {
  id: string;
  nom: string;
  prenom: string;
  email: string;
  specialite: string;
  statut: StatutProfil;
  nbFormations: number;
  aUnCompte: boolean;
}

export interface FormationDuFormateur {
  id: string;
  titre: string;
  categorie: string;
  dateDebut: string;
  dateFin: string;
  statut: 'OUVERTE' | 'COMPLETE' | 'ARCHIVEE';
  nbInscrits: number;
  capaciteMax: number;
}

export interface FicheFormateur {
  formateur: Formateur;
  compteId: string | null;
  compteActif: boolean | null;
  formations: FormationDuFormateur[];
}

export interface StatsFormateurs {
  total: number;
  actifs: number;
  inactifs: number;
  sansFormation: number;
  specialites: string[];
}

export interface FiltresFormateurs {
  recherche: string;
  specialite: string;
  statut: StatutProfil | '';
  page: number;
  taille: number;
}

export interface FormateurRequete {
  nom: string;
  prenom: string;
  email: string;
  specialite: string;
  statut: StatutProfil;
  motDePasse?: string;
}
