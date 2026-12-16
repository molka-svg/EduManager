import { CurrencyPipe, DatePipe } from '@angular/common';
import { Component, effect, inject, input, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import {
  ArrowLeft,
  CalendarDays,
  CircleAlert,
  Clock,
  LucideAngularModule,
  RefreshCw,
  UserRound,
} from 'lucide-angular';

import { FormationDetail, MonInscription } from '../../../core/etudiant/espace-etudiant.models';
import { EspaceEtudiantService } from '../../../core/etudiant/espace-etudiant.service';
import { messageErreur } from '../../../core/erreurs';
import { NotificationService } from '../../../core/notification/notification.service';
import { Modale } from '../../../shared/modale/modale';
import { FenetreAnnulation } from '../fenetre-annulation';
import { FenetreInscription } from '../fenetre-inscription';

/** Détail d'une formation pour l'étudiant (BF-34) : dates, formateur, places, étapes d'évaluation. */
@Component({
  selector: 'app-formation-etudiant',
  imports: [CurrencyPipe, DatePipe, RouterLink, LucideAngularModule, Modale, FenetreInscription, FenetreAnnulation],
  templateUrl: './formation.html',
  styleUrl: './formation.scss',
})
export class FormationEtudiant {
  private readonly api = inject(EspaceEtudiantService);
  private readonly notifications = inject(NotificationService);

  /** Paramètre :id de la route (liaison activée par withComponentInputBinding) */
  readonly id = input.required<string>();

  protected readonly icones = { ArrowLeft, CalendarDays, CircleAlert, Clock, RefreshCw, UserRound };
  protected readonly detail = signal<FormationDetail | null>(null);
  protected readonly erreur = signal<string | null>(null);
  protected readonly fenetre = signal<'inscription' | 'annulation' | null>(null);

  constructor() {
    effect(() => this.charger(this.id()));
  }

  protected charger(id: string = this.id()): void {
    this.erreur.set(null);
    this.api.formation(id).subscribe({
      next: (d) => this.detail.set(d),
      error: (e) => this.erreur.set(messageErreur(e)),
    });
  }

  protected apresInscription(i: MonInscription): void {
    this.fenetre.set(null);
    this.charger();
    this.notifications.succes(`Inscription enregistrée : « ${i.formationTitre} ».`);
  }

  protected apresAnnulation(i: MonInscription): void {
    this.fenetre.set(null);
    this.charger();
    this.notifications.succes(`Votre inscription à « ${i.formationTitre} » a été annulée.`);
  }

  protected totalCoefficients(d: FormationDetail): number {
    return d.etapes.reduce((somme, e) => somme + e.coefficient, 0);
  }
}
