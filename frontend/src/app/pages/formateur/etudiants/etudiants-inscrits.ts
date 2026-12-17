
import { CommonModule } from '@angular/common';
import {
  Component,
  OnInit,
  inject,
  signal,
  computed
} from '@angular/core';

import {
  EspaceFormateurService
} from '../../../core/formateur/espace-formateur.service';

import {
  EtudiantInscrit
} from '../../../core/formateur/espace-formateur.models';

@Component({
  selector: 'app-etudiants-inscrits',
  standalone: true,
  imports: [CommonModule],
  templateUrl: './etudiants-inscrits.html',
  styleUrl: './etudiants-inscrits.scss'
})
export class EtudiantsInscrits implements OnInit {

  private readonly service = inject(EspaceFormateurService);

  etudiants = signal<EtudiantInscrit[]>([]);
  chargement = signal(true);
  erreur = signal('');
  recherche = signal('');
  formation = signal('');

  totalEtudiants = computed(() =>
    new Set(
      this.etudiants().map(e => e.etudiantId)
    ).size
  );

  formations = computed(() =>
    Array.from(
      new Map(
        this.etudiants().map(e => [
          e.formationId, e.formation
        ])
      ).entries()
    ).map(([id, titre]) => ({ id, titre }))
  );

  etudiantsFiltres = computed(() => {

    const texte = this.recherche().trim().toLowerCase();

    return this.etudiants().filter(e => {

      const correspondRecherche =
        `${e.prenom} ${e.nom} ${e.email} ${e.niveau}`
          .toLowerCase()
          .includes(texte);

      const correspondFormation =
        !this.formation() ||
        e.formationId === this.formation();

      return correspondRecherche && correspondFormation;
    });
  });

  ngOnInit(): void {
    this.charger();
  }

  charger(): void {

    this.chargement.set(true);
    this.erreur.set('');

    this.service.etudiantsInscrits().subscribe({

      next: (data) => {
        this.etudiants.set(data);
        this.chargement.set(false);
      },

      error: () => {
        this.erreur.set(
          'Impossible de charger les étudiants.'
        );
        this.chargement.set(false);
      }
    });
  }

  initiales(e: EtudiantInscrit): string {
    return (
      e.prenom.charAt(0) + e.nom.charAt(0)
    ).toUpperCase();
  }
}
