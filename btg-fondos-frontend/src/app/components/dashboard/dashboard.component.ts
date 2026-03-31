import { CommonModule } from '@angular/common';
import { Component, NgZone, OnInit } from '@angular/core';
import { forkJoin } from 'rxjs';
import Swal from 'sweetalert2';
import {
  ApiService,
  ClientInfo,
  Fund,
  NotificationPreference,
  Transaction
} from '../../services/api.service';

@Component({
  selector: 'app-dashboard',
  standalone: true,
  imports: [CommonModule],
  template: `
    <div class="page-shell">
      <section class="hero-panel animate-rise" *ngIf="client">
        <div>
          <p class="eyebrow eyebrow-light">Portafolio en tiempo real</p>
          <h1 class="hero-title">Hola, {{ getFirstName(client.name) }}. Tu capital ya esta listo para moverse.</h1>
          <p class="hero-copy">
            Abre un fondo, define el canal de notificacion y sigue cada operacion con una vista clara del saldo disponible y del capital comprometido.
          </p>

          <div class="hero-metric-row">
            <div class="metric-badge">
              <span>Saldo libre</span>
              <strong>{{ client.balance | currency:'COP':'symbol':'1.0-0' }}</strong>
            </div>
            <div class="metric-badge">
              <span>Fondos activos</span>
              <strong>{{ getSubscribedFundsCount() }}</strong>
            </div>
            <div class="metric-badge">
              <span>Capital comprometido</span>
              <strong>{{ getCommittedCapital() | currency:'COP':'symbol':'1.0-0' }}</strong>
            </div>
          </div>
        </div>

        <aside class="hero-summary-card">
          <span class="summary-label" style="color: rgba(255, 255, 255, 0.68);">Perfil</span>
          <strong>{{ client.name }}</strong>
          <p>{{ client.email }}</p>

          <div class="summary-stack">
            <div class="summary-item">
              <span>Telefono</span>
              <strong>{{ client.phoneNumber }}</strong>
            </div>
            <div class="summary-item">
              <span>Rol</span>
              <strong>{{ client.role }}</strong>
            </div>
            <div class="summary-item">
              <span>Fondos por explorar</span>
              <strong>{{ getAvailableFundsCount() }}</strong>
            </div>
          </div>
        </aside>
      </section>

      <section class="stats-grid" *ngIf="client">
        <article class="stat-card glass-panel animate-rise animate-delay-1">
          <span class="stat-label">Capital comprometido</span>
          <strong class="stat-value">{{ getCommittedCapital() | currency:'COP':'symbol':'1.0-0' }}</strong>
          <p class="stat-note">Suma de los montos minimos de los fondos que hoy estan activos en tu portafolio.</p>
        </article>

        <article class="stat-card glass-panel animate-rise animate-delay-2">
          <span class="stat-label">Saldo proyectado</span>
          <strong class="stat-value">{{ getProjectedPortfolioValue() | currency:'COP':'symbol':'1.0-0' }}</strong>
          <p class="stat-note">Vista estimada del valor que controlas entre saldo disponible y posiciones activas.</p>
        </article>

        <article class="stat-card glass-panel animate-rise animate-delay-3">
          <span class="stat-label">Categoria destacada</span>
          <strong class="stat-value">{{ getFeaturedCategory() }}</strong>
          <p class="stat-note">Referencia rapida del tipo de fondo con mayor presencia en tu seleccion actual.</p>
        </article>
      </section>

      <section class="section-card animate-rise animate-delay-2">
        <div class="section-card-header">
          <div>
            <p class="eyebrow">Catalogo</p>
            <h2 class="section-title">Fondos disponibles</h2>
            <p class="section-copy">
              Cada fondo muestra su categoria, monto minimo y el saldo estimado despues de la operacion que vayas a realizar.
            </p>
          </div>

          <div class="section-side-note">{{ funds.length }} opciones activas</div>
        </div>

        <div class="fund-grid" *ngIf="funds.length > 0; else emptyFunds">
          <article class="fund-card soft-card" *ngFor="let fund of funds" [class.is-active]="isSubscribed(fund.id)">
            <div class="fund-topline">
              <span class="fund-category">{{ getCategoryLabel(fund.category) }}</span>
              <span class="status-chip" [ngClass]="isSubscribed(fund.id) ? 'status-active' : 'status-idle'">
                {{ isSubscribed(fund.id) ? 'Activa' : 'Disponible' }}
              </span>
            </div>

            <div>
              <h3 class="fund-name">{{ formatFundName(fund.name) }}</h3>
              <p class="fund-description">{{ getFundDescription(fund.category) }}</p>
            </div>

            <div class="fund-numbers">
              <div>
                <span class="detail-label">Entrada minima</span>
                <strong>{{ fund.minimumAmount | currency:'COP':'symbol':'1.0-0' }}</strong>
              </div>
              <div>
                <span class="detail-label">Estado operativo</span>
                <strong>{{ getActionHint(fund.id) }}</strong>
              </div>
            </div>

            <div class="fund-highlight" *ngIf="client">
              <span>{{ getProjectedOperationLabel(fund.id) }}</span>
              <strong>{{ getProjectedBalance(fund) | currency:'COP':'symbol':'1.0-0' }}</strong>
            </div>

            <div class="fund-actions">
              <button
                type="button"
                class="btn btn-primary btn-block"
                *ngIf="!isSubscribed(fund.id)"
                (click)="subscribe(fund.id)"
                [disabled]="isProcessing(fund.id)"
              >
                {{ isProcessing(fund.id) ? 'Procesando...' : 'Abrir fondo' }}
              </button>

              <button
                type="button"
                class="btn btn-danger btn-block"
                *ngIf="isSubscribed(fund.id)"
                (click)="cancel(fund.id)"
                [disabled]="isProcessing(fund.id)"
              >
                {{ isProcessing(fund.id) ? 'Procesando...' : 'Cancelar vinculacion' }}
              </button>
            </div>
          </article>
        </div>
      </section>
    </div>

    <ng-template #emptyFunds>
      <div class="empty-panel glass-panel">
        <div class="empty-mark">BTG</div>
        <h3>No hay fondos para mostrar</h3>
        <p>Cuando el catalogo vuelva a estar disponible, aqui veras las opciones de inversion habilitadas.</p>
      </div>
    </ng-template>
  `
})
export class DashboardComponent implements OnInit {
  funds: Fund[] = [];
  client: ClientInfo | null = null;
  processingFundIds = new Set<string>();

  constructor(
    private apiService: ApiService,
    private ngZone: NgZone
  ) {}

  ngOnInit(): void {
    this.loadData();
  }

  loadData(): void {
    forkJoin({
      funds: this.apiService.getFunds(),
      client: this.apiService.getClientInfo()
    }).subscribe({
      next: ({ funds, client }) => {
        this.funds = funds;
        this.client = client;
      },
      error: (error) => {
        const message = error?.status === 0
          ? 'No fue posible cargar la informacion del portafolio.'
          : this.getErrorMessage(error);
        this.showError(message);
      }
    });
  }

  isProcessing(fundId: string): boolean {
    return this.processingFundIds.has(fundId);
  }

  private startProcessing(fundId: string): void {
    this.processingFundIds = new Set([...this.processingFundIds, fundId]);
  }

  private stopProcessing(fundId: string): void {
    const nextProcessingIds = new Set(this.processingFundIds);
    nextProcessingIds.delete(fundId);
    this.processingFundIds = nextProcessingIds;
  }

  private syncClientState(): void {
    this.apiService.getClientInfo().subscribe({
      next: (client) => {
        this.client = client;
      },
      error: () => {
        // Keep the optimistic state if the background sync fails.
      }
    });
  }

  private applyTransaction(transaction: Transaction): void {
    if (!this.client) {
      this.syncClientState();
      return;
    }

    const activeSubscriptions = new Set(this.client.activeSubscriptions ?? []);

    if (transaction.type === 'OPEN') {
      activeSubscriptions.add(transaction.fundId);
      this.client = {
        ...this.client,
        balance: this.client.balance - transaction.amount,
        activeSubscriptions: Array.from(activeSubscriptions)
      };
    } else {
      activeSubscriptions.delete(transaction.fundId);
      this.client = {
        ...this.client,
        balance: this.client.balance + transaction.amount,
        activeSubscriptions: Array.from(activeSubscriptions)
      };
    }
  }

  private handleSuccessfulOperation(transaction: Transaction, successTitle: string, successText: string): void {
    this.applyTransaction(transaction);
    this.syncClientState();

    void Swal.fire({
      icon: 'success',
      title: successTitle,
      text: successText,
      confirmButtonColor: '#173a62'
    });
  }

  async subscribe(fundId: string): Promise<void> {
    const result = await Swal.fire({
      title: 'Canal de notificacion',
      text: 'Selecciona como quieres recibir la confirmacion de apertura.',
      input: 'radio',
      inputOptions: {
        EMAIL: 'Email',
        SMS: 'SMS'
      },
      inputValidator: (value) => !value ? 'Debes seleccionar un canal.' : null,
      confirmButtonText: 'Continuar',
      confirmButtonColor: '#173a62'
    });

    if (!result.isConfirmed || !result.value) {
      return;
    }

    this.ngZone.run(() => {
      this.startProcessing(fundId);
      this.apiService.subscribe(fundId, result.value as NotificationPreference).subscribe({
        next: (transaction) => {
          this.ngZone.run(() => {
            this.stopProcessing(fundId);
            this.handleSuccessfulOperation(
              transaction,
              'Fondo abierto',
              'La apertura fue registrada correctamente.'
            );
          });
        },
        error: (error) => {
          this.ngZone.run(() => {
            this.stopProcessing(fundId);
            this.showError(this.getErrorMessage(error));
          });
        }
      });
    });
  }

  async cancel(fundId: string): Promise<void> {
    const result = await Swal.fire({
      icon: 'warning',
      title: 'Cancelar suscripcion',
      text: 'El valor de vinculacion volvera a tu saldo disponible.',
      showCancelButton: true,
      confirmButtonText: 'Si, cancelar',
      cancelButtonText: 'Volver',
      confirmButtonColor: '#b6544f'
    });

    if (!result.isConfirmed) {
      return;
    }

    this.ngZone.run(() => {
      this.startProcessing(fundId);
      this.apiService.cancel(fundId).subscribe({
        next: (transaction) => {
          this.ngZone.run(() => {
            this.stopProcessing(fundId);
            this.handleSuccessfulOperation(
              transaction,
              'Suscripcion cancelada',
              'La cancelacion se aplico correctamente.'
            );
          });
        },
        error: (error) => {
          this.ngZone.run(() => {
            this.stopProcessing(fundId);
            this.showError(this.getErrorMessage(error));
          });
        }
      });
    });
  }

  isSubscribed(fundId: string): boolean {
    return this.client?.activeSubscriptions?.includes(fundId) ?? false;
  }

  formatFundName(name: string): string {
    return name.replace('FPV_BTG_PACTUAL_', '').replaceAll('_', ' ');
  }

  getFirstName(name: string): string {
    return name.split(' ')[0] || name;
  }

  getSubscribedFundsCount(): number {
    return this.client?.activeSubscriptions?.length ?? 0;
  }

  getAvailableFundsCount(): number {
    return Math.max(this.funds.length - this.getSubscribedFundsCount(), 0);
  }

  getCommittedCapital(): number {
    return this.funds
      .filter((fund) => this.isSubscribed(fund.id))
      .reduce((total, fund) => total + fund.minimumAmount, 0);
  }

  getProjectedPortfolioValue(): number {
    return (this.client?.balance ?? 0) + this.getCommittedCapital();
  }

  getFeaturedCategory(): string {
    const subscribedFunds = this.funds.filter((fund) => this.isSubscribed(fund.id));
    const sourceFunds = subscribedFunds.length > 0 ? subscribedFunds : this.funds;

    if (sourceFunds.length === 0) {
      return 'Sin datos';
    }

    const categoryCount = sourceFunds.reduce<Record<string, number>>((acc, fund) => {
      acc[fund.category] = (acc[fund.category] || 0) + 1;
      return acc;
    }, {});

    const topCategory = Object.entries(categoryCount).sort((a, b) => b[1] - a[1])[0]?.[0];
    return this.getCategoryLabel(topCategory || 'General');
  }

  getCategoryLabel(category: string): string {
    return category
      .toLowerCase()
      .split('_')
      .map((word) => word.charAt(0).toUpperCase() + word.slice(1))
      .join(' ');
  }

  getFundDescription(category: string): string {
    const descriptions: Record<string, string> = {
      FIC: 'Fondo con enfoque balanceado para una entrada flexible y control del riesgo.',
      FPV: 'Alternativa pensada para construir posicion de largo plazo con reglas claras.',
      DEFAULT: 'Opcion de inversion disponible para abrir, monitorear y cancelar desde el portal.'
    };

    return descriptions[category] || descriptions['DEFAULT'];
  }

  getActionHint(fundId: string): string {
    return this.isSubscribed(fundId) ? 'Ya hace parte de tu portafolio.' : 'Listo para nueva apertura.';
  }

  getProjectedOperationLabel(fundId: string): string {
    return this.isSubscribed(fundId) ? 'Saldo tras la cancelacion' : 'Saldo tras la apertura';
  }

  getProjectedBalance(fund: Fund): number {
    if (!this.client) {
      return 0;
    }

    return this.isSubscribed(fund.id)
      ? this.client.balance + fund.minimumAmount
      : this.client.balance - fund.minimumAmount;
  }

  private getErrorMessage(error: any): string {
    return error?.error?.message || error?.error?.error || 'Ocurrio un error inesperado. Intenta nuevamente.';
  }

  private showError(message: string): void {
    void Swal.fire({
      icon: 'error',
      title: 'No fue posible completar la operacion',
      text: message,
      confirmButtonColor: '#b6544f'
    });
  }
}
