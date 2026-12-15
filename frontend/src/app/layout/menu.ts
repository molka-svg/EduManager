import {
  Award,
  BookOpen,
  CalendarDays,
  ChartColumn,
  ClipboardList,
  GraduationCap,
  House,
  LibraryBig,
  LucideIconData,
  NotebookPen,
  Presentation,
  UserCog,
  Users,
} from 'lucide-angular';

import { Role } from '../core/auth/auth.models';

export interface EntreeMenu {
  libelle: string;
  lien: string;
  icone: LucideIconData;
}

/** Menu de navigation de chaque rôle (BF-05 : chacun voit uniquement ses fonctions). */
export const MENU_PAR_ROLE: Record<Role, EntreeMenu[]> = {
  ADMIN: [
    { libelle: 'Tableau de bord', lien: '/admin', icone: House },
    { libelle: 'Étudiants', lien: '/admin/etudiants', icone: GraduationCap },
    { libelle: 'Formateurs', lien: '/admin/formateurs', icone: Presentation },
    { libelle: 'Formations', lien: '/admin/formations', icone: LibraryBig },
    { libelle: 'Inscriptions', lien: '/admin/inscriptions', icone: ClipboardList },
    { libelle: 'Comptes', lien: '/admin/comptes', icone: UserCog },
    { libelle: 'Statistiques', lien: '/admin/statistiques', icone: ChartColumn },
  ],
  FORMATEUR: [
    { libelle: 'Tableau de bord', lien: '/formateur', icone: House },
    { libelle: 'Mes formations', lien: '/formateur/formations', icone: BookOpen },
    { libelle: 'Étudiants inscrits', lien: '/formateur/etudiants', icone: Users },
    { libelle: 'Saisie des notes', lien: '/formateur/notes', icone: NotebookPen },
  ],
  ETUDIANT: [
    { libelle: 'Tableau de bord', lien: '/etudiant', icone: House },
    { libelle: 'Catalogue', lien: '/etudiant/catalogue', icone: LibraryBig },
    { libelle: 'Mes inscriptions', lien: '/etudiant/inscriptions', icone: CalendarDays },
    { libelle: 'Mes notes', lien: '/etudiant/notes', icone: Award },
  ],
};
