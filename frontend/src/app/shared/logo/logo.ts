import { Component, input } from '@angular/core';

let compteurLogo = 0;

/** Logo EduManager : une feuille-livre stylisée, symbole d'un savoir qui grandit. */
@Component({
  selector: 'app-logo',
  template: `
    <span class="logo" [class.clair]="clair()">
      <svg viewBox="0 0 40 40" width="36" height="36" aria-hidden="true">
        <defs>
          <linearGradient [attr.id]="idDegrade" x1="0" y1="0" x2="1" y2="1">
            <stop offset="0" stop-color="#a07ef0" />
            <stop offset="1" stop-color="#ff9a76" />
          </linearGradient>
        </defs>
        <rect width="40" height="40" rx="12" [attr.fill]="'url(#' + idDegrade + ')'" />
        <path d="M11 27c0-7.5 4.5-13 13-15 1.2 6.8-2.4 13.6-9.5 15.2M11 27c2.6-3 5.6-5.4 9-7"
              fill="none" stroke="#fff" stroke-width="2.4" stroke-linecap="round" stroke-linejoin="round" />
        <path d="M11 29.5h18" stroke="#fff" stroke-width="2.4" stroke-linecap="round" />
      </svg>
      <span class="nom">Edu<strong>Manager</strong></span>
    </span>
  `,
  styles: `
    .logo { display: inline-flex; align-items: center; gap: .6rem; }
    .nom { font-family: var(--police-titre); font-size: 1.3rem; font-weight: 500; color: var(--violet-950); letter-spacing: -.01em; }
    .nom strong { font-weight: 700; }
    .clair .nom { color: #fff; }
  `,
})
export class Logo {
  readonly clair = input(false);
  /** Identifiant unique : deux logos sur la même page ne doivent pas partager leur dégradé. */
  protected readonly idDegrade = `logo-degrade-${++compteurLogo}`;
}
