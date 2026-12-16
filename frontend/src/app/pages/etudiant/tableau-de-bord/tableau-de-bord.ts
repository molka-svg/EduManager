import { DatePipe, DecimalPipe } from '@angular/common';
import { Component, computed, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { ArrowRight, Award, CalendarDays, CircleAlert, LibraryBig, LucideAngularModule, RefreshCw } from 'lucide-angular';

import { AuthService } from '../../../core/auth/auth.service';
import { TableauDeBordEtudiant as TableauDeBordDto } from '../../../core/etudiant/espace-etudiant.models';
import { EspaceEtudiantService } from '../../../core/etudiant/espace-etudiant.service';
import { messageErreur } from '../../../core/erreurs';

/** Tableau de bord personnel de l'étudiant (BF-66) : compteurs, moyenne, prochaines formations. */
@Component({
  selector: 'app-tableau-de-bord-etudiant',
  imports: [DatePipe, DecimalPipe, RouterLink, LucideAngularModule],
  templateUrl: './tableau-de-bord.html',
  styleUrl: './tableau-de-bord.scss',
})
export class TableauDeBordEtudiant {
  private readonly api = inject(EspaceEtudiantService);
  private readonly auth = inject(AuthService);

  protected readonly icones = { ArrowRight, Award, CalendarDays, CircleAlert, LibraryBig, RefreshCw };
  protected readonly utilisateur = this.auth.utilisateur;
  protected readonly aujourdhui = new Date();
  protected readonly donnees = signal<TableauDeBordDto | null>(null);
  protected readonly erreur = signal<string | null>(null);

  protected readonly salutation = computed(() => {
    const heure = this.aujourdhui.getHours();
    return heure >= 18 || heure < 5 ? 'Bonsoir' : 'Bonjour';
  });

  protected readonly raccourcis = [
    { lien: '/etudiant/catalogue', libelle: 'Catalogue', description: 'Trouver la formation qui vous correspond.', icone: LibraryBig },
    { lien: '/etudiant/inscriptions', libelle: 'Mes inscriptions', description: 'Suivre vos inscriptions et vos dates.', icone: CalendarDays },
    { lien: '/etudiant/notes', libelle: 'Mes notes', description: 'Consulter vos notes et votre moyenne.', icone: Award },
  ];

  constructor() {
    this.charger();
  }

  protected charger(): void {
    this.erreur.set(null);
    this.api.tableauDeBord().subscribe({
      next: (d) => this.donnees.set(d),
      error: (e) => this.erreur.set(messageErreur(e)),
    });
  }

  /** Nombre de jours avant une date (0 = aujourd'hui). */
  protected joursAvant(date: string): number {
    return Math.max(0, Math.ceil((new Date(date).getTime() - Date.now()) / 86_400_000));
  }

  protected classeMoyenne(m: number | null): string {
    return m === null ? 'sans-note' : m >= 10 ? 'validee' : 'non-validee';
  }
}
