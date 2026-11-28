import { Component, DestroyRef, OnInit, inject } from '@angular/core';
import { CurrencyPipe } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { Subject, debounceTime, switchMap } from 'rxjs';
import { ApiService } from '../core/api.service';
import { AuthSessionService } from '../core/auth-session.service';
import { Agency, RentalOption, ReservationSimulation } from '../core/models';
import { NotificationService } from '../core/notification.service';

@Component({
  selector: 'app-booking-page',
  standalone: true,
  imports: [CurrencyPipe, ReactiveFormsModule, RouterLink],
  template: `
    <div class="page-heading">
      <div><div class="eyebrow">ÉTAPE 02 — VOTRE RÉSERVATION</div><h1>Finaliser la réservation</h1><p class="muted">Choisissez vos options et vérifiez le montant avant confirmation.</p></div>
      <a routerLink="/vehicules" class="text-link">← Retour aux résultats</a>
    </div>
    @if (!session.profile()?.clientId) {
      <div class="notice notice-warning">Aucun profil client n’est lié à ce compte. Complétez votre inscription avant de réserver.</div>
    }
    <div class="booking-layout">
      <section class="panel booking-main">
        <div class="section-title"><span class="step-badge">01</span><div><h2>Votre véhicule</h2><p>{{ vehicleName }}</p></div></div>
        <div class="booking-dates"><div><small>DÉPART</small><strong>{{ debut }}</strong></div><span>→</span><div><small>RETOUR</small><strong>{{ fin }}</strong></div></div>
        <form [formGroup]="form" class="form-stack">
          <label>Agence de retour
            <select formControlName="agenceRetourId">
              @for (agency of agencies; track agency.id) {
                <option [ngValue]="agency.id">{{ agency.nom }}</option>
              }
            </select>
          </label>
          <div class="section-title options-heading"><span class="step-badge">02</span><div><h2>Options complémentaires</h2><p>Le tarif se recalcule automatiquement.</p></div></div>
          @if (!options.length) { <p class="muted">Aucune option n’est proposée pour le moment.</p> }
          <div class="option-list">
            @for (option of options; track option.id) {
              <label class="option-row">
                <input type="checkbox" [checked]="selectedOptionIds.includes(option.id)" (change)="toggleOption(option.id, $event)">
                <span class="option-check"></span><span class="option-copy"><strong>{{ option.nom }}</strong><small>{{ option.tarifJournalier ? 'Par jour de location' : 'Forfait unique' }}</small></span>
                <b>{{ option.prix | currency:'TND':'symbol':'1.3-3':'fr-TN' }}{{ option.tarifJournalier ? '/j' : '' }}</b>
              </label>
            }
          </div>
        </form>
        <div class="payment-note"><span>i</span><p>Mode démonstration : l’acompte est enregistré sans transaction bancaire. Aucun prestataire de paiement externe n’est configuré.</p></div>
      </section>
      <aside class="panel booking-summary">
        <div class="eyebrow">RÉCAPITULATIF</div>
        <h2>Votre séjour</h2>
        <div class="summary-row"><span>Durée</span><strong>{{ simulation?.nombreJours ?? '—' }} jours</strong></div>
        <div class="summary-row"><span>Véhicule + options</span><strong>{{ simulation?.prixTotal | currency:'TND':'symbol':'1.3-3':'fr-TN' }}</strong></div>
        <div class="summary-total"><span>Total estimé</span><strong>{{ simulation?.prixTotal | currency:'TND':'symbol':'1.3-3':'fr-TN' }}</strong></div>
        <div class="deposit-box"><span>Acompte à régler</span><strong>{{ simulation?.acompteRequis | currency:'TND':'symbol':'1.3-3':'fr-TN' }}</strong></div>
        <label>Mode déclaré pour la démonstration
          <select [formControl]="form.controls.modePaiement">
            <option value="CARTE">Carte (simulation)</option>
            <option value="ESPECES">Espèces</option>
            <option value="VIREMENT">Virement</option>
          </select>
        </label>
        @if (simulationLoading) { <p class="muted small">Mise à jour du tarif…</p> }
        <button class="button button-primary full-width" type="button" (click)="book()"
                [disabled]="booking || simulationLoading || !simulation || !session.profile()?.clientId || form.invalid">
        {{ booking ? 'Confirmation…' : 'Enregistrer l’acompte (mode démo)' }} <span>→</span>
        </button>
        <p class="summary-foot">Le montant définitif est calculé par le serveur.</p>
      </aside>
    </div>
  `,
})
export class BookingPageComponent implements OnInit {
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly api = inject(ApiService);
  private readonly notifications = inject(NotificationService);
  private readonly destroyRef = inject(DestroyRef);
  readonly session = inject(AuthSessionService);

  private readonly simulate$ = new Subject<void>();
  private readonly params = this.route.snapshot.queryParamMap;
  readonly vehiculeId = Number(this.params.get('vehiculeId'));
  readonly agenceId = Number(this.params.get('agenceId'));
  readonly debut = this.params.get('debut') ?? '';
  readonly fin = this.params.get('fin') ?? '';
  readonly vehicleName = `${this.params.get('marque') ?? 'Véhicule'} ${this.params.get('modele') ?? ''}`.trim();
  readonly dateDebut = `${this.debut}T10:00:00`;
  readonly dateFin = `${this.fin}T10:00:00`;
  readonly form = new FormGroup({
    agenceRetourId: new FormControl<number | null>(this.agenceId || null, Validators.required),
    modePaiement: new FormControl('VIREMENT', { nonNullable: true }),
    optionIds: new FormControl<number[]>([], { nonNullable: true }),
  });

  agencies: Agency[] = [];
  options: RentalOption[] = [];
  simulation: ReservationSimulation | null = null;
  selectedOptionIds: number[] = [];
  simulationLoading = false;
  booking = false;

  ngOnInit(): void {
    if (!this.vehiculeId || !this.agenceId || !this.debut || !this.fin) {
      this.notifications.show('Les détails du véhicule ou des dates sont manquants.', 'error');
      return;
    }
    this.api.agencies().pipe(takeUntilDestroyed(this.destroyRef)).subscribe({
      next: (agencies) => {
        this.agencies = agencies;
        if (!agencies.some((agency) => agency.id === this.agenceId)) {
          this.form.controls.agenceRetourId.setValue(agencies[0]?.id ?? null);
        }
      },
      error: () => this.notifications.show('Impossible de charger les agences.', 'error'),
    });
    this.api.options().pipe(takeUntilDestroyed(this.destroyRef)).subscribe({
      next: (options) => {
        this.options = options;
        this.scheduleSimulation();
      },
      error: () => this.notifications.show('Impossible de charger les options.', 'error'),
    });
    this.simulate$.pipe(
      debounceTime(180),
      switchMap(() => {
        this.simulationLoading = true;
        return this.api.simulateReservation({
          vehiculeId: this.vehiculeId,
          dateDebut: this.dateDebut,
          dateFin: this.dateFin,
          optionIds: this.selectedOptionIds,
        });
      }),
      takeUntilDestroyed(this.destroyRef),
    ).subscribe({
      next: (simulation) => {
        this.simulation = simulation;
        this.simulationLoading = false;
      },
      error: () => {
        this.simulation = null;
        this.simulationLoading = false;
        this.notifications.show('Le tarif n’a pas pu être calculé pour ces dates.', 'error');
      },
    });
    this.scheduleSimulation();
  }

  toggleOption(optionId: number, event: Event): void {
    const checked = (event.target as HTMLInputElement).checked;
    this.selectedOptionIds = checked
      ? [...this.selectedOptionIds, optionId]
      : this.selectedOptionIds.filter((id) => id !== optionId);
    this.form.controls.optionIds.setValue(this.selectedOptionIds);
    this.scheduleSimulation();
  }

  book(): void {
    const clientId = this.session.profile()?.clientId;
    const agenceRetourId = this.form.controls.agenceRetourId.value;
    if (!clientId || !agenceRetourId || !this.simulation || this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    this.booking = true;
    let reservationId: number | null = null;
    this.api.createReservation({
      clientId,
      vehiculeId: this.vehiculeId,
      agenceDepartId: this.agenceId,
      agenceRetourId,
      dateDebut: this.dateDebut,
      dateFin: this.dateFin,
      optionIds: this.selectedOptionIds,
    }).pipe(
      switchMap((reservation) => {
        reservationId = reservation.id;
        return this.api.confirmReservation(
          reservation.id, reservation.acompteRequis, this.form.controls.modePaiement.value,
        );
      }),
      takeUntilDestroyed(this.destroyRef),
    ).subscribe({
      next: () => {
        this.booking = false;
        this.notifications.show('Réservation confirmée et acompte enregistré.', 'success');
        void this.router.navigateByUrl('/mes-reservations');
      },
      error: (error: unknown) => {
        this.booking = false;
        const detail = this.errorMessage(error);
        if (reservationId !== null) {
          this.notifications.show(
            `Réservation #${reservationId} créée, mais la confirmation de l’acompte a échoué. ${detail}`,
            'error',
          );
          void this.router.navigateByUrl('/mes-reservations');
          return;
        }
        this.notifications.show(`La création de la réservation a échoué. ${detail}`, 'error');
      },
    });
  }

  private errorMessage(error: unknown): string {
    if (error instanceof HttpErrorResponse) {
      const message = error.error?.message ?? error.error?.detail;
      if (typeof message === 'string' && message.trim()) {
        return message;
      }
      if (error.status === 0) {
        return 'Le serveur est inaccessible. Vérifiez que le backend est démarré.';
      }
      return `Erreur HTTP ${error.status}${error.statusText ? ` (${error.statusText})` : ''}.`;
    }
    return 'Une erreur inattendue est survenue.';
  }

  private scheduleSimulation(): void {
    if (this.vehiculeId && this.debut && this.fin) {
      this.simulation = null;
      this.simulationLoading = true;
      this.simulate$.next();
    }
  }
}
