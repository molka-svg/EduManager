import { Chart, ChartOptions, Plugin, registerables } from 'chart.js';

/**
 * Réglages communs des graphiques Chart.js, alignés sur la charte d'EduManager.
 * Les couleurs sont en hexadécimal (Chart.js dessine sur un canvas : pas de variables CSS).
 */
export const COULEURS = {
  serie: '#6338b8',          // --violet-600 : série unique (barres, courbe)
  serieClaire: '#ede5fd',    // --violet-100 : places libres
  texte: '#1f1a2e',          // --texte
  texteDoux: '#615a75',      // --texte-doux
  grille: '#efeaf6',         // grille discrète
  surface: '#ffffff',
};

/**
 * Palette catégorielle (graphique circulaire), attribuée dans cet ordre fixe, jamais recyclée.
 * Ordre vérifié pour les daltonismes (écart minimal entre voisins ΔE 11,8).
 * Certaines teintes ont un contraste < 3:1 sur fond blanc : chaque part est donc aussi
 * nommée et chiffrée dans la légende-tableau à côté du graphique.
 */
export const PALETTE_CATEGORIES = ['#257de0', '#f47230', '#00b894', '#f2a600', '#ee7fac', '#008a17', '#6a4ce2'];
/** Au-delà de 7 catégories, les plus petites sont regroupées dans "Autres" (gris). */
export const COULEUR_AUTRES = '#9a94ab';

let configure = false;

/** Police et couleurs par défaut, une seule fois. */
export function configurerChartJs(): void {
  if (configure) return;
  configure = true;
  // Les éléments et plugins doivent être enregistrés avant de modifier leurs réglages par défaut
  Chart.register(...registerables);
  Chart.defaults.font.family = "'Plus Jakarta Sans', system-ui, sans-serif";
  Chart.defaults.font.size = 12;
  Chart.defaults.color = COULEURS.texteDoux;
  Chart.defaults.plugins.tooltip.backgroundColor = '#1c0f38';
  Chart.defaults.plugins.tooltip.padding = 10;
  Chart.defaults.plugins.tooltip.cornerRadius = 10;
  Chart.defaults.plugins.tooltip.titleFont = { weight: 'bold' };
  Chart.defaults.plugins.tooltip.boxPadding = 4;
}

/** Options d'un graphique en barres horizontales (une barre par libellé). */
export function optionsBarresHorizontales(empile: boolean): ChartOptions<'bar'> {
  return {
    indexAxis: 'y',
    maintainAspectRatio: false,
    animation: { duration: 400 },
    interaction: { mode: 'index', axis: 'y', intersect: false },
    scales: {
      x: {
        stacked: empile, beginAtZero: true,
        grid: { color: COULEURS.grille }, border: { display: false },
        ticks: { precision: 0 },
      },
      y: {
        stacked: empile,
        grid: { display: false }, border: { display: false },
        ticks: { color: COULEURS.texte, autoSkip: false, callback(v) {
          // Libellés plus courts sur petit écran (le titre complet reste dans l'infobulle)
          return tronquer(this.getLabelForValue(Number(v)), this.chart.width < 480 ? 16 : 30);
        } },
      },
    },
    plugins: { legend: { display: false } },
  };
}

/** Écrit la valeur au bout de chaque barre (utilisé seulement pour le Top 5 : peu de barres). */
export const VALEURS_EN_BOUT: Plugin<'bar'> = {
  id: 'valeursEnBout',
  afterDatasetsDraw(chart) {
    const { ctx } = chart;
    const meta = chart.getDatasetMeta(0);
    ctx.save();
    ctx.font = `600 12px ${Chart.defaults.font.family}`;
    ctx.fillStyle = COULEURS.texte;
    ctx.textBaseline = 'middle';
    meta.data.forEach((barre, i) => {
      const valeur = chart.data.datasets[0].data[i];
      ctx.fillText(String(valeur), barre.x + 8, barre.y);
    });
    ctx.restore();
  },
};

export function tronquer(texte: string, max: number): string {
  return texte.length > max ? texte.slice(0, max - 1) + '…' : texte;
}
