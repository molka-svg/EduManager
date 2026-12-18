import { DatePipe } from '@angular/common';
import { Component, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import {
  ChevronLeft,
  ChevronRight,
  CircleAlert,
  Download,
  Eye,
  GraduationCap,
  LoaderCircle,
  LucideAngularModule,
  Pencil,
  Plus,
  RefreshCw,
  Search,
  Trash2,
} from 'lucide-angular';

import { NIVEAUX, Niveau, StatutProfil } from '../../../core/admin/commun.models';
import { Etudiant, FiltresEtudiants, StatsEtudiants } from '../../../core/admin/etudiants.models';
import { EtudiantsService } from '../../../core/admin/etudiants.service';
import { messageErreur } from '../../../core/erreurs';
import { NotificationService } from '../../../core/notification/notification.service';
import { Identifiants } from '../../../shared/identifiants/identifiants';
import { Modale } from '../../../shared/modale/modale';
import { ListeGestion } from '../liste-gestion';
import { EtudiantEnregistre, FormulaireEtudiant } from './formulaire-etudiant';

type Fenetre =
  | { type: 'formulaire'; etudiant: Etudiant | null }
  | { type: 'suppression'; etudiant: Etudiant }
  | { type: 'identifiants'; email: string; motDePasse: string };

/** BF-10 à BF-16 : liste, recherche, filtres, ajout, modification et suppression des étudiants. */
@Component({
  selector: 'app-etudiants',
  imports: [DatePipe, RouterLink, LucideAngularModule, Modale, FormulaireEtudiant, Identifiants],
  templateUrl: './etudiants.html',
  styleUrl: './etudiants.scss',
})
export class Etudiants extends ListeGestion<Etudiant, FiltresEtudiants> {
  private readonly api = inject(EtudiantsService);
  private readonly notifications = inject(NotificationService);

  protected readonly icones = {
    ChevronLeft, ChevronRight, CircleAlert, Download, Eye, GraduationCap, LoaderCircle, Pencil, Plus, RefreshCw, Search,
    Trash2,
  };
  protected readonly niveaux = NIVEAUX;
  protected readonly stats = signal<StatsEtudiants | null>(null);
  protected readonly exportEnCours = signal(false);

  protected readonly fenetre = signal<Fenetre | null>(null);
  protected readonly suppressionEnCours = signal(false);
  protected readonly erreurSuppression = signal<string | null>(null);

  constructor() {
    super({ recherche: '', niveau: '', statut: '', tri: 'nom', page: 0, taille: 10 });
    this.charger();
  }

  protected override requete(f: FiltresEtudiants) {
    return this.api.lister(f);
  }

  protected override aChaqueChargement(): void {
    this.api.stats().subscribe({ next: (s) => this.stats.set(s), error: () => {} });
  }

  /** BF-70 : télécharge la liste filtrée (toutes les pages) au format CSV. */
  protected exporter(): void {
    if (this.exportEnCours()) return;
    this.exportEnCours.set(true);
    this.api.exporter(this.filtres()).subscribe({
      next: () => {
        this.exportEnCours.set(false);
        this.notifications.succes('La liste des étudiants a été exportée.');
      },
      error: (e) => {
        this.exportEnCours.set(false);
        this.notifications.erreur(messageErreur(e));
      },
    });
  }

  protected filtrerNiveau(niveau: string): void {
    this.filtrer({ niveau: niveau as Niveau | '' });
  }

  protected filtrerStatut(statut: string): void {
    this.filtrer({ statut: statut as StatutProfil | '' });
  }

  protected trier(tri: string): void {
    this.filtrer({ tri: tri as FiltresEtudiants['tri'] });
  }

  /** Clic sur une pastille : remplace niveau et statut, garde la recherche. */
  protected filtreRapide(niveau: Niveau | '', statut: StatutProfil | ''): void {
    this.filtrer({ niveau, statut });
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
  protected fenIdentifiants() {
    const f = this.fenetre();
    return f?.type === 'identifiants' ? f : null;
  }

  protected ouvrirAjout(): void {
    this.fenetre.set({ type: 'formulaire', etudiant: null });
  }

  protected ouvrirModification(etudiant: Etudiant): void {
    this.fenetre.set({ type: 'formulaire', etudiant });
  }

  protected ouvrirSuppression(etudiant: Etudiant): void {
    this.erreurSuppression.set(null);
    this.fenetre.set({ type: 'suppression', etudiant });
  }

  protected fermer(): void {
    if (!this.suppressionEnCours()) this.fenetre.set(null);
  }

  protected apresEnregistrement(resultat: EtudiantEnregistre): void {
    this.charger();
    const nom = `${resultat.etudiant.prenom} ${resultat.etudiant.nom}`;
    if (resultat.motDePasse) {
      this.fenetre.set({ type: 'identifiants', email: resultat.etudiant.email, motDePasse: resultat.motDePasse });
      this.notifications.succes(`${nom} a été ajouté(e).`);
    } else {
      this.fenetre.set(null);
      this.notifications.succes(`La fiche de ${nom} a été modifiée.`);
    }
  }

  protected confirmerSuppression(): void {
    const fen = this.fenSuppression();
    if (!fen || this.suppressionEnCours()) return;
    this.suppressionEnCours.set(true);
    this.erreurSuppression.set(null);
    this.api.supprimer(fen.etudiant.id).subscribe({
      next: () => {
        this.suppressionEnCours.set(false);
        this.fenetre.set(null);
        this.charger();
        this.notifications.succes(`${fen.etudiant.prenom} ${fen.etudiant.nom} a été supprimé(e).`);
      },
      error: (e) => {
        this.suppressionEnCours.set(false);
        this.erreurSuppression.set(messageErreur(e));
      },
    });
  }
}
