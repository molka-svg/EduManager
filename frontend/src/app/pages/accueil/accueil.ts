import { DatePipe } from '@angular/common';
import { Component, computed, inject } from '@angular/core';
import { RouterLink } from '@angular/router';
import { ArrowRight, LucideAngularModule } from 'lucide-angular';

import { AuthService } from '../../core/auth/auth.service';
import { MENU_PAR_ROLE } from '../../layout/menu';

const DESCRIPTIONS: Record<string, string> = {
  '/admin/etudiants': 'Ajouter, rechercher et suivre les étudiants.',
  '/admin/formateurs': "Gérer l'équipe pédagogique et ses formations.",
  '/admin/formations': 'Construire et faire vivre le catalogue.',
  '/admin/inscriptions': 'Suivre les inscriptions et les places restantes.',
  '/admin/comptes': 'Créer les accès et activer ou désactiver un compte.',
  '/admin/statistiques': "Voir d'un coup d'œil la vie de l'école.",
  '/formateur/formations': 'Retrouver les formations dont vous êtes responsable.',
  '/formateur/etudiants': 'Découvrir qui suit vos formations.',
  '/formateur/notes': 'Saisir et ajuster les notes, étape par étape.',
  '/etudiant/catalogue': 'Trouver la formation qui vous correspond.',
  '/etudiant/inscriptions': 'Suivre vos inscriptions et vos dates.',
  '/etudiant/notes': 'Consulter vos notes et votre moyenne.',
};

const PHRASES = {
  ADMIN: "Voici l'espace d'administration. Tout ce qui fait vivre l'école est à portée de main.",
  FORMATEUR: 'Vos formations et vos étudiants vous attendent. Belle séance de transmission !',
  ETUDIANT: 'Bon retour ! Continuons ensemble à faire avancer votre parcours.',
} as const;

/** Tableau de bord de chaque rôle (contenu détaillé ajouté avec les statistiques). */
@Component({
  selector: 'app-accueil',
  imports: [DatePipe, RouterLink, LucideAngularModule],
  templateUrl: './accueil.html',
  styleUrl: './accueil.scss',
})
export class Accueil {
  private readonly auth = inject(AuthService);

  protected readonly ArrowRight = ArrowRight;
  protected readonly aujourdhui = new Date();
  protected readonly utilisateur = this.auth.utilisateur;

  protected readonly salutation = computed(() => {
    const heure = this.aujourdhui.getHours();
    return heure >= 18 || heure < 5 ? 'Bonsoir' : 'Bonjour';
  });

  protected readonly phrase = computed(() => {
    const role = this.auth.role();
    return role ? PHRASES[role] : '';
  });

  protected readonly raccourcis = computed(() => {
    const role = this.auth.role();
    if (!role) return [];
    return MENU_PAR_ROLE[role].slice(1).map((e) => ({ ...e, description: DESCRIPTIONS[e.lien] ?? '' }));
  });
}
