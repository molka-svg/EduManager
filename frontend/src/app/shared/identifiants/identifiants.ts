import { Component, inject, input, output } from '@angular/core';
import { BadgeCheck, Copy, LucideAngularModule, ShieldCheck } from 'lucide-angular';

import { NotificationService } from '../../core/notification/notification.service';

/**
 * Identifiants d'un compte qui vient d'être créé, affichés une seule fois
 * pour que l'administrateur les transmette (le mot de passe n'est jamais relisible ensuite).
 */
@Component({
  selector: 'app-identifiants',
  imports: [LucideAngularModule],
  template: `
    <div class="identifiants">
      <span class="icone-succes" aria-hidden="true"><lucide-icon [img]="icones.BadgeCheck" [size]="28" /></span>
      <p class="texte-fenetre">
        {{ message() }} Transmettez ces identifiants à la personne concernée.
        <strong>Le mot de passe ne sera plus affiché</strong> après la fermeture de cette fenêtre.
      </p>
      <dl>
        <div>
          <dt>E-mail</dt>
          <dd>
            <span>{{ email() }}</span>
            <button type="button" class="action" (click)="copier(email())" aria-label="Copier l'e-mail" title="Copier">
              <lucide-icon [img]="icones.Copy" [size]="16" />
            </button>
          </dd>
        </div>
        <div>
          <dt>Mot de passe provisoire</dt>
          <dd>
            <span class="mono">{{ motDePasse() }}</span>
            <button type="button" class="action" (click)="copier(motDePasse())" aria-label="Copier le mot de passe" title="Copier">
              <lucide-icon [img]="icones.Copy" [size]="16" />
            </button>
          </dd>
        </div>
      </dl>
      <p class="aide-champ">
        <lucide-icon [img]="icones.ShieldCheck" [size]="14" />
        Conseillez-lui de le modifier dès sa première connexion (« Mon mot de passe »).
      </p>
    </div>
    <div class="boutons">
      <button type="button" class="btn btn-secondaire" (click)="copier('E-mail : ' + email() + '\\nMot de passe : ' + motDePasse())">
        <lucide-icon [img]="icones.Copy" [size]="16" /> Tout copier
      </button>
      <button type="button" class="btn btn-primaire" (click)="termine.emit()">Terminé</button>
    </div>
  `,
})
export class Identifiants {
  private readonly notifications = inject(NotificationService);
  protected readonly icones = { BadgeCheck, Copy, ShieldCheck };

  readonly email = input.required<string>();
  readonly motDePasse = input.required<string>();
  readonly message = input('');
  readonly termine = output<void>();

  protected async copier(texte: string): Promise<void> {
    try {
      await navigator.clipboard.writeText(texte);
      this.notifications.info('Copié dans le presse-papiers.');
    } catch {
      this.notifications.erreur('Copie impossible : sélectionnez le texte et copiez-le manuellement.');
    }
  }
}
