import { CommonModule } from '@angular/common';
import {
  Component,
  OnInit,
  inject,
  signal,
  computed
} from '@angular/core';

import { RouterLink } from '@angular/router';
import { forkJoin } from 'rxjs';

import {
  EspaceFormateurService
} from '../../../core/formateur/espace-formateur.service';

import {
  FormationFormateur,
  EtudiantInscrit
} from '../../../core/formateur/espace-formateur.models';

@Component({
  selector: 'app-tableau-de-bord-formateur',
  standalone: true,
  imports: [CommonModule, RouterLink],
  templateUrl: './tableau-de-bord.html',
  styleUrl: './tableau-de-bord.scss'
})
export class TableauDeBordFormateur implements OnInit {

  private readonly service = inject(EspaceFormateurService);

  formations = signal<FormationFormateur[]>([]);
  etudiants = signal<EtudiantInscrit[]>([]);

  chargement = signal(true);
  erreur = signal('');

  nombreFormations = computed(() =>
    this.formations().length
  );

  nombreEtudiants = computed(() =>
    new Set(
      this.etudiants().map(e => e.etudiantId)
    ).size
  );

  nombreInscriptions = computed(() =>
    this.etudiants().length
  );

  moyenneGlobale = computed(() =>
    this.calculerMoyenne(this.etudiants())
  );

  statistiquesFormations = computed(() =>

    this.formations().map(f => {

      const inscrits = this.etudiants().filter(
        e => e.formationId === f.id
      );

      return {
        id: f.id,
        titre: f.titre,
        statut: f.statut,
        inscrits: inscrits.length,
        moyenne: this.calculerMoyenne(inscrits)
      };
    })
  );

  ngOnInit(): void {
    this.chargerDonnees();
  }

  chargerDonnees(): void {

    this.chargement.set(true);
    this.erreur.set('');

    forkJoin({

      formations: this.service.mesFormations(),
      etudiants: this.service.etudiantsInscrits()

    }).subscribe({

      next: (data) => {

        this.formations.set(data.formations);
        this.etudiants.set(data.etudiants);
        this.chargement.set(false);
      },

      error: () => {

        this.erreur.set(
          'Impossible de charger le tableau de bord.'
        );

        this.chargement.set(false);
      }
    });
  }

  private calculerMoyenne(
    etudiants: EtudiantInscrit[]
  ): number | null {

    const moyennes = etudiants
      .map(e => e.moyenne)
      .filter((n): n is number => n !== null);

    if (moyennes.length === 0) {
      return null;
    }

    return moyennes.reduce(
      (total, note) => total + note, 0
    ) / moyennes.length;
  }
}