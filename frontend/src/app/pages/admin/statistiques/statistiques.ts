import { DecimalPipe } from '@angular/common';
import { Component, computed, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { ChartData, ChartOptions } from 'chart.js';
import { BaseChartDirective, provideCharts, withDefaultRegisterables } from 'ng2-charts';
import {
  BookOpen,
  CircleAlert,
  ClipboardList,
  Euro,
  GraduationCap,
  LucideAngularModule,
  Percent,
  RefreshCw,
  Star,
  Users,
} from 'lucide-angular';

import { Statistiques as Donnees } from '../../../core/admin/statistiques.models';
import { StatistiquesService } from '../../../core/admin/statistiques.service';
import { messageErreur } from '../../../core/erreurs';
import {
  COULEURS,
  COULEUR_AUTRES,
  PALETTE_CATEGORIES,
  VALEURS_EN_BOUT,
  configurerChartJs,
  optionsBarresHorizontales,
} from './graphiques';

const MOIS = new Intl.DateTimeFormat('fr-FR', { month: 'short', year: '2-digit', timeZone: 'UTC' });

/**
 * BF-60 à BF-65 : tableau de bord statistique de l'administrateur.
 * Toutes les valeurs viennent d'un seul appel (GET /api/admin/statistiques),
 * chacune calculée côté serveur par une agrégation MongoDB.
 */
@Component({
  selector: 'app-statistiques',
  imports: [DecimalPipe, RouterLink, LucideAngularModule, BaseChartDirective],
  providers: [provideCharts(withDefaultRegisterables())],
  templateUrl: './statistiques.html',
  styleUrl: './statistiques.scss',
})
export class Statistiques {
  private readonly api = inject(StatistiquesService);

  protected readonly icones = { BookOpen, CircleAlert, ClipboardList, Euro, GraduationCap, Percent, RefreshCw, Star, Users };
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
    this.api.charger().subscribe({
      next: (d) => {
        // Chart.js mesure les libellés au premier dessin : on attend la police du site pour ne pas les couper
        document.fonts.ready.then(() => {
          this.donnees.set(d);
          this.chargement.set(false);
        });
      },
      error: (e) => {
        this.erreur.set(messageErreur(e));
        this.chargement.set(false);
      },
    });
  }

  // ---------------- BF-61 : inscriptions par formation (barres empilées inscrits / places libres) ----------------

  protected readonly optionsParFormation: ChartOptions<'bar'> = (() => {
    const o = optionsBarresHorizontales(true);
    o.plugins!.tooltip = {
      callbacks: {
        title: (items) => items[0]?.label ?? '',
        label: (item) => ` ${item.dataset.label} : ${item.formattedValue}`,
        footer: (items) => {
          const inscrits = Number(items.find((i) => i.datasetIndex === 0)?.raw ?? 0);
          const libres = Number(items.find((i) => i.datasetIndex === 1)?.raw ?? 0);
          const total = inscrits + libres;
          return total ? `Remplie à ${Math.round((100 * inscrits) / total)} %` : '';
        },
      },
    };
    return o;
  })();

  protected readonly parFormation = computed<ChartData<'bar'> | null>(() => {
    const d = this.donnees();
    if (!d) return null;
    const liste = d.inscriptionsParFormation;
    return {
      labels: liste.map((f) => f.titre),
      datasets: [
        {
          label: 'Inscrits', data: liste.map((f) => f.nbInscrits),
          backgroundColor: COULEURS.serie, hoverBackgroundColor: '#4c2a85',
          maxBarThickness: 14, borderRadius: 0, borderSkipped: false,
        },
        {
          // Séparation de 2 px (couleur du fond) entre les deux segments ; bout arrondi à 4 px
          label: 'Places libres', data: liste.map((f) => Math.max(f.capaciteMax - f.nbInscrits, 0)),
          backgroundColor: COULEURS.serieClaire, hoverBackgroundColor: '#d9cbfa',
          borderColor: COULEURS.surface, borderWidth: { left: 2, right: 0, top: 0, bottom: 0 },
          maxBarThickness: 14, borderRadius: { topRight: 4, bottomRight: 4 }, borderSkipped: false,
        },
      ],
    };
  });

  /** Hauteur du graphique selon le nombre de formations (26 px par barre). */
  protected readonly hauteurParFormation = computed(() =>
    Math.max(220, (this.donnees()?.inscriptionsParFormation.length ?? 0) * 26 + 40));

  // ---------------- BF-62 : formations par catégorie (anneau) ----------------

  /** Catégories avec leur couleur fixe ; au-delà de 7, les plus petites sont regroupées dans "Autres". */
  protected readonly categories = computed(() => {
    const d = this.donnees();
    if (!d) return [];
    const liste = d.formationsParCategorie;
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
        data: c.map((x) => x.nb),
        backgroundColor: c.map((x) => x.couleur),
        borderColor: COULEURS.surface, borderWidth: 2, hoverOffset: 6,
      }],
    };
  });

  protected readonly optionsParCategorie: ChartOptions<'doughnut'> = {
    maintainAspectRatio: false,
    cutout: '62%',
    plugins: {
      legend: { display: false }, // légende-tableau en HTML à côté
      tooltip: { callbacks: { label: (item) => ` ${item.formattedValue} formation${Number(item.raw) > 1 ? 's' : ''}` } },
    },
  };

  // ---------------- BF-64 : Top 5 des formations ----------------

  protected readonly top5Formations = computed<ChartData<'bar'> | null>(() => {
    const d = this.donnees();
    if (!d) return null;
    return {
      labels: d.top5Formations.map((f) => f.titre),
      datasets: [{
        label: 'Inscrits', data: d.top5Formations.map((f) => f.nbInscrits),
        backgroundColor: COULEURS.serie, hoverBackgroundColor: '#4c2a85',
        maxBarThickness: 22, borderRadius: { topRight: 4, bottomRight: 4 }, borderSkipped: false,
      }],
    };
  });

  protected readonly optionsTop5: ChartOptions<'bar'> = (() => {
    const o = optionsBarresHorizontales(false);
    o.layout = { padding: { right: 32 } }; // place pour la valeur écrite au bout des barres
    o.plugins!.tooltip = {
      callbacks: {
        label: (item) => {
          const f = this.donnees()?.top5Formations[item.dataIndex];
          return f ? ` ${f.nbInscrits} inscrits sur ${f.capaciteMax} places` : '';
        },
      },
    };
    return o;
  })();
  protected readonly pluginsTop5 = [VALEURS_EN_BOUT];

  // ---------------- Évolution mensuelle des inscriptions ----------------

  protected readonly parMois = computed<ChartData<'line'> | null>(() => {
    const d = this.donnees();
    if (!d) return null;
    return {
      labels: d.inscriptionsParMois.map((m) => this.libelleMois(m.mois)),
      datasets: [{
        label: 'Inscriptions', data: d.inscriptionsParMois.map((m) => m.nbInscriptions),
        borderColor: COULEURS.serie, borderWidth: 2, tension: 0.3,
        backgroundColor: 'rgba(99, 56, 184, .08)', fill: 'origin',
        pointRadius: 0, pointHoverRadius: 5, pointHitRadius: 16,
        pointHoverBackgroundColor: COULEURS.serie, pointHoverBorderColor: COULEURS.surface, pointHoverBorderWidth: 2,
      }],
    };
  });

  protected readonly optionsParMois: ChartOptions<'line'> = {
    maintainAspectRatio: false,
    interaction: { mode: 'index', intersect: false },
    scales: {
      x: { grid: { display: false }, border: { display: false } },
      y: { beginAtZero: true, grid: { color: COULEURS.grille }, border: { display: false }, ticks: { precision: 0 } },
    },
    plugins: {
      legend: { display: false },
      tooltip: { displayColors: false, callbacks: { label: (item) => `${item.formattedValue} inscription${Number(item.raw) > 1 ? 's' : ''}` } },
    },
  };

  protected libelleMois(mois: string): string {
    const [annee, m] = mois.split('-').map(Number);
    return MOIS.format(new Date(Date.UTC(annee, m - 1, 1)));
  }

  protected initiales(prenom: string, nom: string): string {
    return `${prenom?.[0] ?? ''}${nom?.[0] ?? ''}`.toUpperCase();
  }
}
