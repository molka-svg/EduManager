import { DatePipe, DecimalPipe } from '@angular/common';
import { Component, computed, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import {
  Ban,
  ChevronLeft,
  ChevronRight,
  CircleAlert,
  ClipboardList,
  Download,
  LoaderCircle,
  LucideAngularModule,
  Plus,
  RefreshCw,
  Search,
} from 'lucide-angular';

import {
  FiltresInscriptions,
  FormationOption,
  Inscription,
  StatsInscriptions,
  StatutInscription,
} from '../../../core/admin/inscriptions.models';
import { InscriptionsService } from '../../../core/admin/inscriptions.service';
import { messageErreur } from '../../../core/erreurs';
import { NotificationService } from '../../../core/notification/notification.service';
import { Modale } from '../../../shared/modale/modale';
import { ListeGestion } from '../liste-gestion';
import { FormulaireInscription } from './formulaire-inscription';

type Fenetre =
  | { type: 'inscription' }
  | { type: 'annulation'; inscription: Inscription };

/**
 * BF-40 à BF-46 : inscriptions des étudiants aux formations.
 * Liste filtrable (étudiant, formation, statut), nouvelle inscription et annulation.
 */
@Component({
  selector: 'app-inscriptions',
  imports: [DatePipe, DecimalPipe, RouterLink, LucideAngularModule, Modale, FormulaireInscription],
  templateUrl: './inscriptions.html',
  styleUrl: './inscriptions.scss',
})
export class Inscriptions extends ListeGestion<Inscription, FiltresInscriptions> {
  private readonly api = inject(InscriptionsService);
  private readonly notifications = inject(NotificationService);

  protected readonly icones = {
    Ban, ChevronLeft, ChevronRight, CircleAlert, ClipboardList, Download, LoaderCircle, Plus, RefreshCw, Search,
  };
  protected readonly stats = signal<StatsInscriptions | null>(null);
  protected readonly exportEnCours = signal(false);
  protected readonly formations = signal<FormationOption[]>([]);
  /** Formations groupées par catégorie pour le filtre */
  protected readonly categories = computed(() => {
    const groupes = new Map<string, FormationOption[]>();
    for (const f of this.formations()) groupes.set(f.categorie, [...(groupes.get(f.categorie) ?? []), f]);
    return [...groupes.entries()].sort(([a], [b]) => a.localeCompare(b)).map(([nom, liste]) => ({ nom, liste }));
  });
  /** Formation filtrée, pour afficher son remplissage au-dessus de la liste (BF-46). */
  protected readonly formationFiltree = computed(() =>
    this.formations().find((f) => f.id === this.filtres().formationId) ?? null);

  protected readonly fenetre = signal<Fenetre | null>(null);
  protected readonly annulationEnCours = signal(false);
  protected readonly erreurAnnulation = signal<string | null>(null);

  constructor() {
    super({ recherche: '', formationId: '', etudiantId: '', statut: 'ACTIVE', page: 0, taille: 10 });
    this.charger();
  }

  protected override requete(f: FiltresInscriptions) {
    return this.api.lister(f);
  }

  /** BF-70 : télécharge la liste filtrée (toutes les pages) au format CSV. */
  protected exporter(): void {
    if (this.exportEnCours()) return;
    this.exportEnCours.set(true);
    this.api.exporter(this.filtres()).subscribe({
      next: () => {
        this.exportEnCours.set(false);
        this.notifications.succes('La liste des inscriptions a été exportée.');
      },
      error: (e) => {
        this.exportEnCours.set(false);
        this.notifications.erreur(messageErreur(e));
      },
    });
  }

  /** Compteurs et places restantes changent à chaque inscription ou annulation. */
  protected override aChaqueChargement(): void {
    this.api.stats().subscribe({ next: (s) => this.stats.set(s), error: () => {} });
    this.api.formations().subscribe({ next: (f) => this.formations.set(f), error: () => {} });
  }

  protected filtrerStatut(statut: string): void {
    this.filtrer({ statut: statut as StatutInscription | '' });
  }

  protected filtrerFormation(formationId: string): void {
    this.filtrer({ formationId });
  }

  // ---------------- Fenêtres ----------------

  protected fenInscription() {
    return this.fenetre()?.type === 'inscription';
  }
  protected fenAnnulation() {
    const f = this.fenetre();
    return f?.type === 'annulation' ? f : null;
  }

  protected ouvrirInscription(): void {
    this.fenetre.set({ type: 'inscription' });
  }

  protected ouvrirAnnulation(inscription: Inscription): void {
    this.erreurAnnulation.set(null);
    this.fenetre.set({ type: 'annulation', inscription });
  }

  protected fermer(): void {
    if (!this.annulationEnCours()) this.fenetre.set(null);
  }

  protected apresInscription(i: Inscription): void {
    this.fenetre.set(null);
    this.charger();
    this.notifications.succes(`${i.etudiantPrenom} ${i.etudiantNom} est inscrit(e) à « ${i.formationTitre} ».`);
  }

  protected confirmerAnnulation(): void {
    const fen = this.fenAnnulation();
    if (!fen || this.annulationEnCours()) return;
    this.annulationEnCours.set(true);
    this.erreurAnnulation.set(null);
    this.api.annuler(fen.inscription.id).subscribe({
      next: (i) => {
        this.annulationEnCours.set(false);
        this.fenetre.set(null);
        this.charger();
        this.notifications.succes(`L'inscription de ${i.etudiantPrenom} ${i.etudiantNom} a été annulée.`);
      },
      error: (e) => {
        this.annulationEnCours.set(false);
        this.erreurAnnulation.set(messageErreur(e));
      },
    });
  }

  /** Classe de couleur de la moyenne : validée (≥ 10) ou non. */
  protected classeMoyenne(m: number | null): string {
    return m === null ? 'sans-note' : m >= 10 ? 'validee' : 'non-validee';
  }
}
