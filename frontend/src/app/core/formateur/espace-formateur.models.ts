
export interface EtapeFormation {
  code: string;
  libelle: string;
  coefficient: number;
  ordre: number;
}

export interface FormationFormateur {
  id: string;
  titre: string;
  description: string;
  categorie: string;
  prix: number;
  duree: number;
  capaciteMax: number;
  nbInscrits: number;
  dateDebut: string;
  dateFin: string;
  statut: 'OUVERTE' | 'COMPLETE' | 'ARCHIVEE';
  etapes: EtapeFormation[];
}

export interface EtudiantInscrit {
  inscriptionId: string;
  etudiantId: string;
  nom: string;
  prenom: string;
  email: string;
  niveau: string;
  formationId: string;
  formation: string;
  moyenne: number | null;
}

export interface NoteEtape {
  code: string;
  libelle: string;
  coefficient: number;
  valeur: number | null;
}

export interface NotesEtudiant {
  inscriptionId: string;
  etudiantId: string;
  nom: string;
  prenom: string;
  notes: NoteEtape[];
  moyenne: number | null;
}

export interface NoteRequest {
  etape: string;
  valeur: number;
}
