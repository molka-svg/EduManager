import { Component, computed, inject, input } from '@angular/core';
import { RouterLink } from '@angular/router';
import { Compass, Construction, LucideAngularModule, ShieldCheck } from 'lucide-angular';

import { AuthService } from '../../core/auth/auth.service';

type TypePage = 'construction' | 'acces-refuse' | 'introuvable';

const CONTENUS: Record<TypePage, { titre: string; message: string }> = {
  construction: {
    titre: 'Cette page arrive bientôt',
    message: "Nous y travaillons en ce moment. Elle fera partie d'une prochaine version d'EduManager.",
  },
  'acces-refuse': {
    titre: 'Cet espace ne vous est pas destiné',
    message: "Votre rôle ne permet pas d'ouvrir cette page. Si vous pensez que c'est une erreur, contactez l'administration.",
  },
  introuvable: {
    titre: 'Page introuvable',
    message: "L'adresse demandée n'existe pas, ou elle a changé.",
  },
};

/** Page d'information : en construction, accès refusé ou page introuvable (type et titre passés par la route). */
@Component({
  selector: 'app-page-info',
  imports: [RouterLink, LucideAngularModule],
  template: `
    <section class="info apparition" [class.plein-ecran]="type() === 'introuvable'">
      <span class="pastille" [class.alerte]="type() === 'acces-refuse'">
        <lucide-icon [img]="icone()" [size]="30" />
      </span>
      @if (rubrique()) { <p class="rubrique">{{ rubrique() }}</p> }
      <h1>{{ contenu().titre }}</h1>
      <p>{{ contenu().message }}</p>
      <a class="btn btn-secondaire" [routerLink]="accueil()">Revenir à l'accueil</a>
    </section>
  `,
  styles: `
    .info { max-width: 520px; margin: clamp(2rem, 8vh, 5rem) auto; text-align: center; }
    .plein-ecran { min-height: 80dvh; display: flex; flex-direction: column; align-items: center; justify-content: center; padding: 1.5rem; margin: 0 auto; }
    .pastille {
      display: inline-grid; place-items: center; width: 72px; height: 72px; margin-bottom: 1.2rem;
      border-radius: 24px; color: var(--violet-600); background: var(--violet-100);
    }
    .pastille.alerte { color: var(--erreur-600); background: var(--erreur-100); }
    .rubrique { margin: 0 0 .3rem; font-size: .8rem; font-weight: 700; letter-spacing: .12em; text-transform: uppercase; color: var(--violet-500); }
    p { color: var(--texte-doux); }
    .btn { margin-top: .5rem; }
  `,
})
export class PageInfo {
  private readonly auth = inject(AuthService);

  /** Valeurs fournies par "data" dans app.routes.ts (liaison activée par withComponentInputBinding). */
  readonly type = input<TypePage>('construction');
  readonly rubrique = input<string>('');

  protected readonly contenu = computed(() => CONTENUS[this.type()]);
  protected readonly icone = computed(() =>
    this.type() === 'acces-refuse' ? ShieldCheck : this.type() === 'introuvable' ? Compass : Construction,
  );
  protected readonly accueil = computed(() => (this.auth.estConnecte() ? this.auth.accueil() : '/connexion'));
}
