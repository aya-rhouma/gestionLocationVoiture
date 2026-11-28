import { ChangeDetectorRef, Component, OnInit, inject } from '@angular/core';
import { HttpErrorResponse } from '@angular/common/http';
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { ApiService } from '../core/api.service';
import { NotificationService } from '../core/notification.service';

@Component({
  selector: 'app-my-agency-page',
  standalone: true,
  imports: [ReactiveFormsModule],
  template: `
    <div class="page-heading"><div><div class="eyebrow">ESPACE AGENT</div><h1>Mon agence</h1><p class="muted">Mettez à jour les coordonnées de votre agence.</p></div></div>
    <section class="panel" style="max-width:820px;padding:24px">
      @if (loading) { <div class="loading-state"><span class="spinner"></span>Chargement de l’agence…</div> }
      @else {
        <form [formGroup]="form" (ngSubmit)="save()" class="form-stack">
          <div class="form-grid">
            <label>Nom de l’agence<input formControlName="nom"></label>
            <label>Ville<input formControlName="ville"></label>
            <label>Adresse<input formControlName="adresse"></label>
            <label>Téléphone<input type="tel" formControlName="telephone"></label>
            <label>E-mail<input type="email" formControlName="email"></label>
          </div>
          @if (errorMessage) { <p class="field-error">{{ errorMessage }}</p> }
          <button class="button button-primary" type="submit" [disabled]="saving || form.invalid">{{ saving ? 'Enregistrement…' : 'Enregistrer les coordonnées' }}</button>
        </form>
      }
    </section>
  `,
})
export class MyAgencyPageComponent implements OnInit {
  private readonly api = inject(ApiService);
  private readonly notifications = inject(NotificationService);
  private readonly cdr = inject(ChangeDetectorRef);
  loading = true;
  saving = false;
  errorMessage = '';
  readonly form = new FormGroup({
    nom: new FormControl('', { nonNullable: true, validators: [Validators.required, Validators.maxLength(120)] }),
    ville: new FormControl('', { nonNullable: true, validators: [Validators.required, Validators.maxLength(100)] }),
    adresse: new FormControl('', { nonNullable: true, validators: [Validators.required, Validators.maxLength(255)] }),
    telephone: new FormControl('', { nonNullable: true, validators: [Validators.maxLength(30)] }),
    email: new FormControl('', { nonNullable: true, validators: [Validators.required, Validators.email, Validators.maxLength(180)] }),
  });

  ngOnInit(): void {
    this.api.myAgency().subscribe({
      next: (agency) => {
        this.form.patchValue({ nom: agency.nom, ville: agency.ville ?? '', adresse: agency.adresse ?? '',
          telephone: agency.telephone ?? '', email: agency.email });
        this.loading = false;
        this.cdr.markForCheck();
      },
      error: () => {
        this.loading = false;
        this.errorMessage = 'Impossible de charger votre agence. Vérifiez que votre demande Agent a été approuvée.';
        this.cdr.markForCheck();
      },
    });
  }

  save(): void {
    if (this.form.invalid) { this.form.markAllAsTouched(); return; }
    this.saving = true;
    this.errorMessage = '';
    const value = this.form.getRawValue();
    this.api.updateMyAgency({ nom: value.nom.trim(), ville: value.ville.trim(), adresse: value.adresse.trim(),
      telephone: value.telephone.trim() || null, email: value.email.trim() }).subscribe({
      next: (agency) => {
        this.form.patchValue({ nom: agency.nom, ville: agency.ville ?? '', adresse: agency.adresse ?? '',
          telephone: agency.telephone ?? '', email: agency.email });
        this.saving = false;
        this.notifications.show('Les coordonnées de votre agence ont été mises à jour.', 'success');
        this.cdr.markForCheck();
      },
      error: (error: HttpErrorResponse) => {
        this.saving = false;
        this.errorMessage = error.error?.message ?? 'Impossible de modifier les coordonnées de l’agence.';
        this.cdr.markForCheck();
      },
    });
  }
}
