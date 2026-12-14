import { HttpClient } from '@angular/common/http';
import { Injectable, computed, inject, signal } from '@angular/core';
import { Router } from '@angular/router';
import { Observable, tap } from 'rxjs';
import { environment } from 'src/environments/environment';
import { AuthResponse, LoginRequest, Role, Session } from './auth.models';

const STORAGE_KEY = 'akira_session';

@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly http = inject(HttpClient);
  private readonly router = inject(Router);

  private readonly sessionState = signal<Session | null>(this.readStoredSession());

  /** Sesion actual, o null si no hay usuario autenticado. */
  readonly session = this.sessionState.asReadonly();
  readonly isLoggedIn = computed(() => this.sessionState() !== null);

  /** Cambio de la propia contrasena (PUT /auth/password). */
  changePassword(currentPassword: string, newPassword: string): Observable<void> {
    return this.http.put<void>(`${environment.apiUrl}/auth/password`, { currentPassword, newPassword });
  }

  login(credentials: LoginRequest): Observable<AuthResponse> {
    return this.http.post<AuthResponse>(`${environment.apiUrl}/auth/login`, credentials).pipe(
      tap((response) => {
        const session: Session = {
          token: response.token,
          expiresAt: Date.now() + response.expiresInMs,
          username: response.username,
          fullName: response.fullName,
          roles: response.roles,
          branchId: response.branchId,
          branchName: response.branchName,
        };
        localStorage.setItem(STORAGE_KEY, JSON.stringify(session));
        this.sessionState.set(session);
      })
    );
  }

  logout(redirect = true): void {
    localStorage.removeItem(STORAGE_KEY);
    this.sessionState.set(null);
    if (redirect) {
      this.router.navigate(['/authentication/login']);
    }
  }

  /** Token vigente, o null si no hay sesion o ya vencio. */
  getToken(): string | null {
    const session = this.sessionState();
    if (!session) {
      return null;
    }
    if (session.expiresAt <= Date.now()) {
      this.logout(false);
      return null;
    }
    return session.token;
  }

  isAuthenticated(): boolean {
    return this.getToken() !== null;
  }

  hasAnyRole(roles: Role[]): boolean {
    const session = this.sessionState();
    return !!session && session.roles.some((role) => roles.includes(role));
  }

  private readStoredSession(): Session | null {
    try {
      const raw = localStorage.getItem(STORAGE_KEY);
      if (!raw) {
        return null;
      }
      const session = JSON.parse(raw) as Session;
      return session.expiresAt > Date.now() ? session : null;
    } catch {
      return null;
    }
  }
}
