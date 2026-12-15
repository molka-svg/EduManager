import { Component, ElementRef, effect, input, output, viewChild } from '@angular/core';
import { LucideAngularModule, X } from 'lucide-angular';

/**
 * Fenêtre modale basée sur l'élément natif <dialog> :
 * le navigateur gère le focus, la touche Échap et l'arrière-plan inerte (accessibilité).
 */
@Component({
  selector: 'app-modale',
  imports: [LucideAngularModule],
  template: `
    <dialog #dialogue class="modale" [class.large]="large()" (cancel)="$event.preventDefault(); fermer.emit()"
            (click)="clicFond($event)" [attr.aria-labelledby]="'titre-' + identifiant">
      <div class="cadre">
        <header>
          <h2 [id]="'titre-' + identifiant">{{ titre() }}</h2>
          <button type="button" class="fermer" (click)="fermer.emit()" aria-label="Fermer">
            <lucide-icon [img]="X" [size]="20" />
          </button>
        </header>
        <div class="corps"><ng-content /></div>
      </div>
    </dialog>
  `,
  styles: `
    .modale {
      width: min(520px, calc(100vw - 2rem)); max-height: calc(100dvh - 2rem);
      padding: 0; border: 0; border-radius: var(--rayon-l);
      background: var(--surface); color: var(--texte);
      box-shadow: var(--ombre-l);
    }
    .modale.large { width: min(640px, calc(100vw - 2rem)); }
    .modale[open] { animation: apparition .25s cubic-bezier(.2, .7, .2, 1); }
    .modale::backdrop { background: rgba(28, 15, 56, .45); backdrop-filter: blur(3px); }
    .cadre { display: flex; flex-direction: column; max-height: calc(100dvh - 2rem); }
    header {
      display: flex; align-items: center; justify-content: space-between; gap: 1rem;
      padding: 1.25rem 1.25rem .5rem 1.5rem;
    }
    h2 { margin: 0; font-size: 1.3rem; }
    .corps { padding: .5rem 1.5rem 1.5rem; overflow-y: auto; }
    .fermer {
      display: grid; place-items: center; width: 38px; height: 38px; flex: none;
      border: 0; border-radius: var(--rayon-s); background: transparent; color: var(--texte-doux); cursor: pointer;
    }
    .fermer:hover { background: var(--violet-50); color: var(--violet-700); }
  `,
})
export class Modale {
  private static compteur = 0;
  protected readonly identifiant = ++Modale.compteur;
  protected readonly X = X;

  readonly ouverte = input(false);
  readonly titre = input('');
  readonly large = input(false);
  readonly fermer = output<void>();

  private readonly dialogue = viewChild.required<ElementRef<HTMLDialogElement>>('dialogue');

  constructor() {
    effect(() => {
      const d = this.dialogue().nativeElement;
      if (this.ouverte() && !d.open) d.showModal();
      if (!this.ouverte() && d.open) d.close();
    });
  }

  /** Un clic sur le fond (en dehors du cadre) ferme la fenêtre. */
  protected clicFond(evenement: MouseEvent): void {
    if (evenement.target === this.dialogue().nativeElement) this.fermer.emit();
  }
}
