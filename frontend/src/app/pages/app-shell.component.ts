import { Component, computed, inject } from '@angular/core';
import { Router, RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { AuthService } from '../core/auth.service';
import { AuthSessionService } from '../core/auth-session.service';
import { NotificationService } from '../core/notification.service';

interface MenuLink {
  label: string;
  path: string;
  roles: string[];
}

@Component({
  selector: 'app-shell',
  standalone: true,
  imports: [RouterLink, RouterLinkActive, RouterOutlet],
  template: `
    <div class="workspace">
      <aside class="sidebar">
        <a class="brand" routerLink="/vehicules" aria-label="Accueil Location auto">
          <span class="brand-mark">L</span>
          <span>LOCA<span class="brand-light">TION</span><small>FLOTTE & RÉSERVATIONS</small></span>
        </a>
        <div class="nav-caption">ESPACE DE TRAVAIL</div>
        <nav class="main-nav" aria-label="Navigation principale">
          @for (link of visibleLinks(); track link.path) {
            <a [routerLink]="link.path" routerLinkActive="active">
              <span class="nav-dot"></span>{{ link.label }}
            </a>
          }
        </nav>
        <div class="sidebar-bottom">
          <div class="secure-note"><span class="secure-icon">✓</span><span>Connexion sécurisée<br><small>Session protégée</small></span></div>
          <button type="button" class="logout-button" (click)="logout()">Déconnexion <span>↗</span></button>
        </div>
      </aside>
      <main class="main-area">
        <header class="topbar">
          <span class="eyebrow">GESTION DE LOCATION</span>
          <div class="user-chip">
            <span class="avatar">{{ initials() }}</span>
            <span><strong>{{ session.profile()?.email }}</strong><small>{{ roleLabel() }}</small></span>
          </div>
        </header>
        <section class="page-content"><router-outlet /></section>
      </main>
    </div>
  `,
})
export class AppShellComponent {
  readonly session = inject(AuthSessionService);
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);
  private readonly notifications = inject(NotificationService);

  private readonly links: MenuLink[] = [
    { label: 'Trouver un véhicule', path: '/vehicules', roles: ['CLIENT', 'ADMIN', 'GESTIONNAIRE_FLOTTE'] },
    { label: 'Ajouter un véhicule', path: '/vehicules/ajouter', roles: ['AGENT', 'GESTIONNAIRE_FLOTTE'] },
    { label: 'Mes véhicules', path: '/mes-vehicules', roles: ['AGENT'] },
    { label: 'Mon agence', path: '/mon-agence', roles: ['AGENT'] },
    { label: 'Mes réservations', path: '/mes-reservations', roles: ['CLIENT'] },
    { label: 'Opérations du jour', path: '/operations', roles: ['AGENT', 'ADMIN'] },
    { label: 'Planning de flotte', path: '/planning', roles: ['AGENT', 'ADMIN', 'GESTIONNAIRE_FLOTTE'] },
    { label: 'Statistiques', path: '/statistiques', roles: ['ADMIN', 'GESTIONNAIRE_FLOTTE'] },
    { label: 'Demandes de rôle', path: '/admin/demandes', roles: ['ADMIN'] },
    { label: 'Gestion des agences', path: '/admin/agences', roles: ['ADMIN'] },
    { label: 'Mon compte', path: '/mon-compte', roles: ['ALL'] },
  ];

  readonly visibleLinks = computed(() => {
    const roles = this.session.profile()?.roles ?? [];
    return this.links.filter((link) => (link.roles.includes('ALL') || link.roles.some((role) => roles.includes(role)))
      && (link.path !== '/vehicules/ajouter' || !roles.includes('ADMIN')));
  });

  initials(): string {
    return (this.session.profile()?.email ?? 'U').slice(0, 1).toUpperCase();
  }

  roleLabel(): string {
    const profile = this.session.profile();
    const roles = (profile?.roles ?? []).map((role) => role.replaceAll('_', ' '));
    if (profile?.roleDemande) {
      roles.push(`DEMANDE ${profile.roleDemande.replaceAll('_', ' ')} EN ATTENTE`);
    }
    return roles.join(' · ');
  }

  logout(): void {
    this.auth.logout().subscribe({
      next: () => void this.router.navigateByUrl('/connexion'),
      error: () => {
        this.notifications.show('Session fermée localement. Le serveur n’a pas confirmé la déconnexion.', 'error');
        void this.router.navigateByUrl('/connexion');
      },
    });
  }
}
