import { CommonModule } from '@angular/common';
import { Component, computed, inject } from '@angular/core';
import { Router, RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { ApiService, SessionInfo } from './services/api.service';

type NavigationLink = {
  label: string;
  path: string;
  exact?: boolean;
};

@Component({
  selector: 'app-root',
  standalone: true,
  imports: [RouterOutlet, RouterLink, RouterLinkActive, CommonModule],
  template: `
    <header class="topbar" *ngIf="session() as currentSession">
      <div class="topbar-inner animate-rise">
        <a class="brand-lockup" [routerLink]="homeRoute()">
          <span class="brand-mark">BTG</span>
          <div>
            <span class="brand-kicker">Fondos digitales</span>
            <strong>BTG Pactual</strong>
          </div>
        </a>

        <nav class="topbar-nav" *ngIf="navigationLinks().length > 0">
          <a
            class="topbar-link"
            *ngFor="let link of navigationLinks(); trackBy: trackNavigationLink"
            [routerLink]="link.path"
            routerLinkActive="is-active"
            [routerLinkActiveOptions]="{ exact: link.exact ?? false }"
          >
            {{ link.label }}
          </a>
        </nav>

        <div class="topbar-profile">
          <div class="profile-pill">
            <span class="profile-label">{{ sessionLabel() }}</span>
            <strong>{{ currentSession.name }}</strong>
          </div>

          <button type="button" class="btn btn-ghost btn-sm" (click)="logout()">
            Cerrar sesion
          </button>
        </div>
      </div>
    </header>

    <main class="app-main" [class.app-main-auth]="!session()">
      <router-outlet />
    </main>
  `,
  styles: [':host { display: block; }']
})
export class App {
  private readonly router = inject(Router);
  private readonly apiService = inject(ApiService);
  readonly session = this.apiService.session;
  readonly navigationLinks = computed<NavigationLink[]>(() => {
    const session = this.session();

    if (!session) {
      return [];
    }

    if (session.bootstrapAdmin) {
      return [
        { label: 'Configurar admin', path: '/admin', exact: true }
      ];
    }

    if (session.role === 'ADMIN' || session.role === 'FUND_MANAGER') {
      return [
        { label: 'Administracion', path: '/admin', exact: true },
        { label: 'Portafolio', path: '/dashboard', exact: true },
        { label: 'Movimientos', path: '/transactions' }
      ];
    }

    return [
      { label: 'Portafolio', path: '/dashboard', exact: true },
      { label: 'Movimientos', path: '/transactions' }
    ];
  });
  readonly homeRoute = computed(() => this.resolveHomeRoute(this.session()));
  readonly sessionLabel = computed(() => {
    const session = this.session();

    if (session?.bootstrapAdmin) {
      return 'Admin temporal';
    }

    if (session?.role === 'ADMIN') {
      return 'Administrador';
    }

    if (session?.role === 'FUND_MANAGER') {
      return 'Gestor de fondos';
    }

    return 'Sesion activa';
  });

  trackNavigationLink(_index: number, link: NavigationLink): string {
    return link.path;
  }

  private resolveHomeRoute(session: SessionInfo | null): string {
    if (!session) {
      return '/login';
    }

    if (session.bootstrapAdmin || session.role === 'ADMIN' || session.role === 'FUND_MANAGER') {
      return '/admin';
    }

    return '/dashboard';
  }

  logout(): void {
    this.apiService.logout();
    void this.router.navigate(['/login']);
  }
}
