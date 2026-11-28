import { ChangeDetectorRef, Component, OnInit, inject } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { HttpErrorResponse } from '@angular/common/http';
import { ApiService } from '../core/api.service';
import { Vehicle } from '../core/models';
import { NotificationService } from '../core/notification.service';

@Component({
  selector: 'app-my-vehicles-page',
  standalone: true,
  imports: [FormsModule, RouterLink],
  template: `
    <div class="page-heading"><div><div class="eyebrow">PARC DE MON AGENCE</div><h1>Mes véhicules</h1><p class="muted">Modifiez les informations des véhicules rattachés à votre agence.</p></div><a class="button button-primary" routerLink="/vehicules/ajouter">Ajouter un véhicule</a></div>
    @if (loading) { <div class="loading-state"><span class="spinner"></span>Chargement de vos véhicules…</div> }
    @else if (!vehicles.length) { <div class="empty-state panel"><h3>Aucun véhicule</h3><p>Ajoutez le premier véhicule de votre agence.</p></div> }
    @else {
      <section class="panel" style="overflow:auto;padding:12px">
        <table class="data-table"><thead><tr><th>Marque / modèle</th><th>Immatriculation</th><th>Année</th><th>Boîte</th><th>Carburant</th><th>Places</th><th>Km</th><th>Prix / jour</th><th>Actions</th></tr></thead>
          <tbody>@for (vehicle of vehicles; track vehicle.id) {
            <tr>
              <td><input aria-label="Marque" [(ngModel)]="vehicle.marque" [ngModelOptions]="{standalone:true}"><input aria-label="Modèle" [(ngModel)]="vehicle.modele" [ngModelOptions]="{standalone:true}"></td>
              <td><input aria-label="Immatriculation" [(ngModel)]="vehicle.immatriculation" [ngModelOptions]="{standalone:true}"></td>
              <td><input aria-label="Année" type="number" [ngModel]="vehicle.annee" (ngModelChange)="vehicle.annee = $event ? +$event : null" [ngModelOptions]="{standalone:true}"></td>
              <td><select aria-label="Boîte de vitesse" [(ngModel)]="vehicle.boiteVitesse" [ngModelOptions]="{standalone:true}"><option>MANUELLE</option><option>AUTOMATIQUE</option></select></td>
              <td><select aria-label="Carburant" [(ngModel)]="vehicle.carburant" [ngModelOptions]="{standalone:true}"><option>ESSENCE</option><option>DIESEL</option><option>HYBRIDE</option><option>ELECTRIQUE</option><option>GPL</option></select></td>
              <td><input aria-label="Nombre de places" type="number" [(ngModel)]="vehicle.nombrePlaces" [ngModelOptions]="{standalone:true}"></td>
              <td><input aria-label="Kilométrage" type="number" [(ngModel)]="vehicle.kilometrage" [ngModelOptions]="{standalone:true}"></td>
              <td><input aria-label="Prix journalier" type="number" step="0.001" [(ngModel)]="vehicle.prixJournalier" [ngModelOptions]="{standalone:true}"></td>
              <td class="table-actions"><button class="button button-primary" type="button" [disabled]="busyId === vehicle.id" (click)="save(vehicle)">{{ busyId === vehicle.id ? '…' : 'Enregistrer' }}</button><button class="button button-outline" type="button" [disabled]="busyId === vehicle.id" (click)="remove(vehicle)">Supprimer</button></td>
            </tr>
          }</tbody>
        </table>
      </section>
    }
  `,
})
export class MyVehiclesPageComponent implements OnInit {
  private readonly api = inject(ApiService);
  private readonly notifications = inject(NotificationService);
  private readonly cdr = inject(ChangeDetectorRef);
  vehicles: Vehicle[] = [];
  loading = true;
  busyId: number | null = null;

  ngOnInit(): void { this.reload(); }

  reload(): void {
    this.loading = true;
    this.api.vehicles().subscribe({
      next: (vehicles) => { this.vehicles = vehicles; this.loading = false; this.cdr.markForCheck(); },
      error: () => { this.loading = false; this.notifications.show('Impossible de charger les véhicules de votre agence.', 'error'); this.cdr.markForCheck(); },
    });
  }

  save(vehicle: Vehicle): void {
    this.busyId = vehicle.id;
    this.api.updateVehicle(vehicle.id, {
      marque: vehicle.marque.trim(), modele: vehicle.modele.trim(), annee: vehicle.annee ?? new Date().getFullYear(),
      boiteVitesse: vehicle.boiteVitesse, immatriculation: vehicle.immatriculation.trim(),
      prixJournalier: Number(vehicle.prixJournalier), categorieId: vehicle.categorieId,
      agenceId: vehicle.agenceId, carburant: vehicle.carburant, nombrePlaces: Number(vehicle.nombrePlaces),
      kilometrage: Number(vehicle.kilometrage),
    }).subscribe({
      next: (updated) => { this.vehicles = this.vehicles.map((item) => item.id === updated.id ? updated : item); this.busyId = null; this.notifications.show('Véhicule mis à jour.', 'success'); this.cdr.markForCheck(); },
      error: (error: HttpErrorResponse) => { this.busyId = null; this.notifications.show(error.error?.message ?? 'La modification du véhicule a échoué.', 'error'); this.cdr.markForCheck(); },
    });
  }

  remove(vehicle: Vehicle): void {
    if (!window.confirm(`Supprimer ${vehicle.marque} ${vehicle.modele} ?`)) return;
    this.busyId = vehicle.id;
    this.api.deleteVehicle(vehicle.id).subscribe({
      next: () => { this.vehicles = this.vehicles.filter((item) => item.id !== vehicle.id); this.busyId = null; this.notifications.show('Véhicule supprimé.', 'success'); this.cdr.markForCheck(); },
      error: (error: HttpErrorResponse) => { this.busyId = null; this.notifications.show(error.error?.message ?? 'La suppression a échoué.', 'error'); this.cdr.markForCheck(); },
    });
  }
}
