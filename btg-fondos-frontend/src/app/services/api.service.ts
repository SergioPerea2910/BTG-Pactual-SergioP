import { HttpClient, HttpHeaders } from '@angular/common/http';
import { Injectable, Signal, signal } from '@angular/core';
import { Observable, tap } from 'rxjs';

export type NotificationPreference = 'EMAIL' | 'SMS';
export type SessionRole = 'USER' | 'ADMIN' | 'FUND_MANAGER';

export interface AuthResponse {
  token: string;
  clientId: string;
  name: string;
  email: string;
  role: SessionRole;
  bootstrapAdmin: boolean;
}

export interface MessageResponse {
  message: string;
}

export interface Fund {
  id: string;
  name: string;
  minimumAmount: number;
  category: string;
}

export interface ClientInfo {
  id: string;
  name: string;
  email: string;
  phoneNumber: string;
  balance: number;
  role: SessionRole;
  active: boolean;
  bootstrapAdmin: boolean;
  activeSubscriptions: string[];
}

export interface Transaction {
  id: string;
  clientId: string;
  fundId: string;
  fundName: string;
  amount: number;
  type: 'OPEN' | 'CANCEL';
  notificationPreference: NotificationPreference | null;
  timestamp: string;
}

export interface SessionInfo {
  name: string;
  email: string;
  role: SessionRole;
  bootstrapAdmin: boolean;
}

export interface ClientSummary {
  id: string;
  name: string;
  email: string;
  phoneNumber: string;
  balance: number;
  role: SessionRole;
  active: boolean;
  bootstrapAdmin: boolean;
}

export interface AdminUserCreateRequest {
  name: string;
  email: string;
  phoneNumber: string;
  password: string;
  role: Extract<SessionRole, 'ADMIN' | 'FUND_MANAGER'>;
}

export interface BootstrapAdminSetupRequest {
  name: string;
  email: string;
  phoneNumber: string;
  password: string;
}

export interface FundUpsertRequest {
  name: string;
  minimumAmount: number;
  category: string;
}

@Injectable({
  providedIn: 'root'
})
export class ApiService {
  private readonly apiUrl = `${window.location.protocol}//${window.location.hostname}:8080/api`;
  private readonly storageKeys = {
    token: 'token',
    clientId: 'clientId',
    name: 'clientName',
    email: 'clientEmail',
    role: 'clientRole',
    bootstrapAdmin: 'bootstrapAdmin'
  } as const;
  private readonly sessionState = signal<SessionInfo | null>(this.readSessionFromStorage());
  readonly session: Signal<SessionInfo | null> = this.sessionState.asReadonly();

  constructor(private http: HttpClient) {}

  private readSessionFromStorage(): SessionInfo | null {
    const token = localStorage.getItem(this.storageKeys.token);

    if (!token) {
      return null;
    }

    return {
      name: localStorage.getItem(this.storageKeys.name) || 'Cliente BTG',
      email: localStorage.getItem(this.storageKeys.email) || '',
      role: (localStorage.getItem(this.storageKeys.role) as SessionRole) || 'USER',
      bootstrapAdmin: localStorage.getItem(this.storageKeys.bootstrapAdmin) === 'true'
    };
  }

  private syncSessionState(): void {
    this.sessionState.set(this.readSessionFromStorage());
  }

  private getHeaders(): HttpHeaders {
    const token = localStorage.getItem(this.storageKeys.token);
    return token
      ? new HttpHeaders().set('Authorization', `Bearer ${token}`)
      : new HttpHeaders();
  }

  isLoggedIn(): boolean {
    return this.sessionState() !== null;
  }

  getSessionInfo(): SessionInfo | null {
    return this.sessionState();
  }

  hasAnyRole(roles: SessionRole[]): boolean {
    const session = this.getSessionInfo();
    return !!session && roles.includes(session.role);
  }

  getDefaultRoute(): string {
    const session = this.getSessionInfo();
    if (!session) {
      return '/login';
    }

    if (session.bootstrapAdmin || session.role === 'ADMIN' || session.role === 'FUND_MANAGER') {
      return '/admin';
    }

    return '/dashboard';
  }

  logout(): void {
    Object.values(this.storageKeys).forEach((key) => localStorage.removeItem(key));
    this.sessionState.set(null);
  }

  login(email: string, password: string): Observable<AuthResponse> {
    return this.http.post<AuthResponse>(`${this.apiUrl}/auth/login`, { email, password }).pipe(
      tap((response) => {
        localStorage.setItem(this.storageKeys.token, response.token);
        localStorage.setItem(this.storageKeys.clientId, response.clientId);
        localStorage.setItem(this.storageKeys.name, response.name);
        localStorage.setItem(this.storageKeys.email, response.email);
        localStorage.setItem(this.storageKeys.role, response.role);
        localStorage.setItem(this.storageKeys.bootstrapAdmin, String(response.bootstrapAdmin));
        this.syncSessionState();
      })
    );
  }

  register(userData: {
    name: string;
    email: string;
    phoneNumber: string;
    password: string;
  }): Observable<MessageResponse> {
    return this.http.post<MessageResponse>(`${this.apiUrl}/auth/register`, userData);
  }

  getFunds(): Observable<Fund[]> {
    return this.http.get<Fund[]>(`${this.apiUrl}/funds`, {
      headers: this.getHeaders()
    });
  }

  subscribe(fundId: string, notificationPreference: NotificationPreference): Observable<Transaction> {
    return this.http.post<Transaction>(
      `${this.apiUrl}/subscriptions`,
      { fundId, notificationPreference },
      { headers: this.getHeaders() }
    );
  }

  cancel(fundId: string): Observable<Transaction> {
    return this.http.delete<Transaction>(`${this.apiUrl}/subscriptions/${fundId}`, {
      headers: this.getHeaders()
    });
  }

  getHistory(): Observable<Transaction[]> {
    return this.http.get<Transaction[]>(`${this.apiUrl}/subscriptions/history`, {
      headers: this.getHeaders()
    });
  }

  getClientInfo(): Observable<ClientInfo> {
    return this.http.get<ClientInfo>(`${this.apiUrl}/clients/me`, {
      headers: this.getHeaders()
    });
  }

  getAdminClients(): Observable<ClientSummary[]> {
    return this.http.get<ClientSummary[]>(`${this.apiUrl}/admin/clients`, {
      headers: this.getHeaders()
    });
  }

  completeBootstrapSetup(request: BootstrapAdminSetupRequest): Observable<MessageResponse> {
    return this.http.post<MessageResponse>(`${this.apiUrl}/admin/bootstrap/setup`, request, {
      headers: this.getHeaders()
    });
  }

  createInternalUser(request: AdminUserCreateRequest): Observable<ClientSummary> {
    return this.http.post<ClientSummary>(`${this.apiUrl}/admin/users`, request, {
      headers: this.getHeaders()
    });
  }

  getManagedFunds(): Observable<Fund[]> {
    return this.http.get<Fund[]>(`${this.apiUrl}/admin/funds`, {
      headers: this.getHeaders()
    });
  }

  createFund(request: FundUpsertRequest): Observable<Fund> {
    return this.http.post<Fund>(`${this.apiUrl}/admin/funds`, request, {
      headers: this.getHeaders()
    });
  }

  updateFund(fundId: string, request: FundUpsertRequest): Observable<Fund> {
    return this.http.put<Fund>(`${this.apiUrl}/admin/funds/${fundId}`, request, {
      headers: this.getHeaders()
    });
  }

  deleteFund(fundId: string): Observable<void> {
    return this.http.delete<void>(`${this.apiUrl}/admin/funds/${fundId}`, {
      headers: this.getHeaders()
    });
  }
}
