import { DatePipe, DecimalPipe } from '@angular/common';
import { Component, computed, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { ChartData, ChartOptions } from 'chart.js';
import { BaseChartDirective, provideCharts, withDefaultRegisterables } from 'ng2-charts';
import {
  ArrowRight,
  BookOpen,
  ChartColumn,
  CircleAlert,
  ClipboardList,
  Euro,
  GraduationCap,
  LucideAngularModule,
  Plus,
  RefreshCw,
  Star,
  Users,
} from 'lucide-angular';
import { forkJoin } from 'rxjs';

import { AuthService } from '../../../core/auth/auth.service';
import { Formation, LIBELLE_STATUT_FORMATION } from '../../../core/admin/formations.models';
import { FormationsService } from '../../../core/admin/formations.service';
import { Inscription } from '../../../core/admin/inscriptions.models';
import { InscriptionsService } from '../../../core/admin/inscriptions.service';
import { Statistiques } from '../../../core/admin/statistiques.models';
import { StatistiquesService } from '../../../core/admin/statistiques.service';
import { messageErreur } from '../../../core/erreurs';
import {
  COULEURS,
  COULEUR_AUTRES,
  PALETTE_CATEGORIES,
  VALEURS_EN_BOUT,
  configurerChartJs,
  optionsBarresHorizontales,
} from '../statistiques/graphiques';

interface Donnees {
  stats: Statistiques;
  prochaines: Formation[];
  recentes: Inscription[];
}

/** Aujourd'hui au format "2026-12-18" (filtre de date de l'API). */
function aujourdhui(): string {
  return new Date().toISOString().slice(0, 10);
}

/**
 * Tableau de bord de l'administrateur (BF-05, BF-60 à BF-65) : indicateurs clés, prix moyen et
 * note moyenne, trois graphiques (Top 5 des formations, formations par catégorie, inscriptions
 * par mois), Top 5 des étudiants, prochaines formations et dernières inscriptions.
 * Les statistiques détaillées restent sur la page « Statistiques ».
 */
@Component({
  selector: 'app-tableau-de-bord-admin',
  imports: [DatePipe, DecimalPipe, RouterLink, LucideAngularModule, BaseChartDirective],
  providers: [provideCharts(withDefaultRegisterables())],
  templateUrl: './tableau-de-bord.html',
  styleUrl: './tableau-de-bord.scss',
})
export class TableauDeBordAdmin {
  private readonly statistiques = inject(StatistiquesService);
  private readonly formations = inject(FormationsService);
  private readonly inscriptions = inject(InscriptionsService);
  private readonly auth = inject(AuthService);

  protected readonly icones = {
    ArrowRight, BookOpen, ChartColumn, CircleAlert, ClipboardList, Euro, GraduationCap, Plus, RefreshCw, Star, Users,
  };
  protected readonly libelleStatut = LIBELLE_STATUT_FORMATION;
  protected readonly maintenant = new Date();
  protected readonly utilisateur = this.auth.utilisateur;
  protected readonly salutation = this.maintenant.getHours() >= 18 || this.maintenant.getHours() < 5 ? 'Bonsoir' : 'Bonjour';

  protected readonly donnees = signal<Donnees | null>(null);
  protected readonly chargement = signal(true);
  protected readonly erreur = signal<string | null>(null);

  constructor() {
    configurerChartJs();
    this.charger();
  }

  protected charger(): void {
    this.chargement.set(true);
    this.erreur.set(null);
    forkJoin({
      stats: this.statistiques.charger(),
      prochaines: this.formations.lister({
        recherche: '', categorie: '', statut: '', formateurId: '', prixMin: '', prixMax: '',
        debutDu: aujourdhui(), debutAu: '', tri: 'date', page: 0, taille: 8,
      }),
      recentes: this.inscriptions.lister({ recherche: '', formationId: '', etudiantId: '', statut: '', page: 0, taille: 5 }),
    }).subscribe({
      next: ({ stats, prochaines, recentes }) => {
        const donnees: Donnees = {
          stats,
          // Les formations archivées n'acceptent plus d'inscriptions : elles ne sont pas « à venir »
          prochaines: prochaines.contenu.filter((f) => f.statut !== 'ARCHIVEE').slice(0, 5),
          recentes: recentes.contenu,
        };
        // Chart.js mesure les libellés au premier dessin : on attend la police du site
        document.fonts.ready.then(() => {
          this.donnees.set(donnees);
          this.chargement.set(false);
        });
      },
      error: (e) => {
        this.erreur.set(messageErreur(e));
        this.chargement.set(false);
      },
    });
  }

  protected taux(f: Formation): number {
    return f.capaciteMax ? Math.min(100, Math.round((f.nbInscrits / f.capaciteMax) * 100)) : 0;
  }

  protected initiales(prenom: string, nom: string): string {
    return `${prenom?.[0] ?? ''}${nom?.[0] ?? ''}`.toUpperCase();
  }

  /** Nombre de jours avant le début d'une formation. */
  protected joursAvant(f: Formation): number {
    return Math.max(0, Math.ceil((new Date(f.dateDebut).getTime() - this.maintenant.getTime()) / 86_400_000));
  }

  // ---------------- Graphique 1 : Top 5 des formations (BF-64) ----------------

  protected readonly top5 = computed<ChartData<'bar'> | null>(() => {
    const d = this.donnees()?.stats;
    if (!d?.top5Formations.length) return null;
    return {
      labels: d.top5Formations.map((f) => f.titre),
      datasets: [{
        label: 'Inscrits', data: d.top5Formations.map((f) => f.nbInscrits),
        backgroundColor: COULEURS.serie, hoverBackgroundColor: '#4c2a85',
        maxBarThickness: 20, borderRadius: { topRight: 4, bottomRight: 4 }, borderSkipped: false,
      }],
    };
  });

  protected readonly optionsTop5: ChartOptions<'bar'> = (() => {
    const o = optionsBarresHorizontales(false);
    o.layout = { padding: { right: 32 } };
    o.plugins!.tooltip = {
      callbacks: {
        label: (item) => {
          const f = this.donnees()?.stats.top5Formations[item.dataIndex];
          return f ? ` ${f.nbInscrits} inscrits sur ${f.capaciteMax} places` : '';
        },
      },
    };
    return o;
  })();
  protected readonly pluginsTop5 = [VALEURS_EN_BOUT];

  // ---------------- Graphique 2 : formations par catégorie (BF-62) ----------------

  protected readonly categories = computed(() => {
    const liste = this.donnees()?.stats.formationsParCategorie ?? [];
    const total = liste.reduce((t, c) => t + c.nbFormations, 0) || 1;
    const visibles = liste.length > PALETTE_CATEGORIES.length ? liste.slice(0, PALETTE_CATEGORIES.length - 1) : liste;
    const reste = liste.slice(visibles.length);
    const lignes = visibles.map((c, i) => ({ nom: c.categorie, nb: c.nbFormations, couleur: PALETTE_CATEGORIES[i] }));
    if (reste.length) {
      lignes.push({ nom: 'Autres', nb: reste.reduce((t, c) => t + c.nbFormations, 0), couleur: COULEUR_AUTRES });
    }
    return lignes.map((l) => ({ ...l, part: Math.round((100 * l.nb) / total) }));
  });

  protected readonly parCategorie = computed<ChartData<'doughnut'> | null>(() => {
    const c = this.categories();
    if (!c.length) return null;
    return {
      labels: c.map((x) => x.nom),
      datasets: [{
        data: c.map((x) => x.nb), backgroundColor: c.map((x) => x.couleur),
        borderColor: COULEURS.surface, borderWidth: 2, hoverOffset: 6,
      }],
    };
  });

  protected readonly optionsCategorie: ChartOptions<'doughnut'> = {
    maintainAspectRatio: false,
    cutout: '62%',
    plugins: {
      legend: { display: false },
      tooltip: { callbacks: { label: (item) => ` ${item.formattedValue} formation${Number(item.raw) > 1 ? 's' : ''}` } },
    },
  };

  // ---------------- Graphique 3 : inscriptions par mois ----------------

  private readonly formatMois = new Intl.DateTimeFormat('fr-FR', { month: 'short', timeZone: 'UTC' });

  protected readonly parMois = computed<ChartData<'bar'> | null>(() => {
    const mois = this.donnees()?.stats.inscriptionsParMois ?? [];
    if (!mois.length) return null;
    return {
      labels: mois.map((m) => {
        const [a, n] = m.mois.split('-').map(Number);
        return this.formatMois.format(new Date(Date.UTC(a, n - 1, 1)));
      }),
      datasets: [{
        label: 'Inscriptions', data: mois.map((m) => m.nbInscriptions),
        backgroundColor: COULEURS.serie, hoverBackgroundColor: '#4c2a85',
        maxBarThickness: 18, borderRadius: { topLeft: 4, topRight: 4 }, borderSkipped: false,
      }],
    };
  });

  protected readonly optionsMois: ChartOptions<'bar'> = {
    maintainAspectRatio: false,
    scales: {
      x: { grid: { display: false }, border: { display: false } },
      y: { beginAtZero: true, grid: { color: COULEURS.grille }, border: { display: false }, ticks: { precision: 0 } },
    },
    plugins: {
      legend: { display: false },
      tooltip: { displayColors: false, callbacks: { label: (item) => `${item.formattedValue} inscription${Number(item.raw) > 1 ? 's' : ''}` } },
    },
  };
}
