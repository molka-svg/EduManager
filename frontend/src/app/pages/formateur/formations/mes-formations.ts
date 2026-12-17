
import { CommonModule } from '@angular/common';
import {
  Component,
  OnInit,
  inject,
  signal,
  computed
} from '@angular/core';

import { EspaceFormateurService } from '../../../core/formateur/espace-formateur.service';
import { FormationFormateur } from '../../../core/formateur/espace-formateur.models';

@Component({
  selector: 'app-mes-formations',
  standalone: true,
  imports: [CommonModule],
  templateUrl: './mes-formations.html',
  styleUrl: './mes-formations.scss'
})
export class MesFormations implements OnInit {

  private readonly service = inject(EspaceFormateurService);

  formations = signal<FormationFormateur[]>([]);
  chargement = signal(true);
  erreur = signal('');
  recherche = signal('');

  totalInscrits = computed(() =>
    this.formations().reduce(
      (total, f) => total + (f.nbInscrits ?? 0), 0
    )
  );

  formationsFiltrees = computed(() => {
    const texte = this.recherche().trim().toLowerCase();

    return this.formations().filter(f =>
      f.titre.toLowerCase().includes(texte) ||
      f.categorie.toLowerCase().includes(texte)
    );
  });

  ngOnInit(): void {
    this.charger();
  }

  charger(): void {
    this.chargement.set(true);
    this.erreur.set('');

    this.service.mesFormations().subscribe({
      next: (data) => {
        this.formations.set(data);
        this.chargement.set(false);
      },
      error: () => {
        this.erreur.set(
          'Impossible de charger vos formations.'
        );
        this.chargement.set(false);
      }
    });
  }

  taux(f: FormationFormateur): number {
    return f.capaciteMax > 0
      ? Math.min(100, Math.round(
          f.nbInscrits / f.capaciteMax * 100
        ))
      : 0;
  }
}
