import { Component, inject } from '@angular/core';
import { CircleAlert, CircleCheck, Info, LucideAngularModule, X } from 'lucide-angular';

import { NotificationService } from '../../core/notification/notification.service';

/** Affiche les messages de confirmation et d'erreur en bas à droite. */
@Component({
  selector: 'app-notifications',
  imports: [LucideAngularModule],
  template: `
    <div class="pile" aria-live="polite">
      @for (n of service.notifications(); track n.id) {
        <div class="notification apparition" [class]="n.type" role="status">
          <lucide-icon [img]="n.type === 'succes' ? CircleCheck : n.type === 'erreur' ? CircleAlert : Info" [size]="20" />
          <span>{{ n.message }}</span>
          <button type="button" (click)="service.fermer(n.id)" aria-label="Fermer"><lucide-icon [img]="X" [size]="16" /></button>
        </div>
      }
    </div>
  `,
  styles: `
    .pile { position: fixed; right: 1rem; bottom: 1rem; z-index: 100; display: grid; gap: .6rem; width: min(380px, calc(100vw - 2rem)); }
    .notification {
      display: flex; align-items: center; gap: .7rem;
      padding: .85rem .9rem .85rem 1rem; border-radius: var(--rayon-m);
      background: var(--violet-950); color: #fff; box-shadow: var(--ombre-l); font-size: .9rem;
    }
    .notification span { flex: 1; }
    .succes lucide-icon:first-child { color: #6ee7b7; }
    .erreur lucide-icon:first-child { color: var(--peche-500); }
    .info lucide-icon:first-child { color: var(--violet-200); }
    button { display: grid; place-items: center; width: 28px; height: 28px; border: 0; border-radius: 8px; background: transparent; color: rgba(255,255,255,.7); cursor: pointer; }
    button:hover { background: rgba(255,255,255,.12); color: #fff; }
  `,
})
export class Notifications {
  protected readonly service = inject(NotificationService);
  protected readonly CircleAlert = CircleAlert;
  protected readonly CircleCheck = CircleCheck;
  protected readonly Info = Info;
  protected readonly X = X;
}
