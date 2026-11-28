import { ChangeDetectorRef, Component, OnInit, inject } from '@angular/core';
import { CurrencyPipe } from '@angular/common';
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { ApiService } from '../core/api.service';
import { AuthSessionService } from '../core/auth-session.service';
import { Agency, AvailableVehicle, Vehicle } from '../core/models';
import { NotificationService } from '../core/notification.service';
import { dateRangeMessage, futureStartDateValidator, rentalPeriodValidator } from '../core/date-validators';

const localDate = (date: Date): string => {
  const offset = date.getTimezoneOffset() * 60_000;
  return new Date(date.getTime() - offset).toISOString().slice(0, 10);
};

@Component({
  selector: 'app-search-page',
  standalone: true,
  imports: [CurrencyPipe, ReactiveFormsModule, RouterLink],
  template: `
    <div class="page-heading">
      <div>
        <div class="eyebrow">VOTRE PROCHAIN DÉPART</div>
        <h1>Trouvez votre véhicule</h1>
        <p class="muted">Les disponibilités et le tarif sont calculés pour vos dates.</p>
      </div>
      <div class="heading-mark"><span>01</span><small>RECHERCHE</small></div>
    </div>

    <section class="search-panel panel">
      <form [formGroup]="form" (ngSubmit)="search()" class="search-form">
        <label>Agence de départ
          <select formControlName="agenceId">
            <option [ngValue]="null" disabled>Choisir une agence</option>
            @for (agency of agencies; track agency.id) {
              <option [ngValue]="agency.id">{{ agency.nom }}</option>
            }
          </select>
        </label>
        <label>Départ
          <input type="date" formControlName="debut" [min]="today">
        </label>
        <label>Retour
          <input type="date" formControlName="fin" [min]="form.controls.debut.value || today">
        </label>
        <label>Catégorie
          <select formControlName="categorie">
            <option value="">Toutes les catégories</option>
            @for (category of categories; track category) {
              <option [value]="category">{{ category }}</option>
            }
          </select>
        </label>
        <button class="button button-primary search-button" type="submit"
                [disabled]="loading || form.invalid">
          {{ loading ? 'Recherche…' : 'Rechercher' }} <span>→</span>
        </button>
      </form>
      @if (periodError()) { <p class="field-error form-error">{{ periodError() }}</p> }
    </section>

    @if (searched) {
      <div class="results-header">
        <div><h2>Véhicules disponibles</h2><p class="muted">{{ filteredVehicles.length }} résultat(s)</p></div>
        <label class="sort-control">Trier par
          <select [value]="sort" (change)="setSort($event)">
            <option value="price-asc">Prix croissant</option>
            <option value="price-desc">Prix décroissant</option>
            <option value="seats">Nombre de places</option>
          </select>
        </label>
      </div>

      @if (!loading && filteredVehicles.length === 0) {
        <div class="empty-state panel"><span class="empty-icon">⌕</span><h3>Aucun véhicule disponible</h3><p>Modifiez les dates ou choisissez une autre catégorie.</p></div>
      }

      <div class="vehicle-grid">
        @for (vehicle of filteredVehicles; track vehicle.vehiculeId) {
          <article class="vehicle-card panel">
            <div class="vehicle-visual"><span class="car-silhouette">▰</span><span class="availability">DISPONIBLE</span><span class="vehicle-id">#{{ vehicle.vehiculeId }}</span></div>
            <div class="vehicle-info">
              <div class="vehicle-title"><div><div class="eyebrow">{{ vehicle.categorie || 'VÉHICULE' }}</div><h3>{{ vehicle.marque }} {{ vehicle.modele }}</h3></div><span class="fuel-tag">{{ vehicle.carburant || '—' }}</span></div>
              <div class="vehicle-specs"><span>◉ {{ vehicle.nombrePlaces || '—' }} places</span><span>⌁ {{ vehicle.categorie || 'Catégorie standard' }}</span></div>
              <div class="vehicle-price"><div><strong>{{ vehicle.prixEstime | currency:'TND':'symbol':'1.3-3':'fr-TN' }}</strong><small>prix total estimé</small></div>
                @if (canBook) {
                  <a class="button button-dark" [routerLink]="['/reservation']" [queryParams]="bookingParams(vehicle)">Choisir <span>→</span></a>
                } @else {
                  <span class="muted small">Réservation réservée aux comptes client</span>
                }
              </div>
            </div>
          </article>
        }
      </div>
    } @else {
      @if (canBook) {
        <div class="results-header"><div><h2>Notre parc automobile</h2><p class="muted">{{ catalogVehicles.length }} véhicule(s) enregistré(s). Lancez une recherche pour voir ceux disponibles à vos dates.</p></div></div>
        @if (catalogLoading) { <div class="loading-state"><span class="spinner"></span>Chargement des véhicules…</div> }
        @else if (!catalogVehicles.length) { <div class="empty-state panel"><h3>Aucun véhicule enregistré</h3><p>Les véhicules disponibles apparaîtront ici.</p></div> }
        @else {
          <div class="vehicle-grid">
            @for (vehicle of catalogVehicles; track vehicle.id) {
              <article class="vehicle-card panel">
                <div class="vehicle-visual"><span class="car-silhouette">▰</span><span class="availability">AU CATALOGUE</span><span class="vehicle-id">#{{ vehicle.id }}</span></div>
                <div class="vehicle-info"><div class="vehicle-title"><div><div class="eyebrow">{{ vehicle.categorieNom || (vehicle.categorieId ? 'CATÉGORIE ' + vehicle.categorieId : 'VÉHICULE') }}</div><h3>{{ vehicle.marque }} {{ vehicle.modele }}</h3></div><span class="fuel-tag">{{ vehicle.carburant || '—' }}</span></div>
                  <div class="vehicle-specs"><span>◉ {{ vehicle.nombrePlaces || '—' }} places</span><span>{{ vehicle.annee || 'Année —' }}</span></div>
                  <div class="vehicle-price"><div><strong>{{ vehicle.prixJournalier | currency:'TND':'symbol':'1.3-3':'fr-TN' }}</strong><small>par jour</small></div><span class="muted small">Choisissez vos dates puis recherchez</span></div>
                </div>
              </article>
            }
          </div>
        }
      } @else {
        <section class="search-intro"><div class="intro-number">01<span>/03</span></div><div><h2>Le bon véhicule, au bon moment.</h2><p>Comparez les véhicules réellement libres et visualisez le prix total avant de réserver.</p></div><div class="intro-stats"><span>24/7</span><small>RÉSERVATION EN LIGNE</small></div></section>
      }
    }
  `,
})
export class SearchPageComponent implements OnInit {
  private readonly api = inject(ApiService);
  private readonly notifications = inject(NotificationService);
  private readonly cdr = inject(ChangeDetectorRef);
  readonly session = inject(AuthSessionService);

  readonly today = localDate(new Date());
  readonly form = new FormGroup({
    agenceId: new FormControl<number | null>(null, Validators.required),
    debut: new FormControl(localDate(new Date(Date.now() + 86_400_000)), { nonNullable: true, validators: [Validators.required] }),
    fin: new FormControl(localDate(new Date(Date.now() + 2 * 86_400_000)), { nonNullable: true, validators: [Validators.required] }),
    categorie: new FormControl('', { nonNullable: true }),
  }, { validators: [rentalPeriodValidator, futureStartDateValidator] });

  agencies: Agency[] = [];
  vehicles: AvailableVehicle[] = [];
  catalogVehicles: Vehicle[] = [];
  catalogLoading = false;
  categories: string[] = [];
  loading = false;
  searched = false;
  sort = 'price-asc';

  get canBook(): boolean {
    const profile = this.session.profile();
    return profile?.roles.includes('CLIENT') === true && profile.clientId !== null;
  }

  ngOnInit(): void {
    if (this.canBook) {
      this.catalogLoading = true;
      this.api.vehicleCatalog().subscribe({
        next: (vehicles) => { this.catalogVehicles = vehicles; this.catalogLoading = false; this.cdr.markForCheck(); },
        error: () => { this.catalogLoading = false; this.notifications.show('Impossible de charger le catalogue des véhicules.', 'error'); this.cdr.markForCheck(); },
      });
    }
    this.api.agencies().subscribe({
      next: (agencies) => {
        const agentAgencyId = this.session.profile()?.agentAgencyId;
        this.agencies = agentAgencyId
          ? agencies.filter((agency) => agency.id === agentAgencyId)
          : agencies;
        if (this.agencies.length && this.form.controls.agenceId.value === null) {
          this.form.controls.agenceId.setValue(this.agencies[0].id);
        }
        this.cdr.markForCheck();
      },
      error: () => this.notifications.show('Impossible de charger les agences.', 'error'),
    });
    this.api.categories().subscribe({
      next: (categories) => { this.categories = categories.map((category) => category.nom); this.cdr.markForCheck(); },
      error: () => this.notifications.show('Impossible de charger les catégories.', 'error'),
    });
  }

  get filteredVehicles(): AvailableVehicle[] {
    const results = [...this.vehicles];
    if (this.sort === 'price-desc') {
      return results.sort((a, b) => b.prixEstime - a.prixEstime);
    }
    if (this.sort === 'seats') {
      return results.sort((a, b) => (b.nombrePlaces ?? 0) - (a.nombrePlaces ?? 0));
    }
    return results.sort((a, b) => a.prixEstime - b.prixEstime);
  }

  periodError(): string | null {
    return this.form.touched ? dateRangeMessage(this.form) : null;
  }

  setSort(event: Event): void {
    this.sort = (event.target as HTMLSelectElement).value;
  }

  search(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    const { agenceId, debut, fin, categorie } = this.form.getRawValue();
    if (agenceId === null) {
      return;
    }
    this.loading = true;
    this.searched = true;
    this.api.searchVehicles(agenceId, debut, fin, categorie || undefined).subscribe({
      next: (vehicles) => {
        this.vehicles = vehicles;
        if (!this.categories.length) {
          this.categories = [...new Set(vehicles.map((vehicle) => vehicle.categorie).filter((value): value is string => !!value))];
        }
        this.loading = false;
        this.cdr.markForCheck();
      },
      error: () => {
        this.loading = false;
        this.notifications.show('La recherche a échoué. Vérifiez la connexion au serveur.', 'error');
        this.cdr.markForCheck();
      },
    });
  }

  bookingParams(vehicle: AvailableVehicle): Record<string, string | number> {
    const { agenceId, debut, fin } = this.form.getRawValue();
    return {
      vehiculeId: vehicle.vehiculeId,
      agenceId: agenceId ?? 0,
      debut,
      fin,
      marque: vehicle.marque,
      modele: vehicle.modele,
      categorie: vehicle.categorie ?? '',
      prixEstime: vehicle.prixEstime,
    };
  }
}
