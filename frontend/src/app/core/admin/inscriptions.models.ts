import { Niveau } from './commun.models';

export type StatutInscription = 'ACTIVE' | 'ANNULEE';
export type StatutFormation = 'OUVERTE' | 'COMPLETE' | 'ARCHIVEE';

/** Une inscription avec l'étudiant et la formation (InscriptionLigne côté backend). */
export interface Inscription {
  id: string;
  etudiantId: string;
  etudiantPrenom: string;
  etudiantNom: string;
  etudiantEmail: string;
  etudiantNiveau: Niveau | null;
  formationId: string;
  formationTitre: string;
  formationCategorie: string;
  formationDateDebut: string | null;
  dateInscription: string;
  statut: StatutInscription;
  moyenne: number | null;
  /** ACTIVE et formation pas encore commencée (BF-43) */
  annulable: boolean;
}

export interface StatsInscriptions {
  actives: number;
  annulees: number;
  formationsCompletes: number;
  placesRestantes: number;
}

/** Formation proposée dans les listes de choix. */
export interface FormationOption {
  id: string;
  titre: string;
  categorie: string;
  dateDebut: string;
  statut: StatutFormation;
  nbInscrits: number;
  capaciteMax: number;
  placesRestantes: number;
  ouverteAuxInscriptions: boolean;
}

export interface FiltresInscriptions {
  recherche: string;
  formationId: string;
  etudiantId: string;
  statut: StatutInscription | '';
  page: number;
  taille: number;
}
