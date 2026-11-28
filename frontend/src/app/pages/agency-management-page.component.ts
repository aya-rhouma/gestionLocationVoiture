import { ChangeDetectorRef, Component, OnInit, inject } from '@angular/core';
import { CurrencyPipe } from '@angular/common';
import { ApiService } from '../core/api.service';
import { Agency, Vehicle } from '../core/models';
import { NotificationService } from '../core/notification.service';

@Component({
  selector: 'app-agency-management-page',
  standalone: true,
  imports: [CurrencyPipe],
  template: `
    <div class="page-heading">
      <div>
        <div class="eyebrow">ADMINISTRATION</div>
        <h1>Gestion des agences</h1>
        <p class="muted">Consultez les agences et leurs responsables.</p>
      </div>
      <button class="button button-outline" type="button" (click)="loadAgencies()" [disabled]="loading">Actualiser ↻</button>
    </div>

    <section class="panel agency-list-panel">
        <div class="eyebrow">RÉSEAU</div>
        <h2>Agences enregistrées <span class="count-badge">{{ agencies.length }}</span></h2>
        @if (loading) {
          <div class="loading-state"><span class="spinner"></span>Chargement des agences…</div>
        } @else if (!agencies.length) {
          <div class="empty-state compact"><p>Aucune agence n’est encore enregistrée.</p></div>
        } @else {
          <div class="agency-list">
            @for (agency of agencies; track agency.id) {
              <article class="agency-list-item">
                <div>
                  <strong>{{ agency.nom }}</strong>
                  <small>{{ agency.ville }} · {{ agency.adresse }}</small>
                  <small>{{ agency.email }}{{ agency.telephone ? ' · ' + agency.telephone : '' }}</small>
                  <small>Responsable : {{ agency.proprietaireNom || 'Non attribué' }}</small>
                </div>
                <div class="agency-list-actions">
                  <span class="agency-transfer">{{ agency.fraisTransfert | currency:'TND':'symbol':'1.3-3':'fr-TN' }}</span>
                  <button class="button button-outline" type="button" [disabled]="vehicleLoadingId === agency.id" (click)="toggleVehicles(agency)">
                    {{ vehicleLoadingId === agency.id ? 'Chargement…' : expandedAgencyId === agency.id ? 'Masquer les véhicules' : 'Lister les véhicules' }}
                  </button>
                  <button class="button button-danger" type="button" [disabled]="deletingAgencyId === agency.id" (click)="removeAgency(agency)">
                    {{ deletingAgencyId === agency.id ? 'Suppression…' : 'Supprimer l’agence' }}
                  </button>
                </div>
                @if (expandedAgencyId === agency.id) {
                  <div class="agency-vehicles">
                    @if (vehicleLoadingId === agency.id) {
                      <div class="loading-state"><span class="spinner"></span>Chargement des véhicules…</div>
                    } @else if (!agencyVehicles.length) {
                      <p class="muted">Aucun véhicule n’est enregistré dans cette agence.</p>
                    } @else {
                      <ul>
                        @for (vehicle of agencyVehicles; track vehicle.id) {
                          <li><strong>{{ vehicle.marque }} {{ vehicle.modele }}</strong> — {{ vehicle.immatriculation }} · {{ vehicle.prixJournalier | currency:'TND':'symbol':'1.3-3':'fr-TN' }}/jour</li>
                        }
                      </ul>
                    }
                  </div>
                }
              </article>
            }
          </div>
        }
    </section>
  `,
})
export class AgencyManagementPageComponent implements OnInit {
  private readonly api = inject(ApiService);
  private readonly notifications = inject(NotificationService);
  private readonly cdr = inject(ChangeDetectorRef);

  agencies: Agency[] = [];
  loading = true;
  expandedAgencyId: number | null = null;
  vehicleLoadingId: number | null = null;
  deletingAgencyId: number | null = null;
  agencyVehicles: Vehicle[] = [];

  ngOnInit(): void {
    this.loadAgencies();
  }

  loadAgencies(): void {
    this.loading = true;
    this.api.agencies().subscribe({
      next: (agencies) => {
        this.agencies = agencies;
        this.loading = false;
        this.cdr.markForCheck();
      },
      error: () => {
        this.loading = false;
        this.notifications.show('Impossible de charger les agences.', 'error');
        this.cdr.markForCheck();
      },
    });
  }

  toggleVehicles(agency: Agency): void {
    if (this.expandedAgencyId === agency.id) {
      this.expandedAgencyId = null;
      this.agencyVehicles = [];
      return;
    }
    this.expandedAgencyId = agency.id;
    this.agencyVehicles = [];
    this.vehicleLoadingId = agency.id;
    this.api.vehicles().subscribe({
      next: (vehicles) => {
        if (this.expandedAgencyId === agency.id) {
          this.agencyVehicles = vehicles.filter((vehicle) => vehicle.agenceId === agency.id);
        }
        this.vehicleLoadingId = null;
        this.cdr.markForCheck();
      },
      error: (error: { error?: { message?: string } }) => {
        this.vehicleLoadingId = null;
        this.notifications.show(error.error?.message ?? 'Impossible de charger les véhicules de cette agence.', 'error');
        this.cdr.markForCheck();
      },
    });
  }

  removeAgency(agency: Agency): void {
    if (!window.confirm(`Supprimer l’agence « ${agency.nom} » ?`)) return;
    this.deletingAgencyId = agency.id;
    this.api.deleteAgency(agency.id).subscribe({
      next: () => {
        this.agencies = this.agencies.filter((item) => item.id !== agency.id);
        if (this.expandedAgencyId === agency.id) {
          this.expandedAgencyId = null;
          this.agencyVehicles = [];
        }
        this.deletingAgencyId = null;
        this.notifications.show('L’agence a été supprimée.', 'success');
        this.cdr.markForCheck();
      },
      error: (error: { error?: { message?: string } }) => {
        this.deletingAgencyId = null;
        this.notifications.show(error.error?.message ?? 'Impossible de supprimer cette agence.', 'error');
        this.cdr.markForCheck();
      },
    });
  }

}
