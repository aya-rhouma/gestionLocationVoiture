import { HttpErrorResponse } from '@angular/common/http';
import { ChangeDetectorRef, Component, OnInit, inject } from '@angular/core';
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { ApiService } from '../core/api.service';
import { AuthSessionService } from '../core/auth-session.service';
import { Agency } from '../core/models';
import { NotificationService } from '../core/notification.service';
import { Router } from '@angular/router';

@Component({
  selector: 'app-vehicle-create-page',
  standalone: true,
  imports: [ReactiveFormsModule],
  template: `
    <div class="page-heading">
      <div><div class="eyebrow">PARC AUTOMOBILE</div><h1>Ajouter un véhicule</h1>
        <p class="muted">Enregistrez un véhicule dans votre agence.</p></div>
    </div>
    <section class="panel" style="max-width: 820px; padding: 24px">
      @if (loading) { <div class="loading-state"><span class="spinner"></span>Chargement des agences…</div> }
      @else {
        <form [formGroup]="form" (ngSubmit)="create()" class="form-stack">
          <div class="form-grid">
            <label>Marque<input formControlName="marque" placeholder="Toyota"></label>
            <label>Modèle<input formControlName="modele" placeholder="Corolla"></label>
            <label>Année<input type="number" formControlName="annee" min="1900" [max]="currentYear + 1"></label>
            <label>Immatriculation<input formControlName="immatriculation" placeholder="123 TU 4567"></label>
            <label>Boîte de vitesse<select formControlName="boiteVitesse"><option value="">Choisir</option><option>MANUELLE</option><option>AUTOMATIQUE</option></select></label>
            <label>Carburant<select formControlName="carburant"><option value="">Choisir</option>@for (fuel of fuels; track fuel) { <option [value]="fuel">{{ fuel }}</option> }</select></label>
            <label>Nombre de places<input type="number" formControlName="nombrePlaces" min="1"></label>
            <label>kilométrage<input type="number" formControlName="kilometrage" min="0"></label>
            <label>Prix journalier (TND)<input type="number" formControlName="prixJournalier" min="0.001" step="0.001"></label>
            <label>Catégorie<input formControlName="categorieNom" placeholder="Citadine, SUV, berline…"></label>
            @if (!isAgent) { <label>Agence<select formControlName="agenceId"><option [ngValue]="null">Choisir une agence</option>@for (agency of agencies; track agency.id) { <option [ngValue]="agency.id">{{ agency.nom }} — {{ agency.ville }}</option> }</select></label> }
            @if (errorMessage) { <small class="field-error">{{ errorMessage }}</small> }
          </div>
          <button class="button button-primary" type="submit" [disabled]="saving || form.invalid">{{ saving ? 'Enregistrement…' : 'Ajouter le véhicule' }}</button>
        </form>
      }
    </section>
  `,
})
export class VehicleCreatePageComponent implements OnInit {
  private readonly api = inject(ApiService);
  private readonly session = inject(AuthSessionService);
  private readonly notifications = inject(NotificationService);
  private readonly cdr = inject(ChangeDetectorRef);
  private readonly router = inject(Router);
  readonly currentYear = new Date().getFullYear();
  readonly fuels = ['ESSENCE', 'DIESEL', 'HYBRIDE', 'ELECTRIQUE', 'GPL'];
  agencies: Agency[] = [];
  loading = true;
  saving = false;
  errorMessage = '';
  readonly isAgent = this.session.profile()?.roles.includes('AGENT') ?? false;
  readonly form = new FormGroup({
    marque: new FormControl('', { nonNullable: true, validators: [Validators.required] }),
    modele: new FormControl('', { nonNullable: true, validators: [Validators.required] }),
    annee: new FormControl<number | null>(this.currentYear, [Validators.required, Validators.min(1900), Validators.max(this.currentYear + 1)]),
    boiteVitesse: new FormControl('', { nonNullable: true, validators: [Validators.required] }),
    immatriculation: new FormControl('', { nonNullable: true, validators: [Validators.required] }),
    prixJournalier: new FormControl<number | null>(null, [Validators.required, Validators.min(0.001)]),
    categorieNom: new FormControl('', { nonNullable: true, validators: [Validators.required, Validators.maxLength(40)] }),
    agenceId: new FormControl<number | null>(null),
    carburant: new FormControl('', { nonNullable: true, validators: [Validators.required] }),
    nombrePlaces: new FormControl<number | null>(5, [Validators.required, Validators.min(1)]),
    kilometrage: new FormControl<number | null>(0, [Validators.required, Validators.min(0)]),
  });

  ngOnInit(): void {
    if (this.isAgent) this.finishLoading();
    else this.api.agencies().subscribe({ next: agencies => { this.agencies = agencies; this.finishLoading(); }, error: () => { this.errorMessage = 'Impossible de charger les agences.'; this.finishLoading(); } });
  }

  create(): void {
    if (this.form.invalid || (!this.isAgent && !this.form.controls.agenceId.value)) { this.form.markAllAsTouched(); return; }
    const value = this.form.getRawValue();
    this.saving = true;
    this.api.createVehicle({
      marque: value.marque.trim(), modele: value.modele.trim(), annee: value.annee!,
      boiteVitesse: value.boiteVitesse, immatriculation: value.immatriculation.trim(),
      prixJournalier: value.prixJournalier!, categorieNom: value.categorieNom.trim(),
      ...(this.isAgent ? {} : { agenceId: value.agenceId! }), carburant: value.carburant,
      nombrePlaces: value.nombrePlaces!, kilometrage: value.kilometrage!,
    }).subscribe({
      next: () => { this.saving = false; this.notifications.show('Véhicule ajouté avec succès.', 'success'); void this.router.navigateByUrl('/planning'); this.cdr.markForCheck(); },
      error: (error: HttpErrorResponse) => {
        this.saving = false;
        this.errorMessage = this.serverErrorMessage(error);
        this.cdr.markForCheck();
      },
    });
  }

  private finishLoading(): void { this.loading = false; this.cdr.markForCheck(); }

  private serverErrorMessage(error: HttpErrorResponse): string {
    const body = error.error as { message?: string; errors?: Record<string, string> } | null;
    const validationErrors = body?.errors ? Object.values(body.errors).join(' · ') : '';
    if (validationErrors) return validationErrors;
    if (body?.message) return body.message;
    if (error.status === 401) return 'Votre session a expiré. Reconnectez-vous puis réessayez.';
    if (error.status === 403) return 'Votre compte n’est pas autorisé à ajouter un véhicule.';
    if (error.status === 0) return 'Le serveur est injoignable. Vérifiez qu’il est démarré puis réessayez.';
    return `L’ajout a échoué (erreur ${error.status}). Vérifiez les informations et réessayez.`;
  }
}
