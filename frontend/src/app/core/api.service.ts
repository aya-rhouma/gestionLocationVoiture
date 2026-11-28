import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import {
  Agency,
  AvailableVehicle,
  VehicleCategory,
  Maintenance,
  RentalOption,
  Reservation,
  ReservationPage,
  ReservationSimulation,
  Statistics,
  Vehicle,
} from './models';

const API_URL = 'http://localhost:8081';

@Injectable({ providedIn: 'root' })
export class ApiService {
  private readonly http = inject(HttpClient);

  agencies(): Observable<Agency[]> {
    return this.http.get<Agency[]>(`${API_URL}/api/v1/agences`);
  }

  createAgency(request: Omit<Agency, 'id' | 'proprietaireNom'>): Observable<Agency> {
    return this.http.post<Agency>(`${API_URL}/api/v1/agences`, request);
  }

  deleteAgency(id: number): Observable<void> {
    return this.http.delete<void>(`${API_URL}/api/v1/agences/${id}`);
  }

  categories(): Observable<VehicleCategory[]> {
    return this.http.get<VehicleCategory[]>(`${API_URL}/api/v1/categories`);
  }

  options(): Observable<RentalOption[]> {
    return this.http.get<RentalOption[]>(`${API_URL}/api/v1/options`);
  }

  vehicles(): Observable<Vehicle[]> {
    return this.http.get<Vehicle[]>(`${API_URL}/api/v1/vehicules`);
  }

  vehicleCatalog(): Observable<Vehicle[]> {
    return this.http.get<Vehicle[]>(`${API_URL}/api/v1/vehicules/catalogue`);
  }

  updateVehicle(id: number, request: {
    marque: string; modele: string; annee: number; boiteVitesse: string; immatriculation: string;
    prixJournalier: number; categorieId: number | null; categorieNom?: string; agenceId?: number | null;
    carburant: string | null; nombrePlaces: number; kilometrage: number;
  }): Observable<Vehicle> {
    return this.http.put<Vehicle>(`${API_URL}/api/v1/vehicules/${id}`, request);
  }

  deleteVehicle(id: number): Observable<void> {
    return this.http.delete<void>(`${API_URL}/api/v1/vehicules/${id}`);
  }

  myAgency(): Observable<Agency> {
    return this.http.get<Agency>(`${API_URL}/api/v1/agences/ma`);
  }

  updateMyAgency(request: Omit<Agency, 'id' | 'fraisTransfert' | 'proprietaireNom'>): Observable<Agency> {
    return this.http.put<Agency>(`${API_URL}/api/v1/agences/ma`, { ...request, fraisTransfert: 0 });
  }

  createVehicle(request: {
    marque: string; modele: string; annee: number; boiteVitesse: string; immatriculation: string;
    prixJournalier: number; categorieNom: string; agenceId?: number; carburant: string;
    nombrePlaces: number; kilometrage: number;
  }): Observable<Vehicle> {
    return this.http.post<Vehicle>(`${API_URL}/api/v1/vehicules`, request);
  }

  searchVehicles(agencyId: number, debut: string, fin: string, categorie?: string): Observable<AvailableVehicle[]> {
    let params = new HttpParams()
      .set('agenceId', agencyId)
      .set('debut', debut)
      .set('fin', fin);
    if (categorie) {
      params = params.set('categorie', categorie);
    }
    return this.http.get<AvailableVehicle[]>(`${API_URL}/api/v1/vehicules/disponibles`, { params });
  }

  simulateReservation(request: {
    vehiculeId: number;
    dateDebut: string;
    dateFin: string;
    optionIds: number[];
  }): Observable<ReservationSimulation> {
    return this.http.post<ReservationSimulation>(`${API_URL}/api/v1/reservations/simulation`, request);
  }

  createReservation(request: {
    clientId: number;
    vehiculeId: number;
    agenceDepartId: number;
    agenceRetourId: number;
    dateDebut: string;
    dateFin: string;
    optionIds: number[];
  }): Observable<Reservation> {
    return this.http.post<Reservation>(`${API_URL}/api/v1/reservations`, request);
  }

  confirmReservation(id: number, montantPaye: number, modePaiement = 'VIREMENT'): Observable<Reservation> {
    const params = new HttpParams().set('montantPaye', montantPaye).set('modePaiement', modePaiement);
    return this.http.post<Reservation>(`${API_URL}/api/v1/reservations/${id}/confirmation`, null, { params });
  }

  reservations(debut?: string, fin?: string): Observable<ReservationPage> {
    let params = new HttpParams().set('page', 0).set('size', 500).set('sort', 'dateDebut,asc');
    if (debut) {
      params = params.set('du', debut);
    }
    if (fin) {
      params = params.set('au', fin);
    }
    return this.http.get<ReservationPage>(`${API_URL}/api/v1/reservations`, { params });
  }

  cancellationRefund(id: number): Observable<number> {
    return this.http.get<number>(`${API_URL}/api/v1/reservations/${id}/remboursement`);
  }

  cancelReservation(id: number): Observable<number> {
    return this.http.patch<number>(`${API_URL}/api/v1/reservations/${id}/annulation`, null);
  }

  startRental(id: number, fuelLevel: number): Observable<Reservation> {
    const params = new HttpParams().set('niveauCarburantDepart', fuelLevel);
    return this.http.post<Reservation>(`${API_URL}/api/v1/reservations/${id}/depart`, null, { params });
  }

  returnRental(id: number, mileage: number, fuelLevel: number, agencyId: number): Observable<number> {
    const params = new HttpParams()
      .set('kilometrage', mileage)
      .set('niveauCarburantRetour', fuelLevel)
      .set('agenceRetourId', agencyId);
    return this.http.post<number>(`${API_URL}/api/v1/reservations/${id}/retour`, null, { params });
  }

  downloadContract(reservationId: number): Observable<Blob> {
    return this.http.get(`${API_URL}/api/v1/contrats/reservations/${reservationId}/document`, {
      responseType: 'blob',
    });
  }

  maintenances(): Observable<Maintenance[]> {
    return this.http.get<Maintenance[]>(`${API_URL}/api/v1/maintenances`);
  }

  statistics(): Observable<Statistics> {
    return this.http.get<Statistics>(`${API_URL}/api/v1/dashboard/statistiques`);
  }
}
