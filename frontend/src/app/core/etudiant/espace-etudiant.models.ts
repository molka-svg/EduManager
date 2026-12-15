/** Types de l'espace étudiant (DTO du package dto.espaceetudiant côté backend). */

import { StatutFormation, StatutInscription } from '../admin/inscriptions.models';

/** INSCRIT : déjà inscrit · OUVERTE : inscription possible · COMPLETE : plus de place · COMMENCEE : trop tard */
export type Disponibilite = 'INSCRIT' | 'OUVERTE' | 'COMPLETE' | 'COMMENCEE';

export interface FormationCatalogue {
  id: string;
  titre: string;
  description: string;
  categorie: string;
  prix: number | null;
  duree: number | null;
  capaciteMax: number;
  nbInscrits: number;
  placesRestantes: number;
  dateDebut: string;
  dateFin: string;
  statut: StatutFormation;
  formateur: string | null;
  nbEtapes: number;
  disponibilite: Disponibilite;
}

export interface EtapeFormation {
  ordre: number;
  code: string;
  libelle: string;
  coefficient: number;
}

export interface FormationDetail {
  formation: FormationCatalogue;
  formateurSpecialite: string | null;
  etapes: EtapeFormation[];
  /** Inscription ACTIVE de l'étudiant à cette formation, sinon null */
  inscriptionId: string | null;
  annulable: boolean;
}

export type Periode = 'A_VENIR' | 'EN_COURS' | 'TERMINEE';

export interface MonInscription {
  id: string;
  formationId: string;
  formationTitre: string;
  categorie: string;
  formateur: string | null;
  dateDebut: string;
  dateFin: string;
  dateInscription: string;
  statut: StatutInscription;
  periode: Periode;
  moyenne: number | null;
  /** ACTIVE et formation pas encore commencée (BF-43, RG-10) */
  annulable: boolean;
}

export type Resultat = 'VALIDEE' | 'NON_VALIDEE' | 'EN_COURS' | 'SANS_NOTE';

export interface NoteEtape {
  ordre: number;
  code: string;
  libelle: string;
  coefficient: number;
  /** null tant que l'étape n'est pas notée */
  note: number | null;
}

export interface FormationNotee {
  inscriptionId: string;
  formationId: string;
  formationTitre: string;
  formateur: string | null;
  dateDebut: string;
  dateFin: string;
  etapes: NoteEtape[];
  etapesNotees: number;
  moyenne: number | null;
  resultat: Resultat;
}

export interface MesNotes {
  moyenneGenerale: number | null;
  formationsValidees: number;
  formationsNonValidees: number;
  formationsEnCours: number;
  formations: FormationNotee[];
}

export interface TableauDeBordEtudiant {
  formationsAVenir: number;
  formationsEnCours: number;
  formationsTerminees: number;
  formationsValidees: number;
  moyenneGenerale: number | null;
  prochaines: MonInscription[];
  enCours: MonInscription[];
}

export type TriCatalogue = 'date' | 'prix' | 'prix-desc' | 'titre' | 'inscrits';

export interface FiltresCatalogue {
  recherche: string;
  categorie: string;
  /** Prix maximum en euros, '' = pas de limite */
  prixMax: string;
  /** 'a-venir' : seulement les formations pas encore commencées */
  periode: 'a-venir' | 'toutes';
  disponibles: boolean;
  tri: TriCatalogue;
  page: number;
  taille: number;
}

export const LIBELLE_PERIODE: Record<Periode, string> = {
  A_VENIR: 'À venir',
  EN_COURS: 'En cours',
  TERMINEE: 'Terminée',
};

export const LIBELLE_RESULTAT: Record<Resultat, string> = {
  VALIDEE: 'Validée',
  NON_VALIDEE: 'Non validée',
  EN_COURS: 'En cours',
  SANS_NOTE: 'Pas encore notée',
};
