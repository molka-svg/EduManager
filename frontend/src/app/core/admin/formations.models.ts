import { Niveau, StatutProfil } from './commun.models';

export type StatutFormation = 'OUVERTE' | 'COMPLETE' | 'ARCHIVEE';

export const LIBELLE_STATUT_FORMATION: Record<StatutFormation, string> = {
  OUVERTE: 'Ouverte',
  COMPLETE: 'Complète',
  ARCHIVEE: 'Archivée',
};

/** Une ligne de la liste (FormationResume côté backend). */
export interface Formation {
  id: string;
  titre: string;
  categorie: string;
  prix: number;
  duree: number;
  capaciteMax: number;
  nbInscrits: number;
  placesRestantes: number;
  dateDebut: string;
  dateFin: string;
  statut: StatutFormation;
  formateurId: string | null;
  formateurNom: string | null;
  nbEtapes: number;
  /** Inscriptions actives et annulées : une formation qui en a ne peut pas être supprimée (BF-33). */
  nbInscriptionsTotal: number;
  commencee: boolean;
}

export interface Etape {
  code: string;
  libelle: string;
  coefficient: number;
  ordre: number;
}

export interface InscritFormation {
  inscriptionId: string;
  etudiantId: string;
  prenom: string;
  nom: string;
  email: string;
  niveau: Niveau | null;
  statut: 'ACTIVE' | 'ANNULEE';
  dateInscription: string;
  moyenne: number | null;
}

export interface FicheFormation {
  formation: Formation;
  description: string;
  etapes: Etape[];
  formateur: { id: string; prenom: string; nom: string; email: string; specialite: string; statut: StatutProfil } | null;
  moyenne: number | null;
  nbNotes: number;
  inscrits: InscritFormation[];
}

export interface StatsFormations {
  total: number;
  ouvertes: number;
  completes: number;
  archivees: number;
  aVenir: number;
  categories: string[];
}

export interface FormateurOption {
  id: string;
  prenom: string;
  nom: string;
  specialite: string;
}

export type TriFormations = 'date-desc' | 'date' | 'titre' | 'prix' | 'prix-desc' | 'inscrits';

export interface FiltresFormations {
  recherche: string;
  categorie: string;
  statut: StatutFormation | '';
  formateurId: string;
  prixMin: string;
  prixMax: string;
  debutDu: string;
  debutAu: string;
  tri: TriFormations;
  page: number;
  taille: number;
}

export interface EtapeRequete {
  /** Vide pour une nouvelle étape : le code est généré par le serveur. */
  code: string | null;
  libelle: string;
  coefficient: number;
}

export interface FormationRequete {
  titre: string;
  description: string;
  categorie: string;
  prix: number;
  duree: number;
  capaciteMax: number;
  formateurId: string;
  /** "2027-03-15" */
  dateDebut: string;
  dateFin: string;
  etapes: EtapeRequete[];
}
