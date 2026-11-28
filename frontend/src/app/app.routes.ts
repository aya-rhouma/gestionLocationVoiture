import { Routes } from '@angular/router';
import { authGuard, guestGuard } from './core/guards';
import { AuthPageComponent } from './pages/auth-page.component';
import { AppShellComponent } from './pages/app-shell.component';
import { SearchPageComponent } from './pages/search-page.component';
import { BookingPageComponent } from './pages/booking-page.component';
import { ReservationsPageComponent } from './pages/reservations-page.component';
import { OperationsPageComponent } from './pages/operations-page.component';
import { FleetPageComponent } from './pages/fleet-page.component';
import { StatisticsPageComponent } from './pages/statistics-page.component';
import { RoleRequestsPageComponent } from './pages/role-requests-page.component';
import { AgencyManagementPageComponent } from './pages/agency-management-page.component';
import { VehicleCreatePageComponent } from './pages/vehicle-create-page.component';
import { HomePageComponent } from './pages/home-page.component';
import { MyVehiclesPageComponent } from './pages/my-vehicles-page.component';
import { MyAgencyPageComponent } from './pages/my-agency-page.component';
import { AccountPageComponent } from './pages/account-page.component';

export const routes: Routes = [
  { path: '', pathMatch: 'full', component: HomePageComponent },
  { path: 'accueil', component: HomePageComponent },
  { path: 'connexion', component: AuthPageComponent, canActivate: [guestGuard], data: { mode: 'login' } },
  { path: 'inscription', component: AuthPageComponent, canActivate: [guestGuard], data: { mode: 'register' } },
  {
    path: '',
    component: AppShellComponent,
    canActivateChild: [authGuard],
    children: [
      { path: '', pathMatch: 'full', redirectTo: 'vehicules' },
      { path: 'vehicules', component: SearchPageComponent },
      { path: 'vehicules/ajouter', component: VehicleCreatePageComponent, data: { roles: ['AGENT', 'GESTIONNAIRE_FLOTTE'], excludedRoles: ['ADMIN'] } },
      { path: 'mes-vehicules', component: MyVehiclesPageComponent, data: { roles: ['AGENT'] } },
      { path: 'mon-agence', component: MyAgencyPageComponent, data: { roles: ['AGENT'] } },
      { path: 'mon-compte', component: AccountPageComponent },
      { path: 'reservation', component: BookingPageComponent, data: { roles: ['CLIENT'] } },
      { path: 'mes-reservations', component: ReservationsPageComponent, data: { roles: ['CLIENT'] } },
      { path: 'operations', component: OperationsPageComponent, data: { roles: ['AGENT', 'ADMIN'] } },
      { path: 'planning', component: FleetPageComponent, data: { roles: ['AGENT', 'ADMIN', 'GESTIONNAIRE_FLOTTE'] } },
      { path: 'statistiques', component: StatisticsPageComponent, data: { roles: ['ADMIN', 'GESTIONNAIRE_FLOTTE'] } },
      { path: 'admin/demandes', component: RoleRequestsPageComponent, data: { roles: ['ADMIN'] } },
      { path: 'admin/agences', component: AgencyManagementPageComponent, data: { roles: ['ADMIN'] } },
    ],
  },
  { path: '**', redirectTo: 'vehicules' },
];
