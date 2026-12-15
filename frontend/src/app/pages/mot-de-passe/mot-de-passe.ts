import { Component, inject, signal } from '@angular/core';
import {
  AbstractControl,
  NonNullableFormBuilder,
  ReactiveFormsModule,
  ValidationErrors,
  Validators,
} from '@angular/forms';
import { CircleAlert, Eye, EyeOff, KeyRound, LoaderCircle, LucideAngularModule, ShieldCheck } from 'lucide-angular';

import { AuthService } from '../../core/auth/auth.service';
import { erreursChamps, messageErreur } from '../../core/erreurs';
import { NotificationService } from '../../core/notification/notification.service';

/** Mêmes règles que le backend : 8 caractères minimum, au moins une lettre et un chiffre. */
const MOT_DE_PASSE_FORT = /^(?=.*[A-Za-z])(?=.*\d).{8,128}$/;

function confirmationIdentique(groupe: AbstractControl): ValidationErrors | null {
  const nouveau = groupe.get('nouveauMotDePasse')?.value;
  const confirmation = groupe.get('confirmation')?.value;
  return confirmation && nouveau !== confirmation ? { confirmationDifferente: true } : null;
}

/** BF-08 : modifier son mot de passe. */
@Component({
  selector: 'app-mot-de-passe',
  imports: [ReactiveFormsModule, LucideAngularModule],
  templateUrl: './mot-de-passe.html',
  styleUrl: './mot-de-passe.scss',
})
export class MotDePasse {
  private readonly auth = inject(AuthService);
  private readonly notifications = inject(NotificationService);

  protected readonly icones = { CircleAlert, Eye, EyeOff, KeyRound, LoaderCircle, ShieldCheck };
  protected readonly visible = signal(false);
  protected readonly envoiEnCours = signal(false);
  protected readonly erreur = signal<string | null>(null);

  protected readonly formulaire = inject(NonNullableFormBuilder).group(
    {
      motDePasseActuel: ['', Validators.required],
      nouveauMotDePasse: ['', [Validators.required, Validators.pattern(MOT_DE_PASSE_FORT)]],
      confirmation: ['', Validators.required],
    },
    { validators: confirmationIdentique },
  );

  protected invalide(nom: 'motDePasseActuel' | 'nouveauMotDePasse' | 'confirmation'): boolean {
    const champ = this.formulaire.controls[nom];
    const erreurGroupe = nom === 'confirmation' && this.formulaire.hasError('confirmationDifferente');
    return (champ.invalid || erreurGroupe) && (champ.touched || champ.dirty);
  }

  protected soumettre(): void {
    if (this.formulaire.invalid) {
      this.formulaire.markAllAsTouched();
      return;
    }
    this.envoiEnCours.set(true);
    this.erreur.set(null);
    const { motDePasseActuel, nouveauMotDePasse } = this.formulaire.getRawValue();

    this.auth.changerMotDePasse(motDePasseActuel, nouveauMotDePasse).subscribe({
      next: () => {
        this.envoiEnCours.set(false);
        this.formulaire.reset();
        this.notifications.succes('Votre mot de passe a bien été modifié.');
      },
      error: (e) => {
        this.envoiEnCours.set(false);
        const champs = Object.values(erreursChamps(e));
        this.erreur.set(champs.length ? champs.join(' ') : messageErreur(e));
      },
    });
  }
}
