import { DatePipe } from '@angular/common';
import { Component, OnDestroy, computed, inject, signal } from '@angular/core';
import { NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import {
  BadgeCheck,
  ChevronLeft,
  ChevronRight,
  CircleAlert,
  Copy,
  Dices,
  KeyRound,
  LoaderCircle,
  LucideAngularModule,
  Pencil,
  Plus,
  Power,
  RefreshCw,
  Search,
  ShieldCheck,
  UserRoundPlus,
  UserRoundX,
  Users,
} from 'lucide-angular';

import { Compte, FiltresComptes, NIVEAUX, PageReponse, ResumeComptes } from '../../../core/admin/comptes.models';
import { ComptesService, genererMotDePasse } from '../../../core/admin/comptes.service';
import { LIBELLE_ROLE, Role } from '../../../core/auth/auth.models';
import { AuthService } from '../../../core/auth/auth.service';
import { erreursChamps, messageErreur } from '../../../core/erreurs';
import { NotificationService } from '../../../core/notification/notification.service';
import { Modale } from '../../../shared/modale/modale';

/** Mêmes règles que le backend : 8 caractères minimum, au moins une lettre et un chiffre. */
const MOT_DE_PASSE_FORT = /^(?=.*[A-Za-z])(?=.*\d).{8,128}$/;

type Fenetre =
  | { type: 'formulaire'; compte: Compte | null }               // null = création
  | { type: 'mot-de-passe'; compte: Compte }
  | { type: 'statut'; compte: Compte }
  | { type: 'identifiants'; email: string; motDePasse: string; titre: string };

/** BF-07 : gestion des comptes utilisateurs par l'administrateur. */
@Component({
  selector: 'app-comptes',
  imports: [ReactiveFormsModule, LucideAngularModule, DatePipe, Modale],
  templateUrl: './comptes.html',
  styleUrl: './comptes.scss',
})
export class Comptes implements OnDestroy {
  private readonly api = inject(ComptesService);
  private readonly notifications = inject(NotificationService);
  private readonly fb = inject(NonNullableFormBuilder);
  private readonly moi = inject(AuthService).utilisateur;

  protected readonly icones = {
    BadgeCheck, ChevronLeft, ChevronRight, CircleAlert, Copy, Dices, KeyRound, LoaderCircle, Pencil,
    Plus, Power, RefreshCw, Search, ShieldCheck, UserRoundPlus, UserRoundX, Users,
  };
  protected readonly libelleRole = LIBELLE_ROLE;
  protected readonly roles: Role[] = ['ETUDIANT', 'FORMATEUR', 'ADMIN'];
  protected readonly niveaux = NIVEAUX;

  // ---- Liste --------------------------------------------------------
  protected readonly filtres = signal<FiltresComptes>({ recherche: '', role: '', actif: '', page: 0, taille: 10 });
  protected readonly page = signal<PageReponse<Compte> | null>(null);
  protected readonly resume = signal<ResumeComptes | null>(null);
  protected readonly chargement = signal(true);
  protected readonly erreurChargement = signal<string | null>(null);
  protected readonly filtresActifs = computed(() => {
    const f = this.filtres();
    return !!(f.recherche.trim() || f.role || f.actif);
  });
  /** "11 – 20 sur 34" */
  protected readonly plage = computed(() => {
    const p = this.page();
    if (!p || p.total === 0) return '';
    const debut = p.page * p.taille + 1;
    return `${debut} – ${Math.min(debut + p.contenu.length - 1, p.total)} sur ${p.total}`;
  });

  private minuteurRecherche?: ReturnType<typeof setTimeout>;
  private numeroRequete = 0;

  // ---- Fenêtres -----------------------------------------------------
  protected readonly fenetre = signal<Fenetre | null>(null);
  // Une vue typée par fenêtre (null quand une autre est ouverte)
  protected readonly fenFormulaire = computed(() => this.fenetreDeType('formulaire'));
  protected readonly fenMotDePasse = computed(() => this.fenetreDeType('mot-de-passe'));
  protected readonly fenStatut = computed(() => this.fenetreDeType('statut'));
  protected readonly fenIdentifiants = computed(() => this.fenetreDeType('identifiants'));
  protected readonly envoiEnCours = signal(false);
  protected readonly erreurFenetre = signal<string | null>(null);

  protected readonly formulaire = this.fb.group({
    role: this.fb.control<Role>('ETUDIANT'),
    email: ['', [Validators.required, Validators.email, Validators.maxLength(254)]],
    prenom: ['', Validators.maxLength(80)],
    nom: ['', Validators.maxLength(80)],
    niveau: this.fb.control<string>(''),
    specialite: ['', Validators.maxLength(100)],
    motDePasse: ['', [Validators.required, Validators.pattern(MOT_DE_PASSE_FORT)]],
  });
  protected readonly roleChoisi = signal<Role>('ETUDIANT');

  protected readonly formulaireMotDePasse = this.fb.group({
    motDePasse: ['', [Validators.required, Validators.pattern(MOT_DE_PASSE_FORT)]],
  });

  constructor() {
    this.charger();
    this.formulaire.controls.role.valueChanges.subscribe((role) => this.adapterAuRole(role));
  }

  ngOnDestroy(): void {
    clearTimeout(this.minuteurRecherche);
  }

  // =================================================================
  // Liste, filtres, pagination
  // =================================================================

  protected charger(): void {
    const numero = ++this.numeroRequete;
    this.chargement.set(true);
    this.erreurChargement.set(null);

    this.api.lister(this.filtres()).subscribe({
      next: (page) => {
        if (numero !== this.numeroRequete) return; // une requête plus récente est partie entre-temps
        // Page devenue vide (dernier compte d'une page filtré) : on recule d'une page
        if (page.contenu.length === 0 && page.page > 0) {
          this.filtres.update((f) => ({ ...f, page: Math.max(page.totalPages - 1, 0) }));
          this.charger();
          return;
        }
        this.page.set(page);
        this.chargement.set(false);
      },
      error: (e) => {
        if (numero !== this.numeroRequete) return;
        this.erreurChargement.set(messageErreur(e));
        this.chargement.set(false);
      },
    });
    this.api.resume().subscribe({ next: (r) => this.resume.set(r), error: () => {} });
  }

  protected rechercher(texte: string): void {
    this.filtres.update((f) => ({ ...f, recherche: texte, page: 0 }));
    clearTimeout(this.minuteurRecherche);
    // On attend que l'utilisateur ait fini de taper (300 ms) avant d'interroger le serveur
    this.minuteurRecherche = setTimeout(() => this.charger(), 300);
  }

  protected filtrerRole(role: string): void {
    this.filtres.update((f) => ({ ...f, role: role as Role | '', page: 0 }));
    this.charger();
  }

  protected filtrerStatut(actif: string): void {
    this.filtres.update((f) => ({ ...f, actif: actif as FiltresComptes['actif'], page: 0 }));
    this.charger();
  }

  /** Clic sur une pastille de résumé : filtre rapide. */
  protected filtreRapide(role: Role | '', actif: FiltresComptes['actif']): void {
    this.filtres.update((f) => ({ ...f, role, actif, page: 0 }));
    this.charger();
  }

  protected reinitialiserFiltres(): void {
    clearTimeout(this.minuteurRecherche);
    this.filtres.set({ recherche: '', role: '', actif: '', page: 0, taille: this.filtres().taille });
    this.charger();
  }

  protected allerPage(page: number): void {
    this.filtres.update((f) => ({ ...f, page }));
    this.charger();
  }

  protected changerTaille(taille: string): void {
    this.filtres.update((f) => ({ ...f, taille: Number(taille), page: 0 }));
    this.charger();
  }

  // =================================================================
  // Affichage
  // =================================================================

  protected estMoi(compte: Compte): boolean {
    return compte.id === this.moi()?.id;
  }

  protected nomComplet(compte: Compte): string {
    return compte.role === 'ADMIN' ? 'Administrateur' : `${compte.prenom} ${compte.nom}`.trim();
  }

  protected initiales(compte: Compte): string {
    if (compte.role === 'ADMIN') return compte.email.slice(0, 2).toUpperCase();
    return `${compte.prenom?.[0] ?? ''}${compte.nom?.[0] ?? ''}`.toUpperCase();
  }

  protected detail(compte: Compte): string {
    if (compte.role === 'ETUDIANT') return compte.niveau ? `Niveau ${compte.niveau}` : '';
    if (compte.role === 'FORMATEUR') return compte.specialite ?? '';
    return 'Accès complet';
  }

  // =================================================================
  // Création et modification
  // =================================================================

  protected ouvrirCreation(): void {
    this.formulaire.reset({ role: 'ETUDIANT', email: '', prenom: '', nom: '', niveau: '', specialite: '', motDePasse: genererMotDePasse() });
    this.formulaire.controls.role.enable();
    this.formulaire.controls.motDePasse.enable();
    this.adapterAuRole('ETUDIANT');
    this.ouvrir({ type: 'formulaire', compte: null });
  }

  protected ouvrirModification(compte: Compte): void {
    this.formulaire.reset({
      role: compte.role,
      email: compte.email,
      prenom: compte.role === 'ADMIN' ? '' : compte.prenom,
      nom: compte.nom,
      niveau: compte.niveau ?? '',
      specialite: compte.specialite ?? '',
      motDePasse: '',
    });
    // Le rôle ne se modifie pas, et le mot de passe a sa propre action
    this.formulaire.controls.role.disable({ emitEvent: false });
    this.formulaire.controls.motDePasse.disable();
    this.adapterAuRole(compte.role);
    this.ouvrir({ type: 'formulaire', compte });
  }

  /** Les champs obligatoires dépendent du rôle : niveau pour un étudiant, spécialité pour un formateur. */
  private adapterAuRole(role: Role): void {
    this.roleChoisi.set(role);
    const c = this.formulaire.controls;
    const exiger = (controle: typeof c.prenom, requis: boolean, max: number) => {
      controle.setValidators(requis ? [Validators.required, Validators.maxLength(max)] : [Validators.maxLength(max)]);
      controle.updateValueAndValidity({ emitEvent: false });
    };
    exiger(c.prenom, role !== 'ADMIN', 80);
    exiger(c.nom, role !== 'ADMIN', 80);
    exiger(c.specialite, role === 'FORMATEUR', 100);
    c.niveau.setValidators(role === 'ETUDIANT' ? Validators.required : null);
    c.niveau.updateValueAndValidity({ emitEvent: false });
  }

  protected genererDansFormulaire(): void {
    this.formulaire.controls.motDePasse.setValue(genererMotDePasse());
    this.formulaire.controls.motDePasse.markAsTouched();
  }

  protected enregistrer(): void {
    const fenetre = this.fenetre();
    if (fenetre?.type !== 'formulaire' || this.envoiEnCours()) return;
    if (this.formulaire.invalid) {
      this.formulaire.markAllAsTouched();
      return;
    }
    const v = this.formulaire.getRawValue();
    const role = v.role;
    const profil = {
      email: v.email.trim(),
      prenom: role === 'ADMIN' ? undefined : v.prenom.trim(),
      nom: role === 'ADMIN' ? undefined : v.nom.trim(),
      niveau: role === 'ETUDIANT' ? (v.niveau as Compte['niveau']) : undefined,
      specialite: role === 'FORMATEUR' ? v.specialite.trim() : undefined,
    };

    const requete = fenetre.compte
      ? this.api.modifier(fenetre.compte.id, profil)
      : this.api.creer({ ...profil, role, motDePasse: v.motDePasse });

    this.envoiEnCours.set(true);
    this.erreurFenetre.set(null);
    requete.subscribe({
      next: (compte) => {
        this.envoiEnCours.set(false);
        this.charger();
        if (fenetre.compte) {
          this.fermer();
          this.notifications.succes(`Le compte de ${this.nomComplet(compte)} a été modifié.`);
        } else {
          // On montre les identifiants une dernière fois pour que l'admin les transmette
          this.fenetre.set({ type: 'identifiants', email: compte.email, motDePasse: v.motDePasse, titre: 'Compte créé' });
        }
      },
      error: (e) => this.afficherErreur(e, this.formulaire),
    });
  }

  // =================================================================
  // Mot de passe provisoire
  // =================================================================

  protected ouvrirMotDePasse(compte: Compte): void {
    this.formulaireMotDePasse.reset({ motDePasse: genererMotDePasse() });
    this.ouvrir({ type: 'mot-de-passe', compte });
  }

  protected genererProvisoire(): void {
    this.formulaireMotDePasse.controls.motDePasse.setValue(genererMotDePasse());
  }

  protected reinitialiserMotDePasse(): void {
    const fenetre = this.fenetre();
    if (fenetre?.type !== 'mot-de-passe' || this.envoiEnCours()) return;
    if (this.formulaireMotDePasse.invalid) {
      this.formulaireMotDePasse.markAllAsTouched();
      return;
    }
    const motDePasse = this.formulaireMotDePasse.getRawValue().motDePasse;
    this.envoiEnCours.set(true);
    this.erreurFenetre.set(null);
    this.api.reinitialiserMotDePasse(fenetre.compte.id, motDePasse).subscribe({
      next: () => {
        this.envoiEnCours.set(false);
        this.fenetre.set({ type: 'identifiants', email: fenetre.compte.email, motDePasse, titre: 'Mot de passe réinitialisé' });
      },
      error: (e) => this.afficherErreur(e, this.formulaireMotDePasse),
    });
  }

  // =================================================================
  // Activation / désactivation
  // =================================================================

  protected demanderStatut(compte: Compte): void {
    if (compte.actif) {
      this.ouvrir({ type: 'statut', compte }); // désactiver : on demande confirmation
    } else {
      this.changerStatut(compte, true);       // réactiver : action sans risque, immédiate
    }
  }

  protected confirmerStatut(): void {
    const fenetre = this.fenetre();
    if (fenetre?.type === 'statut') this.changerStatut(fenetre.compte, false);
  }

  private changerStatut(compte: Compte, actif: boolean): void {
    if (this.envoiEnCours()) return;
    this.envoiEnCours.set(true);
    this.erreurFenetre.set(null);
    this.api.changerStatut(compte.id, actif).subscribe({
      next: (c) => {
        this.envoiEnCours.set(false);
        this.fermer();
        this.charger();
        this.notifications.succes(`Le compte de ${this.nomComplet(c)} a été ${actif ? 'réactivé' : 'désactivé'}.`);
      },
      error: (e) => {
        this.envoiEnCours.set(false);
        if (this.fenetre()) this.erreurFenetre.set(messageErreur(e));
        else this.notifications.erreur(messageErreur(e));
      },
    });
  }

  // =================================================================
  // Outils
  // =================================================================

  protected async copier(texte: string): Promise<void> {
    try {
      await navigator.clipboard.writeText(texte);
      this.notifications.info('Copié dans le presse-papiers.');
    } catch {
      this.notifications.erreur('Copie impossible : sélectionnez le texte et copiez-le manuellement.');
    }
  }

  private fenetreDeType<T extends Fenetre['type']>(type: T): Extract<Fenetre, { type: T }> | null {
    const f = this.fenetre();
    return f?.type === type ? (f as Extract<Fenetre, { type: T }>) : null;
  }

  private ouvrir(fenetre: Fenetre): void {
    this.erreurFenetre.set(null);
    this.envoiEnCours.set(false);
    this.fenetre.set(fenetre);
  }

  protected fermer(): void {
    if (this.envoiEnCours()) return;
    this.fenetre.set(null);
  }

  /** Message général + erreurs de champ renvoyées par l'API, affichées sous les bons champs. */
  private afficherErreur(e: unknown, formulaire: { get(nom: string): { setErrors(err: object): void; markAsTouched(): void } | null }): void {
    this.envoiEnCours.set(false);
    this.erreurFenetre.set(messageErreur(e));
    for (const [champ, message] of Object.entries(erreursChamps(e))) {
      const controle = formulaire.get(champ);
      controle?.setErrors({ serveur: message });
      controle?.markAsTouched();
    }
  }
}
