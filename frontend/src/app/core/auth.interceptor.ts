import { HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { Router } from '@angular/router';
import { catchError, switchMap, throwError, timeout } from 'rxjs';
import { AuthSessionService } from './auth-session.service';

export const authInterceptor: HttpInterceptorFn = (request, next) => {
  const session = inject(AuthSessionService);
  const router = inject(Router);
  const token = session.accessToken;
  const isAuthRequest = /\/api\/auth\/(login|register|refresh|logout)$/.test(request.url);

  const refreshAndReplay = () => session.refreshAccessToken().pipe(
    catchError((refreshError: unknown) => {
      session.clear();
      void router.navigateByUrl('/connexion');
      return throwError(() => refreshError);
    }),
    switchMap((tokens) => next(request.clone({
      setHeaders: { Authorization: `Bearer ${tokens.accessToken}` },
    })).pipe(timeout({ first: 15000 }))),
  );

  // Access tokens intentionally live in memory only. After a full page reload,
  // renew from the HttpOnly refresh cookie before sending protected requests.
  if (!token && session.hasSession && !isAuthRequest) {
    return refreshAndReplay();
  }

  const authenticatedRequest = token
    ? request.clone({ setHeaders: { Authorization: `Bearer ${token}` } })
    : request;

  return next(authenticatedRequest).pipe(
    timeout({ first: 15000 }),
    catchError((error: unknown) => {
      if (!(error instanceof HttpErrorResponse) || error.status !== 401
          || isAuthRequest || !session.hasSession) {
        return throwError(() => error);
      }

      return refreshAndReplay();
    }),
  );
};
