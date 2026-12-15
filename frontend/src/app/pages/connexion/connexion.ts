import { Component, inject, isDevMode, signal } from '@angular/core';
import { NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute, Router } from '@angular/router';
import {
  BookOpen,
  CircleAlert,
  Eye,
  EyeOff,
  Heart,
  Info,
  LoaderCircle,
  LockKeyhole,
  LucideAngularModule,
  Mail,
  Sparkles,
} from 'lucide-angular';

import { AuthService } from '../../core/auth/auth.service';
import { messageErreur } from '../../core/erreurs';
import { Logo } from '../../shared/logo/logo';

@Component({
  selector: 'app-connexion',
  imports: [ReactiveFormsModule, LucideAngularModule, Logo],
  templateUrl: './connexion.html',
  styleUrl: './connexion.scss',
})
export class Connexion {
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);
  private readonly route = inject(ActivatedRoute);

  protected readonly icones = { BookOpen, CircleAlert, Eye, EyeOff, Heart, Info, LoaderCircle, LockKeyhole, Mail, Sparkles };

  protected readonly formulaire = inject(NonNullableFormBuilder).group({
    email: ['', [Validators.required, Validators.email]],
    motDePasse: ['', Validators.required],
  });

  protected readonly envoiEnCours = signal(false);
  protected readonly erreur = signal<string | null>(null);
  protected readonly motDePasseVisible = signal(false);
  protected readonly sessionExpiree = this.route.snapshot.queryParamMap.get('session') === 'expiree';

  /** Comptes de démonstration, affichés uniquement en développement. */
  protected readonly modeDev = isDevMode();
  protected readonly comptesDemo = [
    { libelle: 'Administration', email: 'admin@edumanager.fr' },
    { libelle: 'Formateur', email: 'formateur@edumanager.fr' },
    { libelle: 'Étudiant', email: 'etudiant@edumanager.fr' },
  ];

  protected champInvalide(nom: 'email' | 'motDePasse'): boolean {
    const champ = this.formulaire.controls[nom];
    return champ.invalid && (champ.touched || champ.dirty);
  }

  protected remplirDemo(email: string): void {
    this.formulaire.setValue({ email, motDePasse: 'Demo1234!' });
    this.erreur.set(null);
  }

  protected soumettre(): void {
    if (this.formulaire.invalid) {
      this.formulaire.markAllAsTouched();
      return;
    }
    this.envoiEnCours.set(true);
    this.erreur.set(null);

    const { email, motDePasse } = this.formulaire.getRawValue();
    this.auth.connecter(email, motDePasse).subscribe({
      next: () => {
        const retour = this.route.snapshot.queryParamMap.get('retour');
        // On n'accepte qu'une adresse interne, pour éviter toute redirection vers un autre site
        const destination = retour && retour.startsWith('/') && !retour.startsWith('//') ? retour : this.auth.accueil();
        this.router.navigateByUrl(destination);
      },
      error: (e) => {
        this.erreur.set(messageErreur(e));
        this.envoiEnCours.set(false);
        this.formulaire.controls.motDePasse.reset();
      },
    });
  }
}
