import { inject } from '@angular/core';
import { Route, Routes } from '@angular/router';

import { authGuard, inviteGuard, roleGuard } from './core/auth/auth.guards';
import { Role } from './core/auth/auth.models';
import { AuthService } from './core/auth/auth.service';
import { MENU_PAR_ROLE } from './layout/menu';

const accueil = () => import('./pages/accueil/accueil').then((m) => m.Accueil);
const pageInfo = () => import('./pages/page-info/page-info').then((m) => m.PageInfo);

/** Pages déjà développées, par lien du menu. Les autres affichent "bientôt disponible". */
const PAGES: Record<string, Route['loadComponent']> = {
  '/formateur/formations': () => import('./pages/formateur/formations/mes-formations').then((m) => m.MesFormations),
  '/formateur/etudiants': () => import('./pages/formateur/etudiants/etudiants-inscrits').then((m) => m.EtudiantsInscrits),
  '/formateur/notes': () => import('./pages/formateur/notes/saisie-notes').then((m) => m.SaisieNotes),
  '/admin/comptes': () => import('./pages/admin/comptes/comptes').then((m) => m.Comptes),
  '/admin/etudiants': () => import('./pages/admin/etudiants/etudiants').then((m) => m.Etudiants),
  '/admin/formateurs': () => import('./pages/admin/formateurs/formateurs').then((m) => m.Formateurs),
  '/admin/formations': () => import('./pages/admin/formations/formations').then((m) => m.Formations),
  '/admin/inscriptions': () => import('./pages/admin/inscriptions/inscriptions').then((m) => m.Inscriptions),
  '/admin/statistiques': () => import('./pages/admin/statistiques/statistiques').then((m) => m.Statistiques),
  '/etudiant/catalogue': () => import('./pages/etudiant/catalogue/catalogue').then((m) => m.Catalogue),
  '/etudiant/inscriptions': () => import('./pages/etudiant/inscriptions/mes-inscriptions').then((m) => m.MesInscriptions),
  '/etudiant/notes': () => import('./pages/etudiant/notes/mes-notes').then((m) => m.MesNotes),
};

/** Tableau de bord propre à un rôle. Les autres rôles gardent la page d'accueil commune. */
const TABLEAUX_DE_BORD: Partial<Record<Role, Route['loadComponent']>> = {
  ADMIN: () => import('./pages/admin/tableau-de-bord/tableau-de-bord').then((m) => m.TableauDeBordAdmin),
  ETUDIANT: () => import('./pages/etudiant/tableau-de-bord/tableau-de-bord').then((m) => m.TableauDeBordEtudiant),
  FORMATEUR: () => import('./pages/formateur/tableau-de-bord/tableau-de-bord').then((m) => m.TableauDeBordFormateur),
};

/** Pages de détail (hors menu) de chaque espace. */
const PAGES_DETAIL: Partial<Record<Role, Routes>> = {
  ADMIN: [
    {
      path: 'etudiants/:id',
      title: 'Fiche étudiant · EduManager',
      loadComponent: () => import('./pages/admin/etudiants/fiche-etudiant').then((m) => m.FicheEtudiant),
    },
    {
      path: 'formateurs/:id',
      title: 'Fiche formateur · EduManager',
      loadComponent: () => import('./pages/admin/formateurs/fiche-formateur').then((m) => m.FicheFormateur),
    },
    {
      path: 'formations/:id',
      title: 'Fiche formation · EduManager',
      loadComponent: () => import('./pages/admin/formations/fiche-formation').then((m) => m.FicheFormation),
    },
  ],
  ETUDIANT: [
    {
      path: 'catalogue/:id',
      title: 'Détail de la formation · EduManager',
      loadComponent: () => import('./pages/etudiant/formation/formation').then((m) => m.FormationEtudiant),
    },
  ],
};

/**
 * Espace d'un rôle : son tableau de bord, puis une page par entrée de menu
 * (la vraie page si elle existe, sinon "bientôt disponible").
 */
function espace(role: Role, chemin: string): Routes {
  const pagesAVenir: Routes = MENU_PAR_ROLE[role].slice(1).map((entree) => ({
    path: entree.lien.split('/').pop()!,
    title: `${entree.libelle} · EduManager`,
    loadComponent: PAGES[entree.lien] ?? pageInfo,
    data: PAGES[entree.lien] ? {} : { type: 'construction', rubrique: entree.libelle },
  }));
  return [
    {
      path: chemin,
      canActivate: [roleGuard],
      data: { roles: [role] },
      children: [
        { path: '', title: 'Tableau de bord · EduManager', loadComponent: TABLEAUX_DE_BORD[role] ?? accueil },
        ...pagesAVenir,
        ...(PAGES_DETAIL[role] ?? []),
      ],
    },
  ];
}

export const routes: Routes = [
  {
    path: 'connexion',
    title: 'Connexion · EduManager',
    canActivate: [inviteGuard],
    loadComponent: () => import('./pages/connexion/connexion').then((m) => m.Connexion),
  },
  {
    path: '',
    canActivate: [authGuard],
    loadComponent: () => import('./layout/shell/shell').then((m) => m.Shell),
    children: [
      // "/" : redirige vers le tableau de bord du rôle connecté
      { path: '', pathMatch: 'full', redirectTo: () => inject(AuthService).accueil() },
      ...espace('ADMIN', 'admin'),
      ...espace('FORMATEUR', 'formateur'),
      ...espace('ETUDIANT', 'etudiant'),
      {
        path: 'mot-de-passe',
        title: 'Mon mot de passe · EduManager',
        loadComponent: () => import('./pages/mot-de-passe/mot-de-passe').then((m) => m.MotDePasse),
      },
      {
        path: 'acces-refuse',
        title: 'Accès refusé · EduManager',
        loadComponent: pageInfo,
        data: { type: 'acces-refuse' },
      },
    ],
  },
  {
    path: '**',
    title: 'Page introuvable · EduManager',
    loadComponent: pageInfo,
    data: { type: 'introuvable' },
  },
];
