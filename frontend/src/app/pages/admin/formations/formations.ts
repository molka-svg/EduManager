import { DatePipe, DecimalPipe } from '@angular/common';
import { Component, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import {
  Archive,
  ArchiveRestore,
  ChevronLeft,
  ChevronRight,
  CircleAlert,
  Eye,
  LibraryBig,
  LoaderCircle,
  LucideAngularModule,
  Pencil,
  Plus,
  RefreshCw,
  Search,
  SlidersHorizontal,
  Trash2,
} from 'lucide-angular';
import { Observable } from 'rxjs';

import {
  FiltresFormations,
  FormateurOption,
  Formation,
  LIBELLE_STATUT_FORMATION,
  StatsFormations,
  StatutFormation,
  TriFormations,
} from '../../../core/admin/formations.models';
import { FormationsService } from '../../../core/admin/formations.service';
import { messageErreur } from '../../../core/erreurs';
import { NotificationService } from '../../../core/notification/notification.service';
import { Modale } from '../../../shared/modale/modale';
import { ListeGestion } from '../liste-gestion';
import { FormulaireFormation } from './formulaire-formation';

type Fenetre =
  | { type: 'formulaire'; formation: Formation | null }
  | { type: 'suppression'; formation: Formation }
  | { type: 'archivage'; formation: Formation };

export const TRIS_FORMATIONS: { valeur: TriFormations; libelle: string }[] = [
  { valeur: 'date-desc', libelle: 'Début : plus récent' },
  { valeur: 'date', libelle: 'Début : plus ancien' },
  { valeur: 'titre', libelle: 'Titre (A → Z)' },
  { valeur: 'prix', libelle: 'Prix croissant' },
  { valeur: 'prix-desc', libelle: 'Prix décroissant' },
  { valeur: 'inscrits', libelle: "Nombre d'inscrits" },
];

/**
 * BF-30 à BF-37 : catalogue des formations pour l'administration.
 * Recherche, filtres (catégorie, statut, formateur, prix, dates), tri, création, modification,
 * archivage et suppression contrôlée (RG-09).
 */
@Component({
  selector: 'app-formations',
  imports: [DatePipe, DecimalPipe, RouterLink, LucideAngularModule, Modale, FormulaireFormation],
  templateUrl: './formations.html',
  styleUrl: './formations.scss',
})
export class Formations extends ListeGestion<Formation, FiltresFormations> {
  private readonly api = inject(FormationsService);
  private readonly notifications = inject(NotificationService);

  protected readonly icones = {
    Archive, ArchiveRestore, ChevronLeft, ChevronRight, CircleAlert, Eye, LibraryBig, LoaderCircle, Pencil, Plus,
    RefreshCw, Search, SlidersHorizontal, Trash2,
  };
  protected readonly libelleStatut = LIBELLE_STATUT_FORMATION;
  protected readonly tris = TRIS_FORMATIONS;
  protected readonly stats = signal<StatsFormations | null>(null);
  protected readonly formateurs = signal<FormateurOption[]>([]);
  protected readonly filtresAvances = signal(false);

  protected readonly fenetre = signal<Fenetre | null>(null);
  protected readonly actionEnCours = signal(false);
  protected readonly erreurAction = signal<string | null>(null);

  constructor() {
    super({
      recherche: '', categorie: '', statut: '', formateurId: '', prixMin: '', prixMax: '', debutDu: '', debutAu: '',
      tri: 'date-desc', page: 0, taille: 10,
    });
    this.charger();
    this.api.formateurs().subscribe({ next: (f) => this.formateurs.set(f), error: () => {} });
  }

  protected override requete(f: FiltresFormations) {
    return this.api.lister(f);
  }

  protected override aChaqueChargement(): void {
    this.api.stats().subscribe({ next: (s) => this.stats.set(s), error: () => {} });
  }

  protected filtrerStatut(statut: string): void {
    this.filtrer({ statut: statut as StatutFormation | '' });
  }

  protected trier(tri: string): void {
    this.filtrer({ tri: tri as TriFormations });
  }

  /** Prix : on ne garde qu'un nombre positif (sinon le filtre est ignoré). */
  protected filtrerPrix(champ: 'prixMin' | 'prixMax', valeur: string): void {
    const n = Number(valeur);
    this.filtrer({ [champ]: valeur.trim() === '' || !Number.isFinite(n) || n < 0 ? '' : String(n) });
  }

  protected taux(f: Formation): number {
    return f.capaciteMax ? Math.min(100, Math.round((f.nbInscrits / f.capaciteMax) * 100)) : 0;
  }

  // ---------------- Fenêtres ----------------

  protected fenFormulaire() {
    const f = this.fenetre();
    return f?.type === 'formulaire' ? f : null;
  }
  protected fenSuppression() {
    const f = this.fenetre();
    return f?.type === 'suppression' ? f : null;
  }
  protected fenArchivage() {
    const f = this.fenetre();
    return f?.type === 'archivage' ? f : null;
  }

  protected ouvrirAjout(): void {
    this.fenetre.set({ type: 'formulaire', formation: null });
  }

  protected ouvrirModification(formation: Formation): void {
    this.fenetre.set({ type: 'formulaire', formation });
  }

  protected ouvrirSuppression(formation: Formation): void {
    this.erreurAction.set(null);
    this.fenetre.set({ type: 'suppression', formation });
  }

  protected ouvrirArchivage(formation: Formation): void {
    this.erreurAction.set(null);
    this.fenetre.set({ type: 'archivage', formation });
  }

  protected fermer(): void {
    if (!this.actionEnCours()) this.fenetre.set(null);
  }

  protected apresEnregistrement(formation: Formation): void {
    const creation = this.fenFormulaire()?.formation === null;
    this.fenetre.set(null);
    this.charger();
    this.notifications.succes(creation
      ? `La formation « ${formation.titre} » a été créée.`
      : `La formation « ${formation.titre} » a été modifiée.`);
  }

  // ---------------- Actions ----------------

  protected confirmerSuppression(): void {
    const fen = this.fenSuppression();
    if (!fen || this.actionEnCours()) return;
    this.executer(this.api.supprimer(fen.formation.id), `La formation « ${fen.formation.titre} » a été supprimée.`);
  }

  /** Archivage (depuis la fenêtre d'archivage ou de suppression impossible). */
  protected confirmerArchivage(formation: Formation): void {
    if (this.actionEnCours()) return;
    this.executer(this.api.archiver(formation.id),
      `« ${formation.titre} » est archivée : elle n'apparaît plus dans le catalogue.`);
  }

  protected desarchiver(formation: Formation): void {
    if (this.actionEnCours()) return;
    this.actionEnCours.set(true);
    this.api.desarchiver(formation.id).subscribe({
      next: () => {
        this.actionEnCours.set(false);
        this.charger();
        this.notifications.succes(`« ${formation.titre} » est de nouveau dans le catalogue.`);
      },
      error: (e) => {
        this.actionEnCours.set(false);
        this.notifications.erreur(messageErreur(e));
      },
    });
  }

  private executer(appel: Observable<unknown>, succes: string): void {
    this.actionEnCours.set(true);
    this.erreurAction.set(null);
    appel.subscribe({
      next: () => {
        this.actionEnCours.set(false);
        this.fenetre.set(null);
        this.charger();
        this.notifications.succes(succes);
      },
      error: (e) => {
        this.actionEnCours.set(false);
        this.erreurAction.set(messageErreur(e));
      },
    });
  }
}
