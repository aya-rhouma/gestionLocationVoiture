import { Component, inject } from '@angular/core';
import { HttpErrorResponse } from '@angular/common/http';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { AbstractControl, FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { switchMap } from 'rxjs';
import { AuthService } from '../core/auth.service';
import { NotificationService } from '../core/notification.service';

@Component({
  selector: 'app-auth-page',
  standalone: true,
  imports: [ReactiveFormsModule, RouterLink],
  template: `
    <main class="auth-layout">
      <section class="auth-story">
        <a class="brand auth-brand" routerLink="/connexion">
          <span class="brand-mark">L</span><span>LOCA<span class="brand-light">TION</span><small>FLOTTE & RÉSERVATIONS</small></span>
        </a>
        <div class="story-copy">
          <div class="eyebrow">MOBILITÉ, SIMPLEMENT</div>
          <h1>La route vous<br>appartient.</h1>
          <p>Choisissez votre véhicule, organisez votre trajet et suivez votre location depuis un seul espace.</p>
        </div>
        <div class="story-footer"><span>01 — 03</span><span>Un service pensé pour vos déplacements.</span></div>
      </section>
      <section class="auth-panel">
        <div class="auth-card">
          <div class="eyebrow">{{ registering ? 'NOUVEAU CLIENT' : 'ESPACE CLIENT' }}</div>
          <h2>{{ registering ? 'Créer mon compte' : 'Ravi de vous revoir' }}</h2>
          <p class="muted">{{ registering ? 'Quelques informations pour préparer vos réservations.' : 'Connectez-vous pour gérer vos locations.' }}</p>

          @if (!registering) {
            <form [formGroup]="loginForm" (ngSubmit)="login()" class="form-stack">
              <label>Adresse e-mail<input type="email" formControlName="email" autocomplete="email" placeholder="nom@exemple.fr"></label>
              @if (loginForm.controls.email.touched && loginForm.controls.email.invalid) {
                <small class="field-error">Saisissez une adresse e-mail valide.</small>
              }
              <label>Mot de passe<input type="password" formControlName="password" autocomplete="current-password" placeholder="Votre mot de passe"></label>
              @if (loginForm.controls.password.touched && loginForm.controls.password.invalid) {
                <small class="field-error">Le mot de passe est requis.</small>
              }
              <button class="button button-primary full-width" type="submit" [disabled]="loading">
                {{ loading ? 'Connexion…' : 'Se connecter' }} <span>→</span>
              </button>
            </form>
            <p class="auth-switch">Pas encore de compte ? <a routerLink="/inscription">Créer un compte</a></p>
          } @else {
            <form [formGroup]="registerForm" (ngSubmit)="register()" class="form-stack register-form">
              <div class="form-row">
                <label>Prénom<input formControlName="prenom" autocomplete="given-name"></label>
                <label>Nom<input formControlName="nom" autocomplete="family-name"></label>
              </div>
              <label>Adresse e-mail<input type="email" formControlName="email" autocomplete="email" placeholder="nom@exemple.fr"></label>
              <label>Type de compte
                <select formControlName="typeCompte">
                  <option value="CLIENT">Client</option>
                  <option value="AGENT">Agent</option>
                  <option value="GESTIONNAIRE_FLOTTE">Gestionnaire de flotte</option>
                </select>
              </label>
              @if (registerForm.controls.typeCompte.value !== 'CLIENT') {
                <small class="muted">Ce type de compte sera activé après validation par un administrateur.</small>
              }
              @if (registerForm.controls.typeCompte.value === 'AGENT') {
                <section class="panel" style="padding:16px;display:grid;gap:12px">
                  <strong>Informations de votre agence</strong>
                  <small class="muted">Ces informations seront proposées à l’administrateur lors de l’examen de votre demande.</small>
                  <label>Nom de l’agence<input formControlName="agenceNom" placeholder="Agence Sfax Centre"></label>
                  <div class="form-row">
                    <label>Ville<input formControlName="agenceVille" placeholder="Sfax"></label>
                    <label>Adresse<input formControlName="agenceAdresse" placeholder="Adresse de l’agence"></label>
                  </div>
                  <div class="form-row">
                    <label>Téléphone de l’agence<input type="tel" formControlName="agenceTelephone"></label>
                    <label>E-mail de l’agence<input type="email" formControlName="agenceEmail" placeholder="agence@exemple.tn"></label>
                  </div>
                </section>
              }
              <label>Téléphone <span class="optional">(facultatif)</span><input type="tel" formControlName="telephone" autocomplete="tel"></label>
              <label>Numéro de permis<input formControlName="numeroPermis" autocomplete="off"></label>
              <label>Mot de passe<input type="password" formControlName="password" autocomplete="new-password" placeholder="8 caractères minimum"></label>
              <div class="form-row">
                <label>Date de naissance<input type="date" formControlName="dateNaissance"></label>
                <label>Permis obtenu le<input type="date" formControlName="dateObtentionPermis"></label>
              </div>
              @if (registerForm.touched && registerForm.invalid) {
                <small class="field-error">Vérifiez les champs. Le permis doit avoir été obtenu après la naissance.</small>
              }
              <button class="button button-primary full-width" type="submit" [disabled]="loading">
                {{ loading ? 'Création…' : 'Créer mon compte' }} <span>→</span>
              </button>
            </form>
            <p class="auth-switch">Déjà inscrit ? <a routerLink="/connexion">Se connecter</a></p>
          }
          <p class="auth-legal">En continuant, vous acceptez les conditions d’utilisation du service.</p>
        </div>
      </section>
    </main>
  `,
})
export class AuthPageComponent {
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);
  private readonly route = inject(ActivatedRoute);
  private readonly notifications = inject(NotificationService);
  readonly registering = this.route.snapshot.data['mode'] === 'register';
  loading = false;

  readonly loginForm = new FormGroup({
    email: new FormControl('', { nonNullable: true, validators: [Validators.required, Validators.email] }),
    password: new FormControl('', { nonNullable: true, validators: [Validators.required] }),
  });

  readonly registerForm = new FormGroup({
    prenom: new FormControl('', { nonNullable: true, validators: [Validators.required] }),
    nom: new FormControl('', { nonNullable: true, validators: [Validators.required] }),
    email: new FormControl('', { nonNullable: true, validators: [Validators.required, Validators.email] }),
    typeCompte: new FormControl('CLIENT', { nonNullable: true, validators: [Validators.required] }),
    telephone: new FormControl('', { nonNullable: true }),
    numeroPermis: new FormControl('', { nonNullable: true, validators: [Validators.required, Validators.maxLength(80)] }),
    password: new FormControl('', {
      nonNullable: true,
      validators: [Validators.required, Validators.minLength(8), Validators.maxLength(72)],
    }),
    dateNaissance: new FormControl('', { nonNullable: true, validators: [Validators.required] }),
    dateObtentionPermis: new FormControl('', { nonNullable: true, validators: [Validators.required] }),
    agenceNom: new FormControl('', { nonNullable: true }),
    agenceVille: new FormControl('', { nonNullable: true }),
    agenceAdresse: new FormControl('', { nonNullable: true }),
    agenceTelephone: new FormControl('', { nonNullable: true, validators: [Validators.maxLength(30)] }),
    agenceEmail: new FormControl('', { nonNullable: true, validators: [Validators.email, Validators.maxLength(180)] }),
  }, { validators: [AuthPageComponent.validPermitDate, AuthPageComponent.validRequestedAgency] });

  static validPermitDate(group: AbstractControl): null | { permitBeforeBirth: true } {
    const birth = group.get('dateNaissance')?.value as string;
    const permit = group.get('dateObtentionPermis')?.value as string;
    return birth && permit && permit < birth ? { permitBeforeBirth: true } : null;
  }

  static validRequestedAgency(group: AbstractControl): null | { agencyRequired: true } {
    const typeCompte = group.get('typeCompte')?.value;
    const agencyName = group.get('agenceNom')?.value as string;
    const agencyCity = group.get('agenceVille')?.value as string;
    const agencyAddress = group.get('agenceAdresse')?.value as string;
    return typeCompte === 'AGENT' && (!agencyName.trim() || !agencyCity.trim() || !agencyAddress.trim())
      ? { agencyRequired: true } : null;
  }

  login(): void {
    if (this.loginForm.invalid) {
      this.loginForm.markAllAsTouched();
      return;
    }
    this.loading = true;
    const { email, password } = this.loginForm.getRawValue();
    this.auth.login(email, password).pipe(
      switchMap(() => this.auth.loadProfile()),
    ).subscribe({
      next: (profile) => {
        this.loading = false;
        const role = profile.roles;
        void this.router.navigateByUrl(role.includes('ADMIN') ? '/statistiques'
          : role.includes('AGENT') ? '/mes-vehicules' : '/vehicules');
      },
      error: (error: unknown) => this.handleError(error, 'Connexion impossible. Vérifiez vos identifiants.'),
    });
  }

  register(): void {
    if (this.registerForm.invalid) {
      this.registerForm.markAllAsTouched();
      return;
    }
    this.loading = true;
    const values = this.registerForm.getRawValue();
    this.auth.register(values.email, values.password, values.typeCompte, {
      nom: values.nom,
      prenom: values.prenom,
      telephone: values.telephone,
      numeroPermis: values.numeroPermis,
      dateNaissance: values.dateNaissance,
      dateObtentionPermis: values.dateObtentionPermis,
      ...(values.typeCompte === 'AGENT' ? {
        agenceNom: values.agenceNom,
        agenceVille: values.agenceVille,
        agenceAdresse: values.agenceAdresse,
        agenceTelephone: values.agenceTelephone,
        agenceEmail: values.agenceEmail,
      } : {}),
    }).pipe(switchMap(() => this.auth.loadProfile())).subscribe({
      next: (profile) => {
        this.loading = false;
        this.notifications.show(
          profile.roleDemande
            ? `Compte créé. Votre demande ${profile.roleDemande.replaceAll('_', ' ')} attend la validation d’un administrateur.`
            : 'Votre compte client est prêt.',
          'success',
        );
        void this.router.navigateByUrl('/vehicules');
      },
      error: (error: unknown) => this.handleError(error, 'La création du compte a échoué.'),
    });
  }

  private handleError(error: unknown, fallback: string): void {
    this.loading = false;
    const message = error instanceof HttpErrorResponse
      ? error.error?.message ?? error.error?.detail ?? (error.status ? `${fallback} (HTTP ${error.status}).` : `${fallback} Vérifiez que le serveur est démarré.`)
      : fallback;
    this.notifications.show(message, 'error');
  }
}
