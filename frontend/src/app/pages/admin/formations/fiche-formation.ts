import { DatePipe, DecimalPipe } from '@angular/common';
import { Component, computed, effect, inject, input, signal } from '@angular/core';
import { Router, RouterLink } from '@angular/router';
import {
  Archive,
  ArchiveRestore,
  ArrowLeft,
  CalendarDays,
  CircleAlert,
  Clock,
  Euro,
  LoaderCircle,
  LucideAngularModule,
  Pencil,
  Presentation,
  RefreshCw,
  Trash2,
  Users,
} from 'lucide-angular';
import { Observable } from 'rxjs';

import { FicheFormation as Fiche, Formation, LIBELLE_STATUT_FORMATION } from '../../../core/admin/formations.models';
import { FormationsService } from '../../../core/admin/formations.service';
import { messageErreur } from '../../../core/erreurs';
import { NotificationService } from '../../../core/notification/notification.service';
import { Modale } from '../../../shared/modale/modale';
import { FormulaireFormation } from './formulaire-formation';

/**
 * BF-34 : fiche détaillée d'une formation, avec ses étapes d'évaluation,
 * la liste de ses inscrits (BF-46) et sa moyenne (BF-53).
 */
@Component({
  selector: 'app-fiche-formation',
  imports: [DatePipe, DecimalPipe, RouterLink, LucideAngularModule, Modale, FormulaireFormation],
  templateUrl: './fiche-formation.html',
  styleUrls: ['../fiche.scss', './fiche-formation.scss'],
})
export class FicheFormation {
  private readonly api = inject(FormationsService);
  private readonly notifications = inject(NotificationService);
  private readonly router = inject(Router);

  /** :id de l'URL (withComponentInputBinding) */
  readonly id = input.required<string>();

  protected readonly icones = {
    Archive, ArchiveRestore, ArrowLeft, CalendarDays, CircleAlert, Clock, Euro, LoaderCircle, Pencil, Presentation,
    RefreshCw, Trash2, Users,
  };
  protected readonly libelleStatut = LIBELLE_STATUT_FORMATION;
  protected readonly fiche = signal<Fiche | null>(null);
  protected readonly erreur = signal<string | null>(null);
  protected readonly introuvable = signal(false);

  protected readonly fenetre = signal<'modification' | 'suppression' | 'archivage' | null>(null);
  protected readonly actionEnCours = signal(false);
  protected readonly erreurAction = signal<string | null>(null);

  protected readonly totalCoefficients = computed(() =>
    this.fiche()?.etapes.reduce((t, e) => t + e.coefficient, 0) ?? 0);
  protected readonly actifs = computed(() => this.fiche()?.inscrits.filter((i) => i.statut === 'ACTIVE') ?? []);
  protected readonly annules = computed(() => this.fiche()?.inscrits.filter((i) => i.statut === 'ANNULEE') ?? []);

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

  protected taux(f: Formation): number {
    return f.capaciteMax ? Math.min(100, Math.round((f.nbInscrits / f.capaciteMax) * 100)) : 0;
  }

  protected poids(coefficient: number): number {
    const total = this.totalCoefficients();
    return total ? Math.round((100 * coefficient) / total) : 0;
  }

  protected ouvrir(fenetre: 'modification' | 'suppression' | 'archivage'): void {
    this.erreurAction.set(null);
    this.fenetre.set(fenetre);
  }

  protected fermer(): void {
    if (!this.actionEnCours()) this.fenetre.set(null);
  }

  protected apresModification(formation: Formation): void {
    this.fenetre.set(null);
    this.charger();
    this.notifications.succes(`La formation « ${formation.titre} » a été modifiée.`);
  }

  protected archiver(): void {
    const f = this.fiche()?.formation;
    if (f) this.executer(this.api.archiver(f.id), `« ${f.titre} » est archivée.`, false);
  }

  protected desarchiver(): void {
    const f = this.fiche()?.formation;
    if (f) this.executer(this.api.desarchiver(f.id), `« ${f.titre} » est de nouveau dans le catalogue.`, false);
  }

  protected supprimer(): void {
    const f = this.fiche()?.formation;
    if (f) this.executer(this.api.supprimer(f.id), `La formation « ${f.titre} » a été supprimée.`, true);
  }

  private executer(appel: Observable<unknown>, succes: string, retourListe: boolean): void {
    if (this.actionEnCours()) return;
    this.actionEnCours.set(true);
    this.erreurAction.set(null);
    appel.subscribe({
      next: () => {
        this.actionEnCours.set(false);
        this.fenetre.set(null);
        this.notifications.succes(succes);
        if (retourListe) this.router.navigate(['/admin/formations']);
        else this.charger();
      },
      error: (e) => {
        this.actionEnCours.set(false);
        const message = messageErreur(e);
        if (this.fenetre()) this.erreurAction.set(message);
        else this.notifications.erreur(message);
      },
    });
  }
}
