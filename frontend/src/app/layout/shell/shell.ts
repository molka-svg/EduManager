import { Component, computed, inject, signal } from '@angular/core';
import { NavigationEnd, Router, RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { filter } from 'rxjs';
import { KeyRound, LogOut, LucideAngularModule, Menu, X } from 'lucide-angular';

import { LIBELLE_ROLE } from '../../core/auth/auth.models';
import { AuthService } from '../../core/auth/auth.service';
import { Logo } from '../../shared/logo/logo';
import { MENU_PAR_ROLE } from '../menu';

/** Cadre commun des pages connectées : menu latéral, barre du haut, contenu. */
@Component({
  selector: 'app-shell',
  imports: [RouterOutlet, RouterLink, RouterLinkActive, LucideAngularModule, Logo],
  templateUrl: './shell.html',
  styleUrl: './shell.scss',
})
export class Shell {
  private readonly auth = inject(AuthService);

  protected readonly icones = { KeyRound, LogOut, Menu, X };
  protected readonly utilisateur = this.auth.utilisateur;
  protected readonly menuOuvert = signal(false);

  protected readonly menu = computed(() => {
    const role = this.auth.role();
    return role ? MENU_PAR_ROLE[role] : [];
  });

  protected readonly libelleRole = computed(() => {
    const role = this.auth.role();
    return role ? LIBELLE_ROLE[role] : '';
  });

  protected readonly initiales = computed(() => {
    const u = this.utilisateur();
    if (!u) return '';
    return ((u.prenom?.[0] ?? '') + (u.nom?.[0] ?? u.prenom?.[1] ?? '')).toUpperCase();
  });

  protected readonly nomComplet = computed(() => {
    const u = this.utilisateur();
    return u ? `${u.prenom} ${u.nom}`.trim() : '';
  });

  constructor() {
    // Referme le menu mobile après chaque navigation
    inject(Router).events
      .pipe(filter((e) => e instanceof NavigationEnd), takeUntilDestroyed())
      .subscribe(() => this.menuOuvert.set(false));
  }

  protected deconnecter(): void {
    this.auth.deconnecter();
  }
}
