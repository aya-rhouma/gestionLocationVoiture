import { ChangeDetectorRef, Component, OnInit, inject } from '@angular/core';
import { CurrencyPipe, DatePipe } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { forkJoin } from 'rxjs';
import { ApiService } from '../core/api.service';
import { AuthSessionService } from '../core/auth-session.service';
import { Agency, Reservation, Vehicle } from '../core/models';
import { NotificationService } from '../core/notification.service';

const todayLocal = (): string => {
  const date = new Date();
  date.setMinutes(date.getMinutes() - date.getTimezoneOffset());
  return date.toISOString().slice(0, 10);
};

@Component({
  selector: 'app-operations-page',
  standalone: true,
  imports: [CurrencyPipe, DatePipe, ReactiveFormsModule],
  template: `
    <div class="page-heading">
      <div><div class="eyebrow">TABLEAU DE BORD AGENT</div><h1>Opérations du jour</h1><p class="muted">{{ today | date:'EEEE dd MMMM yyyy':'':'fr-FR' }}</p></div>
      <button class="button button-outline" type="button" (click)="reload()">Actualiser ↻</button>
    </div>
    @if (feeResult; as result) {
      <div class="notice notice-success">Retour #{{ result.reservationId }} enregistré — frais calculés : <strong>{{ result.amount | currency:'TND':'symbol':'1.3-3':'fr-TN' }}</strong>. Le niveau de carburant est conservé sans frais automatiques.</div>
    }
    <div class="operations-columns">
      <section>
        <div class="section-heading"><div><span class="eyebrow">MISE À DISPOSITION</span><h2>Départs <span class="count-badge">{{ departures.length }}</span></h2></div></div>
        @if (!departures.length && !loading) { <div class="empty-state panel compact"><p>Aucun départ confirmé aujourd’hui.</p></div> }
        @for (reservation of departures; track reservation.id) {
          <article class="operation-card panel">
            <div class="operation-card-top"><div><div class="eyebrow">RÉSERVATION #{{ reservation.id }}</div><h3>Véhicule #{{ reservation.vehiculeId }}</h3></div><span class="status-pill" data-status="CONFIRMEE">À remettre</span></div>
            <div class="operation-meta"><span>Départ {{ reservation.dateDebut | date:'HH:mm' }}</span><span>Client #{{ reservation.clientId }}</span><span>Prévu retour {{ reservation.dateFin | date:'dd/MM HH:mm' }}</span></div>
            <form [formGroup]="departureForm" (ngSubmit)="start(reservation)" class="inline-action">
              <label>Carburant au départ (%)
                <input type="number" formControlName="fuel" min="0" max="100">
              </label>
              <button class="button button-primary" type="submit" [disabled]="departureForm.invalid || actionId === reservation.id">
                {{ actionId === reservation.id ? 'Enregistrement…' : 'Remettre le véhicule →' }}
              </button>
            </form>
          </article>
        }
      </section>
      <section>
        <div class="section-heading"><div><span class="eyebrow">RETOUR EN AGENCE</span><h2>Retours <span class="count-badge">{{ returns.length }}</span></h2></div></div>
        @if (!returns.length && !loading) { <div class="empty-state panel compact"><p>Aucun retour prévu aujourd’hui.</p></div> }
        @for (reservation of returns; track reservation.id) {
          <article class="operation-card panel">
            <div class="operation-card-top"><div><div class="eyebrow">RÉSERVATION #{{ reservation.id }}</div><h3>Véhicule #{{ reservation.vehiculeId }}</h3></div><span class="status-pill" data-status="EN_COURS">En location</span></div>
            <div class="operation-meta"><span>Retour prévu {{ reservation.dateFin | date:'HH:mm' }}</span><span>Client #{{ reservation.clientId }}</span><span>Km départ {{ vehicleMileage(reservation.vehiculeId) }}</span></div>
            <form [formGroup]="returnFormFor(reservation)" (ngSubmit)="returnVehicle(reservation)" class="return-form">
              <label>Kilométrage au retour
                <input type="number" formControlName="mileage" min="0" placeholder="ex. 45210">
              </label>
              <label>Carburant au retour (%)
                <input type="number" formControlName="fuel" min="0" max="100">
              </label>
              <label>Agence de retour
                <select formControlName="agencyId">
                  @for (agency of agencies; track agency.id) { <option [ngValue]="agency.id">{{ agency.nom }}</option> }
                </select>
              </label>
              <button class="button button-dark" type="submit" [disabled]="returnFormFor(reservation).invalid || actionId === reservation.id">
                {{ actionId === reservation.id ? 'Calcul…' : 'Enregistrer le retour' }}
              </button>
            </form>
            @if (feeResult?.reservationId === reservation.id) {
              <div class="fee-result"><span>Frais calculés (retard + kilomètres)</span><strong>{{ feeResult.amount | currency:'TND':'symbol':'1.3-3':'fr-TN' }}</strong><small>Carburant enregistré sans frais automatique.</small></div>
            }
          </article>
        }
      </section>
    </div>
    @if (loading) { <div class="loading-state"><span class="spinner"></span>Mise à jour des opérations…</div> }
  `,
})
export class OperationsPageComponent implements OnInit {
  private readonly api = inject(ApiService);
  private readonly notifications = inject(NotificationService);
  private readonly session = inject(AuthSessionService);
  private readonly cdr = inject(ChangeDetectorRef);

  readonly today = todayLocal();
  readonly departureForm = new FormGroup({
    fuel: new FormControl<number | null>(null, [Validators.required, Validators.min(0), Validators.max(100)]),
  });
  private readonly returnForms = new Map<number, FormGroup<{
    mileage: FormControl<number | null>;
    fuel: FormControl<number | null>;
    agencyId: FormControl<number | null>;
  }>>();
  reservations: Reservation[] = [];
  agencies: Agency[] = [];
  vehicles: Vehicle[] = [];
  loading = true;
  actionId: number | null = null;
  feeResult: { reservationId: number; amount: number } | null = null;

  get departures(): Reservation[] {
    return this.reservations.filter((reservation) => reservation.dateDebut.startsWith(this.today) && reservation.statut === 'CONFIRMEE');
  }

  get returns(): Reservation[] {
    return this.reservations.filter((reservation) => reservation.dateFin.startsWith(this.today) && reservation.statut === 'EN_COURS');
  }

  ngOnInit(): void {
    this.api.agencies().subscribe({
      next: (agencies) => {
        const agentAgencyId = this.profileAgencyId;
        this.agencies = agentAgencyId
          ? agencies.filter((agency) => agency.id === agentAgencyId)
          : agencies;
        this.cdr.markForCheck();
      },
      error: () => this.notifications.show('Impossible de charger les agences.', 'error'),
    });
    this.reload();
  }

  private get profileAgencyId(): number | null {
    return this.session.profile()?.agentAgencyId ?? null;
  }

  vehicleMileage(id: number): number | string {
    return this.vehicles.find((vehicle) => vehicle.id === id)?.kilometrage ?? '—';
  }

  returnFormFor(reservation: Reservation): FormGroup<{
    mileage: FormControl<number | null>;
    fuel: FormControl<number | null>;
    agencyId: FormControl<number | null>;
  }> {
    let form = this.returnForms.get(reservation.id);
    if (!form) {
      form = new FormGroup({
        mileage: new FormControl<number | null>(null, [Validators.required, Validators.min(0)]),
        fuel: new FormControl<number | null>(null, [Validators.required, Validators.min(0), Validators.max(100)]),
        agencyId: new FormControl<number | null>(
          this.profileAgencyId ?? reservation.agenceRetourId,
          Validators.required,
        ),
      });
      this.returnForms.set(reservation.id, form);
    }
    return form;
  }

  start(reservation: Reservation): void {
    const fuel = this.departureForm.controls.fuel.value;
    if (fuel === null || this.departureForm.invalid) {
      this.departureForm.markAllAsTouched();
      return;
    }
    this.actionId = reservation.id;
    this.api.startRental(reservation.id, fuel).subscribe({
      next: () => {
        this.notifications.show('Départ enregistré et contrat créé.', 'success');
        this.reload();
      },
      error: (error: unknown) => this.handleError(error, 'La remise du véhicule a échoué.'),
    });
  }

  returnVehicle(reservation: Reservation): void {
    const form = this.returnFormFor(reservation);
    const { mileage, fuel, agencyId } = form.getRawValue();
    const minimumMileage = this.vehicles.find((vehicle) => vehicle.id === reservation.vehiculeId)?.kilometrage ?? 0;
    if (mileage === null || fuel === null || agencyId === null || mileage < minimumMileage || form.invalid) {
      form.markAllAsTouched();
      if (mileage !== null && mileage < minimumMileage) {
        this.notifications.show(`Le kilométrage doit être au moins ${minimumMileage}.`, 'error');
      }
      return;
    }
    this.actionId = reservation.id;
    this.api.returnRental(reservation.id, mileage, fuel, agencyId).subscribe({
      next: (amount) => {
        this.feeResult = { reservationId: reservation.id, amount };
        this.notifications.show('Retour enregistré. Les frais ont été calculés.', 'success');
        this.cdr.markForCheck();
        this.reload(false);
      },
      error: (error: unknown) => this.handleError(error, 'Le retour du véhicule a échoué.'),
    });
  }

  reload(showLoading = true): void {
    this.loading = showLoading;
    forkJoin({
      page: this.api.reservations(this.today, this.today),
      vehicles: this.api.vehicles(),
    }).subscribe({
      next: ({ page, vehicles }) => {
        this.reservations = page.content;
        this.vehicles = vehicles;
        this.loading = false;
        this.actionId = null;
        this.cdr.markForCheck();
      },
      error: (error: unknown) => this.handleError(error, 'Impossible de charger le tableau des opérations.'),
    });
  }

  private handleError(error: unknown, fallback: string): void {
    this.actionId = null;
    this.loading = false;
    const message = error instanceof HttpErrorResponse
      ? error.error?.message ?? error.error?.detail ?? fallback
      : fallback;
    this.notifications.show(message, 'error');
    this.cdr.markForCheck();
  }
}
