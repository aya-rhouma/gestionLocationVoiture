import { ChangeDetectorRef, Component, OnInit, inject } from '@angular/core';
import { FormControl, ReactiveFormsModule } from '@angular/forms';
import { Agency, RoleRequest } from '../core/models';
import { ApiService } from '../core/api.service';
import { AuthService } from '../core/auth.service';
import { NotificationService } from '../core/notification.service';

@Component({
  selector: 'app-role-requests-page',
  standalone: true,
  imports: [ReactiveFormsModule],
  template: `
    <div class="page-heading">
      <div>
        <div class="eyebrow">ADMINISTRATION</div>
        <h1>Demandes de rôle</h1>
        <p class="muted">Examinez les demandes d’accès Agent et Gestionnaire de flotte.</p>
      </div>
      <button class="button button-outline" type="button" (click)="reload()" [disabled]="loading">
        Actualiser ↻
      </button>
    </div>

    <div class="request-summary panel">
      <span class="request-summary-icon">!</span>
      <div>
        <strong>{{ requests.length }} demande{{ requests.length === 1 ? '' : 's' }} en attente</strong>
        <p>Un compte Agent doit être rattaché à une agence avant validation.</p>
      </div>
    </div>

    @if (loading) {
      <div class="loading-state"><span class="spinner"></span>Chargement des demandes…</div>
    } @else if (errorMessage) {
      <div class="notice notice-error">{{ errorMessage }} <button type="button" class="text-link" (click)="reload()">Réessayer</button></div>
    } @else if (!requests.length) {
      <div class="empty-state panel">
        <span class="empty-icon">✓</span>
        <h3>Aucune demande en attente</h3>
        <p>Les nouvelles demandes de rôle apparaîtront ici.</p>
      </div>
    } @else {
      <div class="role-request-list">
        @for (request of requests; track request.utilisateurId) {
          <article class="role-request-card panel">
            <div class="role-request-header">
              <div>
                <div class="eyebrow">COMPTE #{{ request.utilisateurId }}</div>
                <h2>{{ request.email }}</h2>
              </div>
              <span class="role-request-badge">{{ roleLabel(request.roleDemande) }}</span>
            </div>
            <p class="role-request-note">
              Demande d’accès <strong>{{ roleLabel(request.roleDemande) }}</strong>
            </p>
            @if (request.roleDemande === 'AGENT' && request.agenceNom) {
              <div class="agency-list-item">
                <div><strong>{{ request.agenceNom }}</strong><small>{{ request.agenceVille }} · {{ request.agenceAdresse }}</small>
                  <small>{{ request.agenceEmail }}{{ request.agenceTelephone ? ' · ' + request.agenceTelephone : '' }}</small></div>
              </div>
            }
            <div class="role-request-actions">
              @if (request.roleDemande === 'AGENT') {
                <label>
                  Agence d’affectation
                  <select [formControl]="agencyControl(request.utilisateurId)">
                    @if (request.agenceNom) { <option [ngValue]="null">Créer l’agence proposée</option> }
                    @else { <option [ngValue]="null" disabled>Choisir une agence</option> }
                    @for (agency of agencies; track agency.id) {
                      <option [ngValue]="agency.id">{{ agency.nom }}</option>
                    }
                  </select>
                </label>
              }
              <button
                class="button button-primary"
                type="button"
                (click)="approve(request)"
                [disabled]="actionId === request.utilisateurId || (request.roleDemande === 'AGENT' && !agencyControl(request.utilisateurId).value && !request.agenceNom)">
                {{ actionId === request.utilisateurId ? 'Validation…' : 'Approuver la demande' }}
              </button>
            </div>
          </article>
        }
      </div>
    }
  `,
})
export class RoleRequestsPageComponent implements OnInit {
  private readonly api = inject(ApiService);
  private readonly auth = inject(AuthService);
  private readonly notifications = inject(NotificationService);
  private readonly cdr = inject(ChangeDetectorRef);

  requests: RoleRequest[] = [];
  agencies: Agency[] = [];
  loading = true;
  errorMessage = '';
  actionId: number | null = null;
  private readonly agencyControls = new Map<number, FormControl<number | null>>();

  ngOnInit(): void {
    this.reload();
  }

  agencyControl(userId: number, requestedAgencyId: number | null = null): FormControl<number | null> {
    let control = this.agencyControls.get(userId);
    if (!control) {
      const request = this.requests.find((item) => item.utilisateurId === userId);
      const hasAgencyProposal = !!request?.agenceNom;
      control = new FormControl<number | null>(requestedAgencyId ?? (hasAgencyProposal ? null : this.agencies[0]?.id ?? null));
      this.agencyControls.set(userId, control);
    }
    return control;
  }

  roleLabel(role: RoleRequest['roleDemande']): string {
    if (role === 'AGENT') return 'Agent';
    if (role === 'GESTIONNAIRE_FLOTTE') return 'Gestionnaire de flotte';
    return role;
  }

  reload(): void {
    this.loading = true;
    this.errorMessage = '';
    this.auth.roleRequests().subscribe({
      next: (requests) => {
        this.requests = requests;
        this.loading = false;
        for (const request of requests) {
          this.agencyControl(request.utilisateurId, request.agenceDemandeeId);
        }
        this.cdr.markForCheck();
      },
      error: () => {
        this.loading = false;
        this.errorMessage = 'Impossible de charger les demandes de rôle. Vérifiez la connexion à l’API et votre session administrateur.';
        this.notifications.show(this.errorMessage, 'error');
        this.cdr.markForCheck();
      },
    });
    this.api.agencies().subscribe({
      next: (agencies) => {
        this.agencies = agencies;
        for (const request of this.requests) {
          const control = this.agencyControl(request.utilisateurId, request.agenceDemandeeId);
          if (agencies.length && !agencies.some((agency) => agency.id === control.value)) {
            const requestedAgencyExists = agencies.some((agency) => agency.id === request.agenceDemandeeId);
            control.setValue(requestedAgencyExists ? request.agenceDemandeeId : request.agenceNom ? null : agencies[0].id);
          }
        }
        this.cdr.markForCheck();
      },
      error: () => this.notifications.show('Demandes chargées, mais la liste des agences est indisponible.', 'error'),
    });
  }

  approve(request: RoleRequest): void {
    const agencyId = request.roleDemande === 'AGENT'
      ? this.agencyControl(request.utilisateurId).value
      : undefined;
    if (request.roleDemande === 'AGENT' && agencyId === null && !request.agenceNom) {
      this.notifications.show('Choisissez une agence pour valider cette demande Agent.', 'error');
      return;
    }

    this.actionId = request.utilisateurId;
    this.auth.approveRoleRequest(request.utilisateurId, agencyId ?? undefined).subscribe({
      next: () => {
        this.requests = this.requests.filter((item) => item.utilisateurId !== request.utilisateurId);
        this.actionId = null;
        this.notifications.show(`Demande ${this.roleLabel(request.roleDemande)} approuvée.`, 'success');
        this.cdr.markForCheck();
      },
      error: () => {
        this.actionId = null;
        this.notifications.show('Impossible d’approuver cette demande.', 'error');
        this.cdr.markForCheck();
      },
    });
  }
}
