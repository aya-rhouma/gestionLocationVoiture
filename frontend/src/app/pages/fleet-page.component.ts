import { ChangeDetectorRef, Component, OnInit, inject } from '@angular/core';
import { DatePipe } from '@angular/common';
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { forkJoin } from 'rxjs';
import { ApiService } from '../core/api.service';
import { Maintenance, Reservation, Vehicle } from '../core/models';
import { NotificationService } from '../core/notification.service';
import { rentalPeriodValidator } from '../core/date-validators';

const asDateInput = (date: Date): string => {
  date.setMinutes(date.getMinutes() - date.getTimezoneOffset());
  return date.toISOString().slice(0, 10);
};

@Component({
  selector: 'app-fleet-page',
  standalone: true,
  imports: [DatePipe, ReactiveFormsModule],
  template: `
    <div class="page-heading">
      <div><div class="eyebrow">VUE FLOTTE</div><h1>Planning des véhicules</h1><p class="muted">Réservations et maintenances sur la période sélectionnée.</p></div>
      <div class="heading-mark"><span>{{ vehicles.length.toString().padStart(2, '0') }}</span><small>VÉHICULES</small></div>
    </div>
    <section class="panel planner-toolbar">
      <form [formGroup]="periodForm" (ngSubmit)="reload()" class="planner-filters">
        <label>Du<input type="date" formControlName="debut"></label>
        <label>Au<input type="date" formControlName="fin"></label>
        <button class="button button-dark" type="submit" [disabled]="loading || periodForm.invalid">Afficher le planning</button>
      </form>
      <div class="planner-legend"><span><i class="legend-booking"></i> Réservation</span><span><i class="legend-maintenance"></i> Maintenance</span></div>
    </section>
    @if (periodForm.invalid && periodForm.touched) { <p class="field-error form-error">Choisissez une période valide de 1 à 30 jours.</p> }

    @if (loading) { <div class="loading-state"><span class="spinner"></span>Chargement du planning…</div> }
    @if (!loading && !vehicles.length) { <div class="empty-state panel"><h3>Aucun véhicule à afficher</h3><p>Votre rôle ou votre agence ne dispose pas de véhicules dans la flotte.</p></div> }

    @if (!loading && vehicles.length) {
      <section class="panel gantt-panel">
        <div class="gantt-head">
          <div class="gantt-vehicle-label">VÉHICULE</div>
          <div class="gantt-days">
            @for (day of days; track day) { <span>{{ day | date:'dd MMM':'':'fr-FR' }}</span> }
          </div>
        </div>
        @for (vehicle of vehicles; track vehicle.id) {
          <div class="gantt-row">
            <div class="gantt-vehicle"><strong>{{ vehicle.marque }} {{ vehicle.modele }}</strong><small>{{ vehicle.immatriculation }} · #{{ vehicle.id }}</small></div>
            <div class="gantt-track">
              @for (reservation of bookingsFor(vehicle.id); track reservation.id) {
                <div class="gantt-bar gantt-booking"
                     [style.left.%]="barLeft(reservation.dateDebut)"
                     [style.width.%]="barWidth(reservation.dateDebut, reservation.dateFin)"
                     [title]="'Réservation #' + reservation.id + ' — ' + reservation.statut">
                  {{ reservation.statut === 'EN_COURS' ? 'En location' : 'Réservation' }}
                </div>
              }
              @for (maintenance of maintenanceFor(vehicle.id); track maintenance.id) {
                <div class="gantt-bar gantt-maintenance"
                     [style.left.%]="barLeft(maintenance.dateDebut)"
                     [style.width.%]="barWidth(maintenance.dateDebut, maintenance.dateFin ?? periodForm.controls.fin.value)"
                     [title]="maintenance.description">
                  Maintenance
                </div>
              }
            </div>
          </div>
        }
      </section>
      <p class="planner-footnote">Les barres sont limitées à la période affichée. Sélectionnez une nouvelle période pour consulter d’autres dates.</p>
    }
  `,
})
export class FleetPageComponent implements OnInit {
  private readonly api = inject(ApiService);
  private readonly notifications = inject(NotificationService);
  private readonly cdr = inject(ChangeDetectorRef);

  readonly periodForm = new FormGroup({
    debut: new FormControl(asDateInput(new Date()), { nonNullable: true, validators: [Validators.required] }),
    fin: new FormControl(asDateInput(new Date(Date.now() + 13 * 86_400_000)), { nonNullable: true, validators: [Validators.required] }),
  }, { validators: rentalPeriodValidator });

  vehicles: Vehicle[] = [];
  reservations: Reservation[] = [];
  maintenances: Maintenance[] = [];
  days: Date[] = [];
  loading = true;

  ngOnInit(): void {
    this.reload();
  }

  reload(): void {
    if (this.periodForm.invalid) {
      this.periodForm.markAllAsTouched();
      return;
    }
    this.loading = true;
    const { debut, fin } = this.periodForm.getRawValue();
    this.days = this.createDays(debut, fin);
    forkJoin({
      vehicles: this.api.vehicles(),
      reservations: this.api.reservations(debut, fin),
      maintenances: this.api.maintenances(),
    }).subscribe({
      next: ({ vehicles, reservations, maintenances }) => {
        this.vehicles = vehicles;
        this.reservations = reservations.content.filter((reservation) => reservation.statut !== 'ANNULEE');
        this.maintenances = maintenances.filter((maintenance) => maintenance.statut !== 'TERMINEE');
        this.loading = false;
        this.cdr.markForCheck();
      },
      error: () => {
        this.loading = false;
        this.notifications.show('Impossible de charger le planning de la flotte.', 'error');
        this.cdr.markForCheck();
      },
    });
  }

  bookingsFor(vehicleId: number): Reservation[] {
    return this.reservations.filter((reservation) => reservation.vehiculeId === vehicleId);
  }

  maintenanceFor(vehicleId: number): Maintenance[] {
    return this.maintenances.filter((maintenance) => maintenance.vehiculeId === vehicleId);
  }

  barLeft(startValue: string): number {
    const [rangeStart, rangeEnd] = this.rangeBounds();
    const start = Math.max(this.toTimestamp(startValue), rangeStart);
    return Math.max(0, Math.min(100, ((start - rangeStart) / (rangeEnd - rangeStart)) * 100));
  }

  barWidth(startValue: string, endValue: string): number {
    const [rangeStart, rangeEnd] = this.rangeBounds();
    const start = Math.max(this.toTimestamp(startValue), rangeStart);
    const end = Math.min(this.toTimestamp(endValue), rangeEnd);
    if (end <= start) {
      return 0;
    }
    return Math.max(1, Math.min(100, ((end - start) / (rangeEnd - rangeStart)) * 100));
  }

  private createDays(start: string, end: string): Date[] {
    const startDate = new Date(`${start}T00:00:00`);
    const count = Math.round((new Date(`${end}T00:00:00`).getTime() - startDate.getTime()) / 86_400_000) + 1;
    return Array.from({ length: count }, (_, index) => {
      const date = new Date(startDate);
      date.setDate(startDate.getDate() + index);
      return date;
    });
  }

  private rangeBounds(): [number, number] {
    const { debut, fin } = this.periodForm.getRawValue();
    const start = new Date(`${debut}T00:00:00`).getTime();
    const end = new Date(`${fin}T23:59:59`).getTime();
    return [start, end];
  }

  private toTimestamp(value: string): number {
    return new Date(value.length === 10 ? `${value}T00:00:00` : value).getTime();
  }
}
