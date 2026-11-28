import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { catchError, map, of } from 'rxjs';
import { AuthService } from './auth.service';
import { AuthSessionService } from './auth-session.service';
import { NotificationService } from './notification.service';

export const authGuard: CanActivateFn = (route) => {
  const auth = inject(AuthService);
  const session = inject(AuthSessionService);
  const router = inject(Router);
  const notifications = inject(NotificationService);
  const requiredRoles = route.data['roles'] as string[] | undefined;
  const excludedRoles = route.data['excludedRoles'] as string[] | undefined;

  return auth.ensureProfile().pipe(
    map((profile) => {
      if (!profile) {
        return router.createUrlTree(['/connexion']);
      }
      if (requiredRoles?.length && !requiredRoles.some((role) => profile.roles.includes(role))) {
        notifications.show('Votre rôle ne permet pas d’accéder à cette page.', 'error');
        return router.createUrlTree(['/vehicules']);
      }
      if (excludedRoles?.some((role) => profile.roles.includes(role))) {
        notifications.show('Votre rôle ne permet pas d’accéder à cette page.', 'error');
        return router.createUrlTree(['/vehicules']);
      }
      return true;
    }),
    catchError(() => {
      session.clear();
      notifications.show('Impossible de vérifier votre session. Reconnectez-vous.', 'error');
      return of(router.createUrlTree(['/connexion']));
    }),
  );
};

export const guestGuard: CanActivateFn = () => {
  const auth = inject(AuthService);
  const router = inject(Router);

  return auth.ensureProfile().pipe(
    map((profile) => {
      if (!profile) return true;
      if (profile.roles.includes('ADMIN')) return router.createUrlTree(['/statistiques']);
      if (profile.roles.includes('AGENT')) return router.createUrlTree(['/mes-vehicules']);
      if (profile.roles.includes('GESTIONNAIRE_FLOTTE')) return router.createUrlTree(['/statistiques']);
      return router.createUrlTree(['/vehicules']);
    }),
    catchError(() => of(true)),
  );
};
