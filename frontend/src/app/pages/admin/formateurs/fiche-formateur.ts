import { DatePipe } from '@angular/common';
import { Component, computed, effect, inject, input, signal } from '@angular/core';
import { Router, RouterLink } from '@angular/router';
import {
  ArrowLeft,
  BookOpen,
  CircleAlert,
  KeyRound,
  LoaderCircle,
  LucideAngularModule,
  Pencil,
  RefreshCw,
  Trash2,
} from 'lucide-angular';

import { FicheFormateur as Fiche, FormationDuFormateur } from '../../../core/admin/formateurs.models';
import { FormateursService } from '../../../core/admin/formateurs.service';
import { messageErreur } from '../../../core/erreurs';
import { NotificationService } from '../../../core/notification/notification.service';
import { Modale } from '../../../shared/modale/modale';
import { FormateurEnregistre, FormulaireFormateur } from './formulaire-formateur';

const LIBELLE_STATUT_FORMATION: Record<FormationDuFormateur['statut'], string> = {
  OUVERTE: 'Ouverte',
  COMPLETE: 'Complète',
  ARCHIVEE: 'Archivée',
};

/** BF-25 : fiche d'un formateur et des formations dont il est responsable. */
@Component({
  selector: 'app-fiche-formateur',
  imports: [DatePipe, RouterLink, LucideAngularModule, Modale, FormulaireFormateur],
  templateUrl: './fiche-formateur.html',
  styleUrl: '../fiche.scss',
})
export class FicheFormateur {
  private readonly api = inject(FormateursService);
  private readonly notifications = inject(NotificationService);
  private readonly router = inject(Router);

  readonly id = input.required<string>();

  protected readonly icones = { ArrowLeft, BookOpen, CircleAlert, KeyRound, LoaderCircle, Pencil, RefreshCw, Trash2 };
  protected readonly libelleStatut = LIBELLE_STATUT_FORMATION;
  protected readonly fiche = signal<Fiche | null>(null);
  protected readonly erreur = signal<string | null>(null);
  protected readonly introuvable = signal(false);

  protected readonly fenetre = signal<'modification' | 'suppression' | null>(null);
  protected readonly suppressionEnCours = signal(false);
  protected readonly erreurSuppression = signal<string | null>(null);

  protected readonly enCours = computed(() => this.fiche()?.formations.filter((f) => f.statut !== 'ARCHIVEE').length ?? 0);
  protected readonly totalInscrits = computed(() =>
    this.fiche()?.formations.filter((f) => f.statut !== 'ARCHIVEE').reduce((s, f) => s + f.nbInscrits, 0) ?? 0);

  constructor() {
    effect(() => this.charger(this.id()));
  }

  protected charger(id = this.id()): void {
    this.erreur.set(null);
    this.introuvable.set(false);
    this.api.fiche(id).subscribe({
      next: (f) => this.fiche.set(f),
      error: (e) => {
        if (e?.status === 404) this.introuvable.set(true);
        else this.erreur.set(messageErreur(e));
      },
    });
  }

  protected initiales(): string {
    const f = this.fiche()?.formateur;
    return f ? `${f.prenom[0] ?? ''}${f.nom[0] ?? ''}`.toUpperCase() : '';
  }

  protected taux(f: FormationDuFormateur): number {
    return f.capaciteMax ? Math.min(100, Math.round((f.nbInscrits / f.capaciteMax) * 100)) : 0;
  }

  protected fermer(): void {
    if (!this.suppressionEnCours()) this.fenetre.set(null);
  }

  protected apresModification(resultat: FormateurEnregistre): void {
    this.fenetre.set(null);
    this.charger();
    this.notifications.succes(`La fiche de ${resultat.formateur.prenom} ${resultat.formateur.nom} a été modifiée.`);
  }

  protected ouvrirSuppression(): void {
    this.erreurSuppression.set(null);
    this.fenetre.set('suppression');
  }

  protected confirmerSuppression(): void {
    const f = this.fiche()?.formateur;
    if (!f || this.suppressionEnCours()) return;
    this.suppressionEnCours.set(true);
    this.api.supprimer(f.id).subscribe({
      next: () => {
        this.suppressionEnCours.set(false);
        this.fenetre.set(null);
        this.notifications.succes(`${f.prenom} ${f.nom} a été supprimé(e).`);
        this.router.navigate(['/admin/formateurs']);
      },
      error: (err) => {
        this.suppressionEnCours.set(false);
        this.erreurSuppression.set(messageErreur(err));
      },
    });
  }
}
