/** Types partagés par les pages d'administration. */

export type Niveau = 'L1' | 'L2' | 'L3' | 'M1' | 'M2';
export const NIVEAUX: Niveau[] = ['L1', 'L2', 'L3', 'M1', 'M2'];

export type StatutProfil = 'ACTIF' | 'INACTIF';

/** Une page de résultats (PageReponse côté backend). */
export interface PageReponse<T> {
  contenu: T[];
  page: number;
  taille: number;
  total: number;
  totalPages: number;
}
