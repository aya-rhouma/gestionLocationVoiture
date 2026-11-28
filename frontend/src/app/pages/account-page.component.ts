import { ChangeDetectorRef, Component, OnInit, inject } from '@angular/core';
import { HttpErrorResponse } from '@angular/common/http';
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { switchMap } from 'rxjs';
import { AuthService } from '../core/auth.service';
import { AuthSessionService } from '../core/auth-session.service';
import { NotificationService } from '../core/notification.service';
import { AuthProfile } from '../core/models';

@Component({
  selector: 'app-account-page',
  standalone: true,
  imports: [ReactiveFormsModule],
  template: `
    <div class="page-heading"><div><div class="eyebrow">VOTRE ESPACE</div><h1>Mon compte</h1><p class="muted">Modifiez vos coordonnées et votre mot de passe.</p></div></div>
    <section class="panel" style="max-width:820px;padding:24px">
      <form [formGroup]="form" (ngSubmit)="save()" class="form-stack">
        <div class="form-grid">
          <label>Prénom<input formControlName="prenom" autocomplete="given-name"></label>
          <label>Nom<input formControlName="nom" autocomplete="family-name"></label>
          <label>E-mail<input type="email" formControlName="email" autocomplete="email"></label>
          <label>Téléphone<input type="tel" formControlName="telephone" autocomplete="tel"></label>
        </div>
        <hr>
        <p class="muted">Laissez les champs de mot de passe vides pour le conserver.</p>
        <div class="form-grid">
          <label>Mot de passe actuel<input type="password" formControlName="motDePasseActuel" autocomplete="current-password"></label>
          <label>Nouveau mot de passe<input type="password" formControlName="nouveauMotDePasse" autocomplete="new-password" placeholder="8 caractères minimum"></label>
        </div>
        @if (errorMessage) { <p class="field-error">{{ errorMessage }}</p> }
        <button class="button button-primary" type="submit" [disabled]="saving || loading || form.invalid">{{ saving ? 'Enregistrement…' : loading ? 'Chargement…' : 'Enregistrer mes informations' }}</button>
      </form>
    </section>
  `,
})
export class AccountPageComponent implements OnInit {
  private readonly auth = inject(AuthService);
  private readonly session = inject(AuthSessionService);
  private readonly notifications = inject(NotificationService);
  private readonly cdr = inject(ChangeDetectorRef);
  saving = false;
  loading = true;
  errorMessage = '';
  readonly form = new FormGroup({
    email: new FormControl('', { nonNullable: true, validators: [Validators.required, Validators.email] }),
    nom: new FormControl('', { nonNullable: true, validators: [Validators.required, Validators.maxLength(100)] }),
    prenom: new FormControl('', { nonNullable: true, validators: [Validators.required, Validators.maxLength(100)] }),
    telephone: new FormControl('', { nonNullable: true, validators: [Validators.maxLength(30)] }),
    motDePasseActuel: new FormControl('', { nonNullable: true }),
    nouveauMotDePasse: new FormControl('', { nonNullable: true, validators: [Validators.minLength(8), Validators.maxLength(72)] }),
  });

  ngOnInit(): void {
    const cached = this.session.profile();
    if (cached) this.patchProfile(cached);
    this.auth.loadProfile().subscribe({
      next: (profile) => { this.patchProfile(profile); this.loading = false; this.cdr.markForCheck(); },
      error: () => {
        this.loading = false;
        this.errorMessage = 'Impossible de charger vos informations de compte.';
        this.cdr.markForCheck();
      },
    });
  }

  private patchProfile(profile: AuthProfile): void {
    this.form.patchValue({ email: profile.email, nom: profile.nom ?? '', prenom: profile.prenom ?? '', telephone: profile.telephone ?? '' });
  }

  save(): void {
    if (this.form.invalid) { this.form.markAllAsTouched(); return; }
    const value = this.form.getRawValue();
    if (value.nouveauMotDePasse && !value.motDePasseActuel) {
      this.errorMessage = 'Saisissez le mot de passe actuel pour en choisir un nouveau.';
      return;
    }
    this.saving = true;
    this.errorMessage = '';
    this.auth.updateAccount({
      email: value.email.trim(), nom: value.nom.trim(), prenom: value.prenom.trim(), telephone: value.telephone.trim(),
      motDePasseActuel: value.motDePasseActuel || undefined,
      nouveauMotDePasse: value.nouveauMotDePasse || undefined,
    }).pipe(switchMap(() => this.auth.loadProfile())).subscribe({
      next: (profile) => {
        this.form.patchValue({ email: profile.email, nom: profile.nom ?? '', prenom: profile.prenom ?? '', telephone: profile.telephone ?? '', motDePasseActuel: '', nouveauMotDePasse: '' });
        this.saving = false;
        this.notifications.show('Vos informations ont été mises à jour.', 'success');
        this.cdr.markForCheck();
      },
      error: (error: HttpErrorResponse) => {
        this.saving = false;
        this.errorMessage = error.error?.message ?? 'La mise à jour du compte a échoué.';
        this.cdr.markForCheck();
      },
    });
  }
}
