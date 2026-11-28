import { HttpBackend, HttpClient } from '@angular/common/http';
import { Injectable, signal } from '@angular/core';
import { Observable, finalize, shareReplay, tap, throwError, timeout } from 'rxjs';
import { AuthProfile, TokenResponse } from './models';

const API_URL = 'http://localhost:8081';
const SESSION_MARKER_KEY = 'location.authenticated';

@Injectable({ providedIn: 'root' })
export class AuthSessionService {
  private readonly rawHttp: HttpClient;
  private refreshRequest: Observable<TokenResponse> | null = null;
  private accessTokenValue: string | null = null;
  readonly profile = signal<AuthProfile | null>(null);

  constructor(backend: HttpBackend) {
    this.rawHttp = new HttpClient(backend);
  }

  get accessToken(): string | null {
    return this.accessTokenValue;
  }

  get hasSession(): boolean {
    return this.accessToken !== null || sessionStorage.getItem(SESSION_MARKER_KEY) === 'true';
  }

  saveTokens(tokens: TokenResponse): void {
    this.accessTokenValue = tokens.accessToken;
    sessionStorage.setItem(SESSION_MARKER_KEY, 'true');
  }

  setProfile(profile: AuthProfile): void {
    this.profile.set(profile);
  }

  clear(): void {
    this.accessTokenValue = null;
    sessionStorage.removeItem(SESSION_MARKER_KEY);
    this.profile.set(null);
  }

  refreshAccessToken(): Observable<TokenResponse> {
    if (this.refreshRequest) {
      return this.refreshRequest;
    }

    if (!this.hasSession) {
      return throwError(() => new Error('Aucun jeton de rafraîchissement disponible.'));
    }

    this.refreshRequest = this.rawHttp
      .post<TokenResponse>(`${API_URL}/api/auth/refresh`, null, { withCredentials: true })
      .pipe(
        timeout({ first: 10000 }),
        tap((tokens) => this.saveTokens(tokens)),
        finalize(() => {
          this.refreshRequest = null;
        }),
        shareReplay({ bufferSize: 1, refCount: false }),
      );

    return this.refreshRequest;
  }
}
