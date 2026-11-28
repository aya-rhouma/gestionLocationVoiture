import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable, finalize, of, tap } from 'rxjs';
import { AuthSessionService } from './auth-session.service';
import { AuthProfile, ClientDetails, RoleRequest, TokenResponse } from './models';

const API_URL = 'http://localhost:8081';

@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly http = inject(HttpClient);
  private readonly session = inject(AuthSessionService);

  login(email: string, motDePasse: string): Observable<TokenResponse> {
    return this.http
      .post<TokenResponse>(`${API_URL}/api/auth/login`, { email, motDePasse }, { withCredentials: true })
      .pipe(tap((tokens) => this.session.saveTokens(tokens)));
  }

  register(email: string, motDePasse: string, typeCompte: string, details: {
    nom: string; prenom: string; telephone: string; numeroPermis: string; dateNaissance: string;
    dateObtentionPermis: string; agenceNom?: string; agenceVille?: string;
    agenceAdresse?: string; agenceTelephone?: string; agenceEmail?: string;
  }): Observable<TokenResponse> {
    return this.http
      .post<TokenResponse>(`${API_URL}/api/auth/register`, {
        email, motDePasse, typeCompte, ...details,
      }, { withCredentials: true })
      .pipe(tap((tokens) => this.session.saveTokens(tokens)));
  }

  updateAccount(request: {
    email: string; nom: string; prenom: string; telephone: string;
    motDePasseActuel?: string; nouveauMotDePasse?: string;
  }): Observable<TokenResponse> {
    return this.http.put<TokenResponse>(`${API_URL}/api/auth/me`, request, { withCredentials: true })
      .pipe(tap((tokens) => this.session.saveTokens(tokens)));
  }

  createClientProfile(details: ClientDetails): Observable<unknown> {
    return this.http.post(`${API_URL}/api/v1/clients`, details);
  }

  loadProfile(): Observable<AuthProfile> {
    return this.http.get<AuthProfile>(`${API_URL}/api/auth/me`).pipe(
      tap((profile) => this.session.setProfile(profile)),
    );
  }

  roleRequests(): Observable<RoleRequest[]> {
    return this.http.get<RoleRequest[]>(`${API_URL}/api/auth/role-requests`);
  }

  approveRoleRequest(userId: number, agencyId?: number): Observable<void> {
    let params = new HttpParams();
    if (agencyId !== undefined) {
      params = params.set('agencyId', agencyId);
    }
    return this.http.post<void>(
      `${API_URL}/api/auth/role-requests/${userId}/approve`,
      null,
      { params },
    );
  }

  ensureProfile(): Observable<AuthProfile | null> {
    if (this.session.profile()) {
      return of(this.session.profile());
    }
    if (!this.session.hasSession) {
      return of(null);
    }
    return this.loadProfile();
  }

  logout(): Observable<void> {
    return this.http.post<void>(`${API_URL}/api/auth/logout`, null, { withCredentials: true }).pipe(
      finalize(() => this.session.clear()),
    );
  }
}
