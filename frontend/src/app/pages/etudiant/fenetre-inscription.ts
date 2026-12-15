import { CurrencyPipe, DatePipe } from '@angular/common';
import { Component, inject, input, output, signal } from '@angular/core';
import { CalendarDays, CircleAlert, LoaderCircle, LucideAngularModule, UserRound } from 'lucide-angular';

import { FormationCatalogue, MonInscription } from '../../core/etudiant/espace-etudiant.models';
import { EspaceEtudiantService } from '../../core/etudiant/espace-etudiant.service';
import { messageErreur } from '../../core/erreurs';

/**
 * Contenu de la fenêtre « Confirmer mon inscription » (BF-40).
 * Les refus du serveur (déjà inscrit, formation complète, déjà commencée) s'affichent dans la fenêtre.
 */
@Component({
  selector: 'app-fenetre-inscription',
  imports: [CurrencyPipe, DatePipe, LucideAngularModule],
  template: `
    @let f = formation();
    <div class="texte-fenetre">
      <p>Vous allez vous inscrire à <strong>« {{ f.titre }} »</strong>.</p>
      <ul class="recap">
        <li><lucide-icon [img]="icones.CalendarDays" [size]="16" />
          Du {{ f.dateDebut | date: 'd MMMM y' }} au {{ f.dateFin | date: 'd MMMM y' }}</li>
        @if (f.formateur) { <li><lucide-icon [img]="icones.UserRound" [size]="16" /> {{ f.formateur }}</li> }
      </ul>
      <p class="prix">{{ f.prix | currency: 'EUR' : 'symbol' : '1.0-0' }} · {{ f.placesRestantes }}
        place{{ f.placesRestantes > 1 ? 's' : '' }} restante{{ f.placesRestantes > 1 ? 's' : '' }}</p>
      <p>Vous pourrez annuler votre inscription tant que la formation n'a pas commencé.</p>
    </div>
    @if (erreur(); as e) {
      <div class="alerte alerte-erreur" role="alert"><lucide-icon [img]="icones.CircleAlert" [size]="18" /> {{ e }}</div>
    }
    <div class="boutons">
      <button type="button" class="btn btn-fantome" (click)="annule.emit()" [disabled]="envoi()">Retour</button>
      <button type="button" class="btn btn-primaire" (click)="confirmer()" [disabled]="envoi()">
        @if (envoi()) { <lucide-icon class="tourne" [img]="icones.LoaderCircle" [size]="18" /> }
        Confirmer mon inscription
      </button>
    </div>
  `,
  styles: `
    .recap { list-style: none; margin: 0 0 .75rem; padding: 0; display: grid; gap: .35rem; }
    .recap li { display: flex; align-items: center; gap: .5rem; }
    .recap lucide-icon { color: var(--violet-500); }
    .prix { font-weight: 700; color: var(--violet-800); }
  `,
})
export class FenetreInscription {
  private readonly api = inject(EspaceEtudiantService);

  readonly formation = input.required<FormationCatalogue>();
  readonly inscrit = output<MonInscription>();
  readonly annule = output<void>();

  protected readonly icones = { CalendarDays, CircleAlert, LoaderCircle, UserRound };
  protected readonly envoi = signal(false);
  protected readonly erreur = signal<string | null>(null);

  protected confirmer(): void {
    if (this.envoi()) return;
    this.envoi.set(true);
    this.erreur.set(null);
    this.api.inscrire(this.formation().id).subscribe({
      next: (inscription) => {
        this.envoi.set(false);
        this.inscrit.emit(inscription);
      },
      error: (e) => {
        this.envoi.set(false);
        this.erreur.set(messageErreur(e));
      },
    });
  }
}
