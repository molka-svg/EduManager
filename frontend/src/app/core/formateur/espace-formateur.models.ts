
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
