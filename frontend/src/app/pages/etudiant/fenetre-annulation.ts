import { DatePipe } from '@angular/common';
import { Component, inject, input, output, signal } from '@angular/core';
import { Ban, CircleAlert, LoaderCircle, LucideAngularModule } from 'lucide-angular';

import { MonInscription } from '../../core/etudiant/espace-etudiant.models';
import { EspaceEtudiantService } from '../../core/etudiant/espace-etudiant.service';
import { messageErreur } from '../../core/erreurs';

/** Contenu de la fenêtre « Annuler mon inscription » (BF-43) : confirmation obligatoire avant l'action. */
@Component({
  selector: 'app-fenetre-annulation',
  imports: [DatePipe, LucideAngularModule],
  template: `
    <div class="confirmation">
      <span class="icone-danger" aria-hidden="true"><lucide-icon [img]="icones.Ban" [size]="24" /></span>
      <div class="texte-fenetre">
        <p>Vous ne serez plus inscrit(e) à <strong>« {{ titre() }} »</strong>
           (début le {{ dateDebut() | date: 'd MMMM y' }}) et votre place sera libérée.</p>
        <p>Vous pourrez vous réinscrire tant que la formation n'a pas commencé, s'il reste des places.</p>
      </div>
    </div>
    @if (erreur(); as e) {
      <div class="alerte alerte-erreur" role="alert"><lucide-icon [img]="icones.CircleAlert" [size]="18" /> {{ e }}</div>
    }
    <div class="boutons">
      <button type="button" class="btn btn-fantome" (click)="garde.emit()" [disabled]="envoi()">Garder mon inscription</button>
      <button type="button" class="btn btn-danger" (click)="confirmer()" [disabled]="envoi()">
        @if (envoi()) { <lucide-icon class="tourne" [img]="icones.LoaderCircle" [size]="18" /> }
        Annuler l'inscription
      </button>
    </div>
  `,
})
export class FenetreAnnulation {
  private readonly api = inject(EspaceEtudiantService);

  readonly inscriptionId = input.required<string>();
  readonly titre = input.required<string>();
  readonly dateDebut = input.required<string>();
  readonly annulee = output<MonInscription>();
  readonly garde = output<void>();

  protected readonly icones = { Ban, CircleAlert, LoaderCircle };
  protected readonly envoi = signal(false);
  protected readonly erreur = signal<string | null>(null);

  protected confirmer(): void {
    if (this.envoi()) return;
    this.envoi.set(true);
    this.erreur.set(null);
    this.api.annuler(this.inscriptionId()).subscribe({
      next: (inscription) => {
        this.envoi.set(false);
        this.annulee.emit(inscription);
      },
      error: (e) => {
        this.envoi.set(false);
        this.erreur.set(messageErreur(e));
      },
    });
  }
}
