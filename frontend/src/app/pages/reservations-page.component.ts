import { ChangeDetectorRef, Component, OnInit, inject } from '@angular/core';
import { CurrencyPipe, DatePipe } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { RouterLink } from '@angular/router';
import { ApiService } from '../core/api.service';
import { NotificationService } from '../core/notification.service';
import { Reservation } from '../core/models';

@Component({
  selector: 'app-reservations-page',
  standalone: true,
  imports: [CurrencyPipe, DatePipe, RouterLink],
  template: `
    <div class="page-heading">
      <div><div class="eyebrow">ESPACE CLIENT</div><h1>Mes réservations</h1><p class="muted">Retrouvez l’historique et le statut de vos locations.</p></div>
      <div class="heading-mark"><span>{{ reservations.length.toString().padStart(2, '0') }}</span><small>LOCATION(S)</small></div>
    </div>
    <div class="status-tabs">
      <button type="button" [class.selected]="filter === 'TOUTES'" (click)="filter = 'TOUTES'">Toutes <span>{{ reservations.length }}</span></button>
      <button type="button" [class.selected]="filter === 'ACTIVES'" (click)="filter = 'ACTIVES'">En cours <span>{{ activeCount }}</span></button>
      <button type="button" [class.selected]="filter === 'TERMINEES'" (click)="filter = 'TERMINEES'">Terminées</button>
    </div>
    @if (loading) { <div class="loading-state"><span class="spinner"></span>Chargement de vos réservations…</div> }
    @if (!loading && filteredReservations.length === 0) {
      <div class="empty-state panel"><span class="empty-icon">⌕</span><h3>Aucune réservation</h3><p>Vos prochaines locations apparaîtront ici.</p><a class="button button-dark" routerLink="/vehicules">Rechercher un véhicule →</a></div>
    }
    <div class="reservation-list">
      @for (reservation of filteredReservations; track reservation.id) {
        <article class="reservation-card panel">
          <div class="reservation-date"><span>{{ reservation.dateDebut | date:'dd' }}</span><small>{{ reservation.dateDebut | date:'MMM yyyy':'':'fr-FR' }}</small></div>
          <div class="reservation-main">
            <div class="reservation-title"><div><div class="eyebrow">RÉSERVATION #{{ reservation.id }}</div><h3>Véhicule #{{ reservation.vehiculeId }}</h3></div><span class="status-pill" [attr.data-status]="reservation.statut">{{ statusLabel(reservation.statut) }}</span></div>
            <p class="muted">{{ reservation.dateDebut | date:'dd MMM yyyy':'':'fr-FR' }} — {{ reservation.dateFin | date:'dd MMM yyyy':'':'fr-FR' }} · Agence #{{ reservation.agenceDepartId }}</p>
            <div class="reservation-details"><span>Total <strong>{{ reservation.prixTotal | currency:'TND':'symbol':'1.3-3':'fr-TN' }}</strong></span><span>Acompte <strong>{{ reservation.acompteRequis | currency:'TND':'symbol':'1.3-3':'fr-TN' }}</strong></span>
              @if (reservation.referenceContrat) { <span>Contrat <strong>{{ reservation.referenceContrat }}</strong></span> }
            </div>
          </div>
          <div class="reservation-actions">
            @if (reservation.statut === 'EN_ATTENTE') {
              <button class="button button-primary" type="button" [disabled]="actionId === reservation.id"
                      (click)="confirmDeposit(reservation)">Enregistrer l’acompte</button>
            }
            @if (reservation.statut === 'EN_ATTENTE' || reservation.statut === 'CONFIRMEE') {
              <button class="button button-outline" type="button" [disabled]="actionId === reservation.id" (click)="cancel(reservation)">Annuler</button>
            }
            @if (reservation.contratId) {
              <button class="button button-dark" type="button" [disabled]="actionId === reservation.id" (click)="download(reservation)">Télécharger le contrat ↓</button>
            }
          </div>
        </article>
      }
    </div>
  `,
})
export class ReservationsPageComponent implements OnInit {
  private readonly api = inject(ApiService);
  private readonly notifications = inject(NotificationService);
  private readonly cdr = inject(ChangeDetectorRef);

  reservations: Reservation[] = [];
  loading = true;
  actionId: number | null = null;
  filter: 'TOUTES' | 'ACTIVES' | 'TERMINEES' = 'TOUTES';

  get filteredReservations(): Reservation[] {
    if (this.filter === 'ACTIVES') {
      return this.reservations.filter((reservation) => ['EN_ATTENTE', 'CONFIRMEE', 'EN_COURS'].includes(reservation.statut));
    }
    if (this.filter === 'TERMINEES') {
      return this.reservations.filter((reservation) => ['TERMINEE', 'ANNULEE'].includes(reservation.statut));
    }
    return this.reservations;
  }

  get activeCount(): number {
    return this.reservations.filter((reservation) => ['EN_ATTENTE', 'CONFIRMEE', 'EN_COURS'].includes(reservation.statut)).length;
  }

  ngOnInit(): void {
    this.reload();
  }

  statusLabel(status: string): string {
    return ({
      EN_ATTENTE: 'En attente',
      CONFIRMEE: 'Confirmée',
      EN_COURS: 'En cours',
      TERMINEE: 'Terminée',
      ANNULEE: 'Annulée',
    } as Record<string, string>)[status] ?? status;
  }

  cancel(reservation: Reservation): void {
    this.actionId = reservation.id;
    this.api.cancellationRefund(reservation.id).subscribe({
      next: (refund) => {
        const accepted = window.confirm(
          `Remboursement prévu : ${new Intl.NumberFormat('fr-TN', { style: 'currency', currency: 'TND' }).format(refund)}. Confirmer l’annulation ?`,
        );
        if (!accepted) {
          this.actionId = null;
          return;
        }
        this.api.cancelReservation(reservation.id).subscribe({
          next: (actualRefund) => {
            this.notifications.show(`Réservation annulée. Remboursement : ${new Intl.NumberFormat('fr-TN', { style: 'currency', currency: 'TND' }).format(actualRefund)}.`, 'success');
            this.actionId = null;
            this.reload();
          },
          error: (error: unknown) => this.handleError(error, 'L’annulation a échoué.'),
        });
      },
      error: (error: unknown) => this.handleError(error, 'Le remboursement prévu n’a pas pu être calculé.'),
    });
  }

  confirmDeposit(reservation: Reservation): void {
    this.actionId = reservation.id;
    this.api.confirmReservation(reservation.id, reservation.acompteRequis).subscribe({
      next: () => {
        this.actionId = null;
        this.notifications.show('Acompte enregistré et réservation confirmée.', 'success');
        this.reload();
      },
      error: (error: unknown) => this.handleError(error, 'La confirmation de l’acompte a échoué.'),
    });
  }

  download(reservation: Reservation): void {
    this.actionId = reservation.id;
    this.api.downloadContract(reservation.id).subscribe({
      next: (blob) => {
        const url = URL.createObjectURL(blob);
        const anchor = document.createElement('a');
        anchor.href = url;
        anchor.download = `contrat-${reservation.id}.txt`;
        anchor.click();
        setTimeout(() => URL.revokeObjectURL(url), 1000);
        this.actionId = null;
      },
      error: (error: unknown) => this.handleError(error, 'Le contrat n’a pas pu être téléchargé.'),
    });
  }

  private reload(): void {
    this.loading = true;
    this.api.reservations().subscribe({
      next: (page) => {
        this.reservations = page.content;
        this.loading = false;
        this.cdr.markForCheck();
      },
      error: (error: unknown) => {
        this.loading = false;
        this.handleError(error, 'Impossible de charger vos réservations.');
        this.cdr.markForCheck();
      },
    });
  }

  private handleError(error: unknown, fallback: string): void {
    this.actionId = null;
    const message = error instanceof HttpErrorResponse
      ? error.error?.message ?? error.error?.detail ?? fallback
      : fallback;
    this.notifications.show(message, 'error');
  }
}
