import { Component, OnInit, inject, input, output, signal } from '@angular/core';
import { NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { CircleAlert, Dices, LoaderCircle, LucideAngularModule } from 'lucide-angular';

import { NIVEAUX, Niveau, StatutProfil } from '../../../core/admin/commun.models';
import { genererMotDePasse } from '../../../core/admin/comptes.service';
import { Etudiant, EtudiantRequete } from '../../../core/admin/etudiants.models';
import { EtudiantsService } from '../../../core/admin/etudiants.service';
import { erreursChamps, messageErreur } from '../../../core/erreurs';

const MOT_DE_PASSE_FORT = /^(?=.*[A-Za-z])(?=.*\d).{8,128}$/;

/** Résultat d'un enregistrement : motDePasse est renseigné seulement à la création. */
export interface EtudiantEnregistre {
  etudiant: Etudiant;
  motDePasse?: string;
}

/** Formulaire d'ajout (BF-11) et de modification (BF-13) d'un étudiant, affiché dans une fenêtre. */
@Component({
  selector: 'app-formulaire-etudiant',
  imports: [ReactiveFormsModule, LucideAngularModule],
  templateUrl: './formulaire-etudiant.html',
})
export class FormulaireEtudiant implements OnInit {
  private readonly api = inject(EtudiantsService);
  private readonly fb = inject(NonNullableFormBuilder);

  /** null : ajout ; sinon : modification de cet étudiant. */
  readonly etudiant = input<Etudiant | null>(null);
  readonly enregistre = output<EtudiantEnregistre>();
  readonly annule = output<void>();

  protected readonly icones = { CircleAlert, Dices, LoaderCircle };
  protected readonly niveaux = NIVEAUX;
  protected readonly envoiEnCours = signal(false);
  protected readonly erreur = signal<string | null>(null);

  protected readonly formulaire = this.fb.group({
    prenom: ['', [Validators.required, Validators.maxLength(80)]],
    nom: ['', [Validators.required, Validators.maxLength(80)]],
    email: ['', [Validators.required, Validators.email, Validators.maxLength(254)]],
    niveau: this.fb.control<Niveau | ''>('', Validators.required),
    statut: this.fb.control<StatutProfil>('ACTIF'),
    motDePasse: ['', [Validators.required, Validators.pattern(MOT_DE_PASSE_FORT)]],
  });

  protected get creation(): boolean {
    return this.etudiant() === null;
  }

  ngOnInit(): void {
    const e = this.etudiant();
    if (e) {
      this.formulaire.reset({ prenom: e.prenom, nom: e.nom, email: e.email, niveau: e.niveau, statut: e.statut, motDePasse: '' });
      this.formulaire.controls.motDePasse.disable(); // le mot de passe se gère depuis la page Comptes
    } else {
      this.formulaire.controls.motDePasse.setValue(genererMotDePasse());
    }
  }

  protected genererMotDePasse(): void {
    this.formulaire.controls.motDePasse.setValue(genererMotDePasse());
  }

  protected envoyer(): void {
    if (this.envoiEnCours()) return;
    if (this.formulaire.invalid) {
      this.formulaire.markAllAsTouched();
      return;
    }
    const v = this.formulaire.getRawValue();
    const requete: EtudiantRequete = {
      prenom: v.prenom.trim(),
      nom: v.nom.trim(),
      email: v.email.trim(),
      niveau: v.niveau as Niveau,
      statut: v.statut,
      ...(this.creation ? { motDePasse: v.motDePasse } : {}),
    };
    const existant = this.etudiant();
    const appel = existant ? this.api.modifier(existant.id, requete) : this.api.creer(requete);

    this.envoiEnCours.set(true);
    this.erreur.set(null);
    appel.subscribe({
      next: (etudiant) => {
        this.envoiEnCours.set(false);
        this.enregistre.emit({ etudiant, motDePasse: this.creation ? v.motDePasse : undefined });
      },
      error: (e) => {
        this.envoiEnCours.set(false);
        this.erreur.set(messageErreur(e));
        // Erreurs de validation du backend affichées sous les bons champs
        for (const [champ, message] of Object.entries(erreursChamps(e))) {
          const controle = this.formulaire.get(champ);
          controle?.setErrors({ serveur: message });
          controle?.markAsTouched();
        }
      },
    });
  }

  /** Message d'erreur d'un champ, ou null s'il est valide (ou pas encore touché). */
  protected erreurDe(champ: keyof typeof this.formulaire.controls): string | null {
    const c = this.formulaire.controls[champ];
    if (!c.touched || c.valid) return null;
    if (c.errors?.['serveur']) return c.errors['serveur'];
    if (c.errors?.['required']) {
      return { prenom: 'Le prénom est obligatoire.', nom: 'Le nom est obligatoire.', email: "L'e-mail est obligatoire.",
               niveau: 'Choisissez un niveau.', motDePasse: 'Le mot de passe est obligatoire.', statut: '' }[champ];
    }
    if (c.errors?.['email']) return "L'e-mail n'est pas valide.";
    if (c.errors?.['maxlength']) return 'Ce champ est trop long.';
    if (c.errors?.['pattern']) return '8 caractères minimum, avec au moins une lettre et un chiffre.';
    return 'Valeur invalide.';
  }
}
