import { Directive, OnDestroy, computed, signal } from '@angular/core';
import { Observable } from 'rxjs';

import { PageReponse } from '../../core/admin/commun.models';
import { messageErreur } from '../../core/erreurs';

/** Filtres communs à toutes les listes paginées. */
export interface FiltresDeBase {
  recherche: string;
  page: number;
  taille: number;
}

/** Champs qui ne comptent pas comme un "filtre actif" (le bouton "Effacer les filtres" les ignore). */
const CHAMPS_NEUTRES = ['page', 'taille', 'tri'];

/**
 * Logique commune des pages de liste de l'administration :
 * filtres, recherche différée, pagination, chargement et erreurs.
 * Chaque page fournit seulement la requête à exécuter (requete()).
 */
@Directive()
export abstract class ListeGestion<T, F extends FiltresDeBase> implements OnDestroy {
  protected readonly filtres = signal<F>({} as F);
  protected readonly page = signal<PageReponse<T> | null>(null);
  protected readonly chargement = signal(true);
  protected readonly erreurChargement = signal<string | null>(null);

  /** true si au moins un filtre diffère de sa valeur de départ. */
  protected readonly filtresActifs = computed(() => {
    const f = this.filtres() as unknown as Record<string, unknown>;
    const depart = this.filtresInitiaux as unknown as Record<string, unknown>;
    return Object.keys(depart).some((cle) =>
      !CHAMPS_NEUTRES.includes(cle) && String(f[cle] ?? '').trim() !== String(depart[cle] ?? '').trim());
  });

  /** "11 – 20 sur 34" */
  protected readonly plage = computed(() => {
    const p = this.page();
    if (!p || p.total === 0) return '';
    const debut = p.page * p.taille + 1;
    return `${debut} – ${Math.min(debut + p.contenu.length - 1, p.total)} sur ${p.total}`;
  });

  private minuteurRecherche?: ReturnType<typeof setTimeout>;
  private numeroRequete = 0;

  protected constructor(private readonly filtresInitiaux: F) {
    this.filtres.set({ ...filtresInitiaux });
  }

  /** La requête HTTP de la page, pour des filtres donnés. */
  protected abstract requete(filtres: F): Observable<PageReponse<T>>;

  /** Appelé à chaque rechargement (pour rafraîchir des compteurs par exemple). */
  protected aChaqueChargement(): void {}

  ngOnDestroy(): void {
    clearTimeout(this.minuteurRecherche);
  }

  protected charger(): void {
    const numero = ++this.numeroRequete;
    this.chargement.set(true);
    this.erreurChargement.set(null);
    this.aChaqueChargement();

    this.requete(this.filtres()).subscribe({
      next: (page) => {
        // Une requête plus récente est partie entre-temps : on ignore cette réponse périmée
        if (numero !== this.numeroRequete) return;
        // Page devenue vide (après une suppression sur la dernière page) : on recule
        if (page.contenu.length === 0 && page.page > 0) {
          this.filtres.update((f) => ({ ...f, page: Math.max(page.totalPages - 1, 0) }));
          this.charger();
          return;
        }
        this.page.set(page);
        this.chargement.set(false);
      },
      error: (e) => {
        if (numero !== this.numeroRequete) return;
        this.erreurChargement.set(messageErreur(e));
        this.chargement.set(false);
      },
    });
  }

  /** Recherche : on attend 300 ms après la dernière frappe avant d'interroger le serveur. */
  protected rechercher(texte: string): void {
    this.filtres.update((f) => ({ ...f, recherche: texte, page: 0 }));
    clearTimeout(this.minuteurRecherche);
    this.minuteurRecherche = setTimeout(() => this.charger(), 300);
  }

  /** Change un ou plusieurs filtres et revient à la première page. */
  protected filtrer(changements: Partial<F>): void {
    clearTimeout(this.minuteurRecherche);
    this.filtres.update((f) => ({ ...f, ...changements, page: 0 }));
    this.charger();
  }

  protected reinitialiserFiltres(): void {
    this.filtrer({ ...this.filtresInitiaux, taille: this.filtres().taille });
  }

  protected allerPage(page: number): void {
    this.filtres.update((f) => ({ ...f, page }));
    this.charger();
  }

  protected changerTaille(taille: string): void {
    this.filtrer({ taille: Number(taille) } as Partial<F>);
  }

  protected initiales(prenom: string, nom: string): string {
    return `${prenom?.[0] ?? ''}${nom?.[0] ?? ''}`.toUpperCase();
  }
}
