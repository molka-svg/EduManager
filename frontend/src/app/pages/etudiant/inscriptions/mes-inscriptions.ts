import { DatePipe } from '@angular/common';
import { Component, computed, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { CalendarDays, CircleAlert, Info, LucideAngularModule, RefreshCw } from 'lucide-angular';

import {
  LIBELLE_PERIODE,
  MonInscription,
  Periode,
} from '../../../core/etudiant/espace-etudiant.models';
import { EspaceEtudiantService } from '../../../core/etudiant/espace-etudiant.service';
import { messageErreur } from '../../../core/erreurs';
import { NotificationService } from '../../../core/notification/notification.service';
import { Modale } from '../../../shared/modale/modale';
import { FenetreAnnulation } from '../fenetre-annulation';

type Onglet = 'TOUTES' | Periode | 'ANNULEES';

/**
 * Mes inscriptions (BF-47) avec leur statut, et annulation avant le début de la formation (BF-43, RG-10).
 * Onglets : toutes, à venir, en cours, terminées, annulées.
 */
@Component({
  selector: 'app-mes-inscriptions',
  imports: [DatePipe, RouterLink, LucideAngularModule, Modale, FenetreAnnulation],
  templateUrl: './mes-inscriptions.html',
  styleUrl: './mes-inscriptions.scss',
})
export class MesInscriptions {
  private readonly api = inject(EspaceEtudiantService);
  private readonly notifications = inject(NotificationService);

  protected readonly icones = { CalendarDays, CircleAlert, Info, RefreshCw };
  protected readonly libellePeriode = LIBELLE_PERIODE;
  protected readonly inscriptions = signal<MonInscription[] | null>(null);
  protected readonly erreur = signal<string | null>(null);
  protected readonly onglet = signal<Onglet>('TOUTES');
  protected readonly aAnnuler = signal<MonInscription | null>(null);

  /** Nombre d'inscriptions par onglet, et liste affichée. */
  protected readonly onglets = computed(() => {
    const liste = this.inscriptions() ?? [];
    const actives = liste.filter((i) => i.statut === 'ACTIVE');
    const compte = (p: Periode) => actives.filter((i) => i.periode === p).length;
    return [
      { valeur: 'TOUTES' as Onglet, libelle: 'Toutes', nombre: actives.length },
      { valeur: 'A_VENIR' as Onglet, libelle: 'À venir', nombre: compte('A_VENIR') },
      { valeur: 'EN_COURS' as Onglet, libelle: 'En cours', nombre: compte('EN_COURS') },
      { valeur: 'TERMINEE' as Onglet, libelle: 'Terminées', nombre: compte('TERMINEE') },
      { valeur: 'ANNULEES' as Onglet, libelle: 'Annulées', nombre: liste.length - actives.length },
    ];
  });

  protected readonly affichees = computed(() => {
    const liste = this.inscriptions() ?? [];
    const o = this.onglet();
    if (o === 'ANNULEES') return liste.filter((i) => i.statut === 'ANNULEE');
    const actives = liste.filter((i) => i.statut === 'ACTIVE');
    return o === 'TOUTES' ? actives : actives.filter((i) => i.periode === o);
  });

  constructor() {
    this.charger();
  }

  protected charger(): void {
    this.erreur.set(null);
    this.api.mesInscriptions().subscribe({
      next: (liste) => this.inscriptions.set(liste),
      error: (e) => this.erreur.set(messageErreur(e)),
    });
  }

  protected apresAnnulation(i: MonInscription): void {
    this.aAnnuler.set(null);
    this.charger();
    this.notifications.succes(`Votre inscription à « ${i.formationTitre} » a été annulée.`);
  }

  protected classePeriode(i: MonInscription): string {
    if (i.statut === 'ANNULEE') return 'annulee';
    return { A_VENIR: 'a-venir', EN_COURS: 'en-cours', TERMINEE: 'terminee' }[i.periode];
  }
}
