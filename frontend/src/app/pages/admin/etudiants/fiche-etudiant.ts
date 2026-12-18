import { DatePipe, DecimalPipe } from '@angular/common';
import { Component, computed, effect, inject, input, signal } from '@angular/core';
import { Router, RouterLink } from '@angular/router';
import {
  ArrowLeft,
  BookOpen,
  CircleAlert,
  FileDown,
  KeyRound,
  LoaderCircle,
  LucideAngularModule,
  Pencil,
  RefreshCw,
  Trash2,
} from 'lucide-angular';

import { FicheEtudiant as Fiche } from '../../../core/admin/etudiants.models';
import { EtudiantsService } from '../../../core/admin/etudiants.service';
import { messageErreur } from '../../../core/erreurs';
import { NotificationService } from '../../../core/notification/notification.service';
import { nomReleve } from '../../../core/telechargement.service';
import { Modale } from '../../../shared/modale/modale';
import { EtudiantEnregistre, FormulaireEtudiant } from './formulaire-etudiant';

/** BF-12 : fiche détaillée d'un étudiant et de ses inscriptions. */
@Component({
  selector: 'app-fiche-etudiant',
  imports: [DatePipe, DecimalPipe, RouterLink, LucideAngularModule, Modale, FormulaireEtudiant],
  templateUrl: './fiche-etudiant.html',
  styleUrl: '../fiche.scss',
})
export class FicheEtudiant {
  private readonly api = inject(EtudiantsService);
  private readonly notifications = inject(NotificationService);
  private readonly router = inject(Router);

  /** :id de l'URL (withComponentInputBinding) */
  readonly id = input.required<string>();

  protected readonly icones = { ArrowLeft, BookOpen, CircleAlert, FileDown, KeyRound, LoaderCircle, Pencil, RefreshCw, Trash2 };
  protected readonly telechargementEnCours = signal(false);
  protected readonly fiche = signal<Fiche | null>(null);
  protected readonly erreur = signal<string | null>(null);
  protected readonly introuvable = signal(false);

  protected readonly fenetre = signal<'modification' | 'suppression' | null>(null);
  protected readonly suppressionEnCours = signal(false);
  protected readonly erreurSuppression = signal<string | null>(null);

  protected readonly actives = computed(() => this.fiche()?.inscriptions.filter((i) => i.statut === 'ACTIVE').length ?? 0);
  protected readonly annulees = computed(() => (this.fiche()?.inscriptions.length ?? 0) - this.actives());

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
    const e = this.fiche()?.etudiant;
    return e ? `${e.prenom[0] ?? ''}${e.nom[0] ?? ''}`.toUpperCase() : '';
  }

  /** BF-71 : relevé de notes de cet étudiant en PDF. */
  protected telechargerReleve(): void {
    const e = this.fiche()?.etudiant;
    if (!e || this.telechargementEnCours()) return;
    this.telechargementEnCours.set(true);
    this.api.releve(e.id, nomReleve(e.prenom, e.nom)).subscribe({
      next: () => this.telechargementEnCours.set(false),
      error: (err) => {
        this.telechargementEnCours.set(false);
        this.notifications.erreur(messageErreur(err));
      },
    });
  }

  protected fermer(): void {
    if (!this.suppressionEnCours()) this.fenetre.set(null);
  }

  protected apresModification(resultat: EtudiantEnregistre): void {
    this.fenetre.set(null);
    this.charger();
    this.notifications.succes(`La fiche de ${resultat.etudiant.prenom} ${resultat.etudiant.nom} a été modifiée.`);
  }

  protected ouvrirSuppression(): void {
    this.erreurSuppression.set(null);
    this.fenetre.set('suppression');
  }

  protected confirmerSuppression(): void {
    const e = this.fiche()?.etudiant;
    if (!e || this.suppressionEnCours()) return;
    this.suppressionEnCours.set(true);
    this.api.supprimer(e.id).subscribe({
      next: () => {
        this.suppressionEnCours.set(false);
        this.fenetre.set(null);
        this.notifications.succes(`${e.prenom} ${e.nom} a été supprimé(e).`);
        this.router.navigate(['/admin/etudiants']);
      },
      error: (err) => {
        this.suppressionEnCours.set(false);
        this.erreurSuppression.set(messageErreur(err));
      },
    });
  }
}
