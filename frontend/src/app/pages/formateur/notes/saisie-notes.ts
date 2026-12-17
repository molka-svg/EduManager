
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
  FormationFormateur,
  NotesEtudiant,
  NoteEtape
} from '../../../core/formateur/espace-formateur.models';

@Component({
  selector: 'app-saisie-notes',
  standalone: true,
  imports: [CommonModule],
  templateUrl: './saisie-notes.html',
  styleUrl: './saisie-notes.scss'
})
export class SaisieNotes implements OnInit {

  private readonly service = inject(EspaceFormateurService);

  formations = signal<FormationFormateur[]>([]);
  etudiants = signal<NotesEtudiant[]>([]);

  formationId = signal('');
  recherche = signal('');

  chargement = signal(true);
  enregistrement = signal(false);

  erreur = signal('');
  succes = signal('');

  edition = signal<{
    etudiant: NotesEtudiant;
    etape: NoteEtape;
  } | null>(null);

  valeur = signal('');

  formationSelectionnee = computed(() =>
    this.formations().find(
      f => f.id === this.formationId()
    )
  );

  etudiantsFiltres = computed(() => {

    const texte = this.recherche().trim().toLowerCase();

    return this.etudiants().filter(e =>
      `${e.prenom} ${e.nom}`
        .toLowerCase()
        .includes(texte)
    );
  });

  moyenneFormation = computed(() => {

    const notes = this.etudiants()
      .map(e => e.moyenne)
      .filter((n): n is number => n !== null);

    if (notes.length === 0) return null;

    return notes.reduce((a, b) => a + b, 0)
      / notes.length;
  });

  ngOnInit(): void {

    this.service.mesFormations().subscribe({

      next: (data) => {

        this.formations.set(data);

        if (data.length > 0) {
          this.formationId.set(data[0].id);
          this.chargerNotes();
        } else {
          this.chargement.set(false);
        }
      },

      error: () => {

        this.erreur.set(
          'Impossible de charger les formations.'
        );

        this.chargement.set(false);
      }
    });
  }

  choisirFormation(id: string): void {

    this.formationId.set(id);
    this.edition.set(null);
    this.succes.set('');
    this.chargerNotes();
  }

  chargerNotes(): void {

    this.chargement.set(true);
    this.erreur.set('');
    this.etudiants.set([]);

    this.service.notesFormation(
      this.formationId()
    ).subscribe({

      next: (data) => {

        this.etudiants.set(data);
        this.chargement.set(false);
      },

      error: () => {

        this.erreur.set(
          'Impossible de charger les notes.'
        );

        this.chargement.set(false);
      }
    });
  }

  modifier(
    etudiant: NotesEtudiant,
    etape: NoteEtape
  ): void {

    this.edition.set({ etudiant, etape });

    this.valeur.set(
      etape.valeur === null
        ? ''
        : String(etape.valeur)
    );

    this.erreur.set('');
    this.succes.set('');
  }

  annuler(): void {

    this.edition.set(null);
    this.valeur.set('');
    this.erreur.set('');
  }

  enregistrer(): void {

    const selection = this.edition();

    if (!selection || this.enregistrement()) {
      return;
    }

    const note = Number(this.valeur());

    if (
      this.valeur().trim() === '' ||
      !Number.isFinite(note) ||
      note < 0 ||
      note > 20
    ) {

      this.erreur.set(
        'La note doit être comprise entre 0 et 20.'
      );

      return;
    }

    this.enregistrement.set(true);
    this.erreur.set('');
    this.succes.set('');

    this.service.enregistrerNote(
      selection.etudiant.inscriptionId,
      {
        etape: selection.etape.code,
        valeur: note
      }
    ).subscribe({

      next: () => {

        this.succes.set(
          'Note enregistrée avec succès.'
        );

        this.edition.set(null);
        this.valeur.set('');
        this.enregistrement.set(false);

        this.chargerNotes();
      },

      error: (err) => {

        this.erreur.set(
          err.status === 409
            ? 'Les données ont changé. Actualisez les notes avant de réessayer.'
            : 'Impossible d’enregistrer la note.'
        );

        this.enregistrement.set(false);
      }
    });
  }
}
