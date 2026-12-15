/** Tableau de bord de l'administrateur (Statistiques côté backend, BF-60 à BF-65). */
export interface Statistiques {
  totaux: {
    etudiants: number;
    formateurs: number;
    formations: number;
    inscriptionsActives: number;
    inscriptionsAnnulees: number;
  };
  prixMoyen: number | null;
  noteMoyenne: number | null;
  tauxRemplissage: number;
  inscriptionsParFormation: InscriptionsFormation[];
  formationsParCategorie: { categorie: string; nbFormations: number }[];
  top5Formations: InscriptionsFormation[];
  top5Etudiants: MeilleurEtudiant[];
  inscriptionsParMois: { mois: string; nbInscriptions: number }[];
}

export interface InscriptionsFormation {
  id: string;
  titre: string;
  categorie: string;
  nbInscrits: number;
  capaciteMax: number;
}

export interface MeilleurEtudiant {
  id: string;
  prenom: string;
  nom: string;
  niveau: string;
  moyenne: number;
  nbFormationsNotees: number;
}
