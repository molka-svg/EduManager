import { DecimalPipe } from '@angular/common';
import { Component, OnInit, computed, inject, input, output, signal } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import {
  AbstractControl,
  FormArray,
  FormGroup,
  NonNullableFormBuilder,
  ReactiveFormsModule,
  ValidationErrors,
  Validators,
} from '@angular/forms';
import { ArrowDown, ArrowUp, CircleAlert, LoaderCircle, LucideAngularModule, Plus, Trash2 } from 'lucide-angular';
import { startWith } from 'rxjs';

import { FicheFormation, FormateurOption, Formation, FormationRequete } from '../../../core/admin/formations.models';
import { FormationsService } from '../../../core/admin/formations.service';
import { erreursChamps, messageErreur } from '../../../core/erreurs';

/** Étapes proposées pour une nouvelle formation (modifiables). */
const ETAPES_PAR_DEFAUT = [
  { libelle: 'Travaux pratiques', coefficient: 1 },
  { libelle: 'Projet', coefficient: 2 },
  { libelle: 'Examen final', coefficient: 2 },
];
const MAX_ETAPES = 10;

/** "2027-03-15T00:00:00Z" -> "2027-03-15" (dates stockées à minuit UTC). */
function versDateSaisie(iso: string | null | undefined): string {
  return iso ? iso.slice(0, 10) : '';
}

/** Aujourd'hui en UTC, au format des champs date. */
function aujourdhui(): string {
  return new Date().toISOString().slice(0, 10);
}

/** La date de fin ne précède pas la date de début. */
function datesCoherentes(groupe: AbstractControl): ValidationErrors | null {
  const debut = groupe.get('dateDebut')?.value;
  const fin = groupe.get('dateFin')?.value;
  return debut && fin && fin < debut ? { datesInversees: true } : null;
}

/**
 * Formulaire de création (BF-31) et de modification (BF-32) d'une formation,
 * avec ses étapes d'évaluation, leur ordre et leur coefficient (BF-55).
 * En modification, la fiche complète (description, étapes) est chargée ici.
 */
@Component({
  selector: 'app-formulaire-formation',
  imports: [DecimalPipe, ReactiveFormsModule, LucideAngularModule],
  templateUrl: './formulaire-formation.html',
  styleUrl: './formulaire-formation.scss',
})
export class FormulaireFormation implements OnInit {
  private readonly api = inject(FormationsService);
  private readonly fb = inject(NonNullableFormBuilder);

  /** null : création ; sinon : identifiant de la formation à modifier. */
  readonly formationId = input<string | null>(null);
  /** Catégories existantes, proposées pendant la saisie. */
  readonly categories = input<string[]>([]);
  readonly enregistre = output<Formation>();
  readonly annule = output<void>();

  protected readonly icones = { ArrowDown, ArrowUp, CircleAlert, LoaderCircle, Plus, Trash2 };
  protected readonly maxEtapes = MAX_ETAPES;
  protected readonly chargement = signal(false);
  protected readonly envoiEnCours = signal(false);
  protected readonly erreur = signal<string | null>(null);
  protected readonly formateurs = signal<FormateurOption[]>([]);
  /** Inscrits actuels : la capacité ne peut pas descendre en dessous. */
  protected readonly inscrits = signal(0);
  protected readonly aujourdhui = aujourdhui();

  protected readonly formulaire = this.fb.group({
    titre: ['', [Validators.required, Validators.maxLength(150)]],
    description: ['', [Validators.required, Validators.maxLength(2000)]],
    categorie: ['', [Validators.required, Validators.maxLength(80)]],
    prix: this.fb.control<number | null>(null, [Validators.required, Validators.min(0), Validators.max(100000)]),
    duree: this.fb.control<number | null>(null, [Validators.required, Validators.min(1), Validators.max(2000)]),
    capaciteMax: this.fb.control<number | null>(20, [Validators.required, Validators.min(1), Validators.max(1000)]),
    formateurId: ['', Validators.required],
    dateDebut: ['', Validators.required],
    dateFin: ['', Validators.required],
    etapes: this.fb.array<FormGroup>([]),
  }, { validators: datesCoherentes });

  /** Valeurs des étapes, pour afficher le poids de chacune dans la moyenne. */
  private readonly valeurEtapes = toSignal(this.etapes.valueChanges.pipe(startWith(this.etapes.value)), {
    initialValue: [] as { coefficient: number | null }[],
  });
  protected readonly totalCoefficients = computed(() =>
    this.valeurEtapes().reduce((t, e) => t + (Number(e.coefficient) > 0 ? Number(e.coefficient) : 0), 0));

  protected get creation(): boolean {
    return this.formationId() === null;
  }

  protected get etapes(): FormArray<FormGroup> {
    return this.formulaire.controls.etapes;
  }

  ngOnInit(): void {
    const id = this.formationId();
    this.api.formateurs().subscribe({
      next: (liste) => this.formateurs.update((actuels) => fusionner(liste, actuels)),
      error: (e) => this.erreur.set(messageErreur(e)),
    });

    if (id === null) {
      ETAPES_PAR_DEFAUT.forEach((e) => this.ajouterEtape(e.libelle, e.coefficient));
      return;
    }

    this.chargement.set(true);
    this.api.fiche(id).subscribe({
      next: (fiche) => {
        this.remplir(fiche);
        this.chargement.set(false);
      },
      error: (e) => {
        this.erreur.set(messageErreur(e));
        this.chargement.set(false);
      },
    });
  }

  private remplir(fiche: FicheFormation): void {
    const f = fiche.formation;
    this.inscrits.set(f.nbInscrits);
    // Le formateur actuel peut être inactif : il reste proposé pour ne pas perdre la valeur
    if (fiche.formateur) {
      const actuel: FormateurOption = {
        id: fiche.formateur.id,
        prenom: fiche.formateur.prenom,
        nom: fiche.formateur.nom + (fiche.formateur.statut === 'INACTIF' ? ' (inactif)' : ''),
        specialite: fiche.formateur.specialite,
      };
      this.formateurs.update((liste) => fusionner(liste, [actuel]));
    }
    this.formulaire.patchValue({
      titre: f.titre,
      description: fiche.description,
      categorie: f.categorie,
      prix: f.prix,
      duree: f.duree,
      capaciteMax: f.capaciteMax,
      formateurId: f.formateurId ?? '',
      dateDebut: versDateSaisie(f.dateDebut),
      dateFin: versDateSaisie(f.dateFin),
    });
    this.etapes.clear();
    fiche.etapes.forEach((e) => this.ajouterEtape(e.libelle, e.coefficient, e.code));
    this.formulaire.controls.capaciteMax.addValidators(Validators.min(Math.max(1, f.nbInscrits)));
    this.formulaire.controls.capaciteMax.updateValueAndValidity();
  }

  // ---------------- Étapes ----------------

  protected ajouterEtape(libelle = '', coefficient = 1, code: string | null = null): void {
    if (this.etapes.length >= MAX_ETAPES) return;
    this.etapes.push(this.fb.group({
      code: this.fb.control<string | null>(code),
      libelle: [libelle, [Validators.required, Validators.maxLength(60)]],
      coefficient: this.fb.control<number | null>(coefficient, [Validators.required, Validators.min(1), Validators.max(10)]),
    }));
  }

  protected retirerEtape(index: number): void {
    if (this.etapes.length > 1) this.etapes.removeAt(index);
  }

  protected deplacerEtape(index: number, sens: -1 | 1): void {
    const cible = index + sens;
    if (cible < 0 || cible >= this.etapes.length) return;
    const etape = this.etapes.at(index);
    this.etapes.removeAt(index);
    this.etapes.insert(cible, etape);
  }

  protected poids(index: number): number {
    const total = this.totalCoefficients();
    const c = Number(this.valeurEtapes()[index]?.coefficient);
    return total && c > 0 ? Math.round((100 * c) / total) : 0;
  }

  protected erreurEtape(index: number, champ: 'libelle' | 'coefficient'): string | null {
    const c = this.etapes.at(index).get(champ)!;
    if (!c.touched || c.valid) return null;
    if (c.errors?.['required']) return champ === 'libelle' ? 'Libellé obligatoire.' : 'Coefficient obligatoire.';
    if (c.errors?.['maxlength']) return 'Libellé trop long.';
    return 'Entre 1 et 10.';
  }

  // ---------------- Envoi ----------------

  protected envoyer(): void {
    if (this.envoiEnCours() || this.chargement()) return;
    this.verifierDateDebut();
    if (this.formulaire.invalid) {
      this.formulaire.markAllAsTouched();
      return;
    }
    const v = this.formulaire.getRawValue();
    const requete: FormationRequete = {
      titre: v.titre.trim(),
      description: v.description.trim(),
      categorie: v.categorie.trim(),
      prix: Number(v.prix),
      duree: Number(v.duree),
      capaciteMax: Number(v.capaciteMax),
      formateurId: v.formateurId,
      dateDebut: v.dateDebut,
      dateFin: v.dateFin,
      etapes: v.etapes.map((e) => ({ code: e['code'] || null, libelle: String(e['libelle']).trim(), coefficient: Number(e['coefficient']) })),
    };
    const id = this.formationId();
    const appel = id ? this.api.modifier(id, requete) : this.api.creer(requete);

    this.envoiEnCours.set(true);
    this.erreur.set(null);
    appel.subscribe({
      next: (formation) => {
        this.envoiEnCours.set(false);
        this.enregistre.emit(formation);
      },
      error: (e) => {
        this.envoiEnCours.set(false);
        this.erreur.set(messageErreur(e));
        for (const [champ, message] of Object.entries(erreursChamps(e))) {
          const controle = this.formulaire.get(champ.replace(/\[(\d+)\]/g, '.$1'));
          controle?.setErrors({ serveur: message });
          controle?.markAsTouched();
        }
      },
    });
  }

  /** À la création, la formation doit commencer dans le futur (les inscriptions se font avant le début). */
  private verifierDateDebut(): void {
    const c = this.formulaire.controls.dateDebut;
    if (this.creation && c.value && c.value <= this.aujourdhui) {
      c.setErrors({ ...(c.errors ?? {}), passee: true });
    }
  }

  protected erreurDe(champ: Exclude<keyof typeof this.formulaire.controls, 'etapes'>): string | null {
    const c = this.formulaire.controls[champ];
    if (champ === 'dateFin' && c.touched && this.formulaire.errors?.['datesInversees']) {
      return 'La date de fin ne peut pas précéder la date de début.';
    }
    if (!c.touched || c.valid) return null;
    if (c.errors?.['serveur']) return c.errors['serveur'];
    if (c.errors?.['required']) {
      return {
        titre: 'Le titre est obligatoire.', description: 'La description est obligatoire.',
        categorie: 'La catégorie est obligatoire.', prix: 'Le prix est obligatoire.', duree: 'La durée est obligatoire.',
        capaciteMax: 'La capacité est obligatoire.', formateurId: 'Choisissez le formateur responsable.',
        dateDebut: 'La date de début est obligatoire.', dateFin: 'La date de fin est obligatoire.',
      }[champ];
    }
    if (c.errors?.['passee']) return 'La date de début doit être dans le futur.';
    if (c.errors?.['maxlength']) return 'Ce champ est trop long.';
    if (champ === 'capaciteMax' && c.errors?.['min'] && this.inscrits() > 0) {
      return `Au moins ${this.inscrits()} places : c'est le nombre d'inscrits actuel.`;
    }
    if (c.errors?.['min']) return { prix: 'Le prix ne peut pas être négatif.', duree: 'Au moins 1 heure.', capaciteMax: 'Au moins 1 place.' }[champ as 'prix'] ?? 'Valeur trop petite.';
    if (c.errors?.['max']) return 'Valeur trop grande.';
    return 'Valeur invalide.';
  }
}

/** Ajoute les formateurs manquants, triés par nom. */
function fusionner(a: FormateurOption[], b: FormateurOption[]): FormateurOption[] {
  const tous = new Map<string, FormateurOption>();
  [...a, ...b].forEach((f) => { if (!tous.has(f.id)) tous.set(f.id, f); });
  return [...tous.values()].sort((x, y) => x.nom.localeCompare(y.nom) || x.prenom.localeCompare(y.prenom));
}
