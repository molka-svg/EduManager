import { Component, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import {
  ChevronLeft,
  ChevronRight,
  CircleAlert,
  Eye,
  LoaderCircle,
  LucideAngularModule,
  Pencil,
  Plus,
  Presentation,
  RefreshCw,
  Search,
  Trash2,
} from 'lucide-angular';

import { StatutProfil } from '../../../core/admin/commun.models';
import { FiltresFormateurs, Formateur, StatsFormateurs } from '../../../core/admin/formateurs.models';
import { FormateursService } from '../../../core/admin/formateurs.service';
import { messageErreur } from '../../../core/erreurs';
import { NotificationService } from '../../../core/notification/notification.service';
import { Identifiants } from '../../../shared/identifiants/identifiants';
import { Modale } from '../../../shared/modale/modale';
import { ListeGestion } from '../liste-gestion';
import { FormateurEnregistre, FormulaireFormateur } from './formulaire-formateur';

type Fenetre =
  | { type: 'formulaire'; formateur: Formateur | null }
  | { type: 'suppression'; formateur: Formateur }
  | { type: 'identifiants'; email: string; motDePasse: string };

/** BF-20 à BF-24 : liste, recherche, ajout, modification et suppression des formateurs. */
@Component({
  selector: 'app-formateurs',
  imports: [RouterLink, LucideAngularModule, Modale, FormulaireFormateur, Identifiants],
  templateUrl: './formateurs.html',
  styleUrl: './formateurs.scss',
})
export class Formateurs extends ListeGestion<Formateur, FiltresFormateurs> {
  private readonly api = inject(FormateursService);
  private readonly notifications = inject(NotificationService);

  protected readonly icones = {
    ChevronLeft, ChevronRight, CircleAlert, Eye, LoaderCircle, Pencil, Plus, Presentation, RefreshCw, Search, Trash2,
  };
  protected readonly stats = signal<StatsFormateurs | null>(null);

  protected readonly fenetre = signal<Fenetre | null>(null);
  protected readonly suppressionEnCours = signal(false);
  protected readonly erreurSuppression = signal<string | null>(null);

  constructor() {
    super({ recherche: '', specialite: '', statut: '', page: 0, taille: 10 });
    this.charger();
  }

  protected override requete(f: FiltresFormateurs) {
    return this.api.lister(f);
  }

  protected override aChaqueChargement(): void {
    this.api.stats().subscribe({ next: (s) => this.stats.set(s), error: () => {} });
  }

  protected filtrerSpecialite(specialite: string): void {
    this.filtrer({ specialite });
  }

  protected filtrerStatut(statut: string): void {
    this.filtrer({ statut: statut as StatutProfil | '' });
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
    this.fenetre.set({ type: 'formulaire', formateur: null });
  }

  protected ouvrirModification(formateur: Formateur): void {
    this.fenetre.set({ type: 'formulaire', formateur });
  }

  protected ouvrirSuppression(formateur: Formateur): void {
    this.erreurSuppression.set(null);
    this.fenetre.set({ type: 'suppression', formateur });
  }

  protected fermer(): void {
    if (!this.suppressionEnCours()) this.fenetre.set(null);
  }

  protected apresEnregistrement(resultat: FormateurEnregistre): void {
    this.charger();
    const nom = `${resultat.formateur.prenom} ${resultat.formateur.nom}`;
    if (resultat.motDePasse) {
      this.fenetre.set({ type: 'identifiants', email: resultat.formateur.email, motDePasse: resultat.motDePasse });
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
    this.api.supprimer(fen.formateur.id).subscribe({
      next: () => {
        this.suppressionEnCours.set(false);
        this.fenetre.set(null);
        this.charger();
        this.notifications.succes(`${fen.formateur.prenom} ${fen.formateur.nom} a été supprimé(e).`);
      },
      error: (e) => {
        this.suppressionEnCours.set(false);
        this.erreurSuppression.set(messageErreur(e));
      },
    });
  }
}
