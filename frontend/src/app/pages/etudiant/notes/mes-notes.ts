import { DatePipe, DecimalPipe } from '@angular/common';
import { Component, computed, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { Award, CircleAlert, FileDown, LoaderCircle, LucideAngularModule, RefreshCw } from 'lucide-angular';

import {
  FormationNotee,
  LIBELLE_RESULTAT,
  MesNotes as MesNotesDto,
  Resultat,
} from '../../../core/etudiant/espace-etudiant.models';
import { EspaceEtudiantService } from '../../../core/etudiant/espace-etudiant.service';
import { messageErreur } from '../../../core/erreurs';
import { AuthService } from '../../../core/auth/auth.service';
import { NotificationService } from '../../../core/notification/notification.service';
import { nomReleve } from '../../../core/telechargement.service';

/**
 * Mes notes et ma moyenne (BF-54) : pour chaque formation suivie, la note de chaque étape avec son
 * coefficient, la moyenne et la décision. L'étudiant ne voit que ses propres résultats (RG-06).
 */
@Component({
  selector: 'app-mes-notes',
  imports: [DatePipe, DecimalPipe, RouterLink, LucideAngularModule],
  templateUrl: './mes-notes.html',
  styleUrl: './mes-notes.scss',
})
export class MesNotes {
  private readonly api = inject(EspaceEtudiantService);
  private readonly auth = inject(AuthService);
  private readonly notifications = inject(NotificationService);

  protected readonly icones = { Award, CircleAlert, FileDown, LoaderCircle, RefreshCw };
  protected readonly telechargementEnCours = signal(false);
  protected readonly libelleResultat = LIBELLE_RESULTAT;
  protected readonly notes = signal<MesNotesDto | null>(null);
  protected readonly erreur = signal<string | null>(null);

  /** Formations ayant au moins une note d'abord, celles pas encore notées à la fin (ordre de l'API conservé). */
  protected readonly formations = computed(() => {
    const liste = this.notes()?.formations ?? [];
    return [...liste.filter((f) => f.resultat !== 'SANS_NOTE'), ...liste.filter((f) => f.resultat === 'SANS_NOTE')];
  });

  constructor() {
    this.charger();
  }

  protected charger(): void {
    this.erreur.set(null);
    this.api.mesNotes().subscribe({
      next: (n) => this.notes.set(n),
      error: (e) => this.erreur.set(messageErreur(e)),
    });
  }

  /** BF-71 : télécharge le relevé de notes en PDF (mêmes notes et moyennes que cette page). */
  protected telechargerReleve(): void {
    if (this.telechargementEnCours()) return;
    const moi = this.auth.utilisateur();
    this.telechargementEnCours.set(true);
    this.api.releve(nomReleve(moi?.prenom ?? '', moi?.nom ?? '')).subscribe({
      next: () => this.telechargementEnCours.set(false),
      error: (e) => {
        this.telechargementEnCours.set(false);
        this.notifications.erreur(messageErreur(e));
      },
    });
  }

  /** Où en est la formation aujourd'hui, d'après ses dates. */
  protected periode(f: FormationNotee): 'A_VENIR' | 'EN_COURS' | 'TERMINEE' {
    const maintenant = Date.now();
    if (new Date(f.dateFin).getTime() < maintenant) return 'TERMINEE';
    return new Date(f.dateDebut).getTime() <= maintenant ? 'EN_COURS' : 'A_VENIR';
  }

  protected classeResultat(r: Resultat): string {
    return { VALIDEE: 'validee', NON_VALIDEE: 'non-validee', EN_COURS: 'en-cours', SANS_NOTE: 'sans-note' }[r];
  }

  protected classeMoyenne(m: number | null): string {
    return m === null ? 'sans-note' : m >= 10 ? 'validee' : 'non-validee';
  }

  /** "Moyenne de la formation" si toutes les étapes sont notées, sinon "Moyenne provisoire (2 / 4 étapes)". */
  protected libelleMoyenne(f: FormationNotee): string {
    return f.resultat === 'VALIDEE' || f.resultat === 'NON_VALIDEE'
      ? 'Moyenne de la formation'
      : `Moyenne provisoire (${f.etapesNotees} / ${f.etapes.length} étapes)`;
  }
}
