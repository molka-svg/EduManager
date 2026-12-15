import { CurrencyPipe, DatePipe } from '@angular/common';
import { Component, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import {
  ChevronLeft,
  ChevronRight,
  CircleAlert,
  LibraryBig,
  LucideAngularModule,
  RefreshCw,
  Search,
} from 'lucide-angular';

import {
  FiltresCatalogue,
  FormationCatalogue,
  MonInscription,
  TriCatalogue,
} from '../../../core/etudiant/espace-etudiant.models';
import { EspaceEtudiantService } from '../../../core/etudiant/espace-etudiant.service';
import { NotificationService } from '../../../core/notification/notification.service';
import { Modale } from '../../../shared/modale/modale';
import { ListeGestion } from '../../admin/liste-gestion';
import { FenetreInscription } from '../fenetre-inscription';

/**
 * Catalogue des formations de l'étudiant (BF-30, BF-35 à BF-37, BF-40).
 * Recherche par mot-clé, filtres (catégorie, prix maximal, places disponibles), tri,
 * places restantes et bouton « S'inscrire » remplacé par « Complète » quand il n'y a plus de place (RG-04).
 */
@Component({
  selector: 'app-catalogue',
  imports: [CurrencyPipe, DatePipe, RouterLink, LucideAngularModule, Modale, FenetreInscription],
  templateUrl: './catalogue.html',
  styleUrl: './catalogue.scss',
})
export class Catalogue extends ListeGestion<FormationCatalogue, FiltresCatalogue> {
  private readonly api = inject(EspaceEtudiantService);
  private readonly notifications = inject(NotificationService);

  protected readonly icones = { ChevronLeft, ChevronRight, CircleAlert, LibraryBig, RefreshCw, Search };
  protected readonly categories = signal<string[]>([]);
  protected readonly prixMax = ['300', '500', '700', '1000'];
  protected readonly tris: { valeur: TriCatalogue; libelle: string }[] = [
    { valeur: 'date', libelle: 'Date de début' },
    { valeur: 'prix', libelle: 'Prix croissant' },
    { valeur: 'prix-desc', libelle: 'Prix décroissant' },
    { valeur: 'titre', libelle: 'Titre (A → Z)' },
    { valeur: 'inscrits', libelle: 'Les plus demandées' },
  ];
  /** Formation dont on confirme l'inscription */
  protected readonly aInscrire = signal<FormationCatalogue | null>(null);

  constructor() {
    super({ recherche: '', categorie: '', prixMax: '', periode: 'a-venir', disponibles: false, tri: 'date', page: 0, taille: 9 });
    this.charger();
    this.api.categories().subscribe({ next: (c) => this.categories.set(c), error: () => {} });
  }

  protected override requete(f: FiltresCatalogue) {
    return this.api.catalogue(f);
  }

  protected filtrerCategorie(categorie: string): void {
    this.filtrer({ categorie });
  }

  protected filtrerPrix(prixMax: string): void {
    this.filtrer({ prixMax });
  }

  protected filtrerPeriode(periode: string): void {
    this.filtrer({ periode: periode === 'toutes' ? 'toutes' : 'a-venir' });
  }

  protected filtrerDisponibles(disponibles: boolean): void {
    this.filtrer({ disponibles });
  }

  protected trier(tri: string): void {
    this.filtrer({ tri: tri as TriCatalogue });
  }

  protected apresInscription(i: MonInscription): void {
    this.aInscrire.set(null);
    this.charger();
    this.notifications.succes(`Inscription enregistrée : « ${i.formationTitre} ».`);
  }

  /** Teinte stable de l'étiquette d'une catégorie (même catégorie = même couleur). */
  protected teinte(categorie: string): string {
    let somme = 0;
    for (const c of categorie ?? '') somme = (somme * 31 + c.charCodeAt(0)) % 997;
    return 'badge teinte-' + ((somme % 5) + 1);
  }

  /** Numéros de page affichés (0-based) : au plus 5, centrés sur la page courante. */
  protected numerosDePage(courante: number, total: number): number[] {
    const debut = Math.max(0, Math.min(courante - 2, total - 5));
    return Array.from({ length: Math.min(5, total) }, (_, i) => debut + i);
  }

  /** Classe de couleur des places restantes : vert, orange (moins de 20 %), rouge (complet). */
  protected niveauPlaces(f: FormationCatalogue): string {
    if (f.placesRestantes === 0) return 'pleine';
    return f.placesRestantes / f.capaciteMax <= 0.2 ? 'presque' : '';
  }
}
