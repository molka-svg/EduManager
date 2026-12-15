import { Niveau, StatutProfil } from './commun.models';

/** Une ligne de la liste (EtudiantResume côté backend). */
export interface Etudiant {
  id: string;
  nom: string;
  prenom: string;
  email: string;
  niveau: Niveau;
  statut: StatutProfil;
  dateCreation: string;
  nbInscriptions: number;
  aUnCompte: boolean;
}

export interface InscriptionEtudiant {
  id: string;
  formationId: string;
  formationTitre: string;
  categorie: string;
  dateDebut: string;
  dateFin: string;
  dateInscription: string;
  statut: 'ACTIVE' | 'ANNULEE';
  moyenne: number | null;
}

export interface FicheEtudiant {
  etudiant: Etudiant;
  compteId: string | null;
  compteActif: boolean | null;
  moyenneGenerale: number | null;
  inscriptions: InscriptionEtudiant[];
}

export interface StatsEtudiants {
  total: number;
  actifs: number;
  inactifs: number;
  parNiveau: Record<Niveau, number>;
}

export interface FiltresEtudiants {
  recherche: string;
  niveau: Niveau | '';
  statut: StatutProfil | '';
  tri: 'nom' | 'recent';
  page: number;
  taille: number;
}

/** Ajout ou modification. motDePasse : uniquement à la création. */
export interface EtudiantRequete {
  nom: string;
  prenom: string;
  email: string;
  niveau: Niveau;
  statut: StatutProfil;
  motDePasse?: string;
}
