import { DatePipe } from '@angular/common';
import { Component, OnDestroy, OnInit, computed, inject, input, output, signal } from '@angular/core';
import { CircleAlert, LoaderCircle, LucideAngularModule, Search } from 'lucide-angular';

import { Etudiant } from '../../../core/admin/etudiants.models';
import { EtudiantsService } from '../../../core/admin/etudiants.service';
import { FormationOption, Inscription } from '../../../core/admin/inscriptions.models';
import { InscriptionsService } from '../../../core/admin/inscriptions.service';
import { messageErreur } from '../../../core/erreurs';

/**
 * BF-40 : inscrire un étudiant à une formation.
 * L'étudiant se cherche par nom ; seules les formations qui acceptent des inscriptions
 * (non archivées, pas commencées, places restantes) peuvent être choisies.
 * Le serveur refait tous les contrôles (doublon BF-41, capacité BF-42).
 */
@Component({
  selector: 'app-formulaire-inscription',
  imports: [DatePipe, LucideAngularModule],
  templateUrl: './formulaire-inscription.html',
  styleUrl: './formulaire-inscription.scss',
})
export class FormulaireInscription implements OnInit, OnDestroy {
  private readonly api = inject(InscriptionsService);
  private readonly etudiantsApi = inject(EtudiantsService);

  readonly formations = input.required<FormationOption[]>();
  readonly inscrit = output<Inscription>();
  readonly annule = output<void>();

  protected readonly icones = { CircleAlert, LoaderCircle, Search };

  protected readonly recherche = signal('');
  protected readonly resultats = signal<Etudiant[]>([]);
  protected readonly rechercheEnCours = signal(false);
  protected readonly etudiant = signal<Etudiant | null>(null);
  protected readonly formationId = signal('');
  protected readonly envoiEnCours = signal(false);
  protected readonly erreur = signal<string | null>(null);
  protected readonly tentative = signal(false);

  /** Formations ouvertes d'abord (triées par date de début), puis les autres, grisées. */
  protected readonly ouvertes = computed(() =>
    this.formations().filter((f) => f.ouverteAuxInscriptions)
      .sort((a, b) => a.dateDebut.localeCompare(b.dateDebut)));
  protected readonly fermees = computed(() => this.formations().filter((f) => !f.ouverteAuxInscriptions));
  protected readonly formation = computed(() => this.formations().find((f) => f.id === this.formationId()) ?? null);

  private minuteur?: ReturnType<typeof setTimeout>;
  private numero = 0;

  ngOnInit(): void {
    this.chercher('');
  }

  ngOnDestroy(): void {
    clearTimeout(this.minuteur);
  }

  protected saisir(texte: string): void {
    this.recherche.set(texte);
    clearTimeout(this.minuteur);
    this.minuteur = setTimeout(() => this.chercher(texte), 250);
  }

  /** Seuls les étudiants actifs peuvent être inscrits. */
  private chercher(texte: string): void {
    const numero = ++this.numero;
    this.rechercheEnCours.set(true);
    this.etudiantsApi.lister({ recherche: texte, niveau: '', statut: 'ACTIF', tri: 'nom', page: 0, taille: 6 }).subscribe({
      next: (p) => {
        if (numero !== this.numero) return;
        this.resultats.set(p.contenu);
        this.rechercheEnCours.set(false);
      },
      error: () => {
        if (numero !== this.numero) return;
        this.resultats.set([]);
        this.rechercheEnCours.set(false);
      },
    });
  }

  protected choisir(e: Etudiant): void {
    this.etudiant.set(e);
    this.erreur.set(null);
  }

  protected changerEtudiant(): void {
    this.etudiant.set(null);
    this.chercher(this.recherche());
  }

  protected choisirFormation(id: string): void {
    this.formationId.set(id);
    this.erreur.set(null);
  }

  protected envoyer(): void {
    this.tentative.set(true);
    const e = this.etudiant();
    const f = this.formationId();
    if (!e || !f || this.envoiEnCours()) return;
    this.envoiEnCours.set(true);
    this.erreur.set(null);
    this.api.inscrire(e.id, f).subscribe({
      next: (inscription) => {
        this.envoiEnCours.set(false);
        this.inscrit.emit(inscription);
      },
      error: (err) => {
        this.envoiEnCours.set(false);
        this.erreur.set(messageErreur(err));
      },
    });
  }

  protected initiales(e: Etudiant): string {
    return `${e.prenom[0] ?? ''}${e.nom[0] ?? ''}`.toUpperCase();
  }
}
