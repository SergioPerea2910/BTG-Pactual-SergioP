import { CommonModule } from '@angular/common';
import { Component, OnInit } from '@angular/core';
import { RouterLink } from '@angular/router';
import Swal from 'sweetalert2';
import { ApiService, NotificationPreference, Transaction } from '../../services/api.service';

@Component({
  selector: 'app-transactions',
  standalone: true,
  imports: [CommonModule, RouterLink],
  template: `
    <div class="page-shell">
      <section class="glass-panel transaction-hero animate-rise">
        <div>
          <p class="eyebrow">Trazabilidad</p>
          <h1 class="section-title">Movimientos del portafolio</h1>
          <p class="section-copy">
            Cada apertura y cancelacion queda registrada con identificador unico, monto, fecha y canal de notificacion.
          </p>
        </div>

        <div class="summary-inline">
          <article class="summary-pill">
            <span class="summary-label">Total</span>
            <strong>{{ history.length }}</strong>
          </article>
          <article class="summary-pill">
            <span class="summary-label">Aperturas</span>
            <strong>{{ getOpenCount() }}</strong>
          </article>
          <article class="summary-pill">
            <span class="summary-label">Cancelaciones</span>
            <strong>{{ getCancelCount() }}</strong>
          </article>
        </div>
      </section>

      <div class="history-grid" *ngIf="history.length > 0; else emptyState">
        <article
          class="transaction-card soft-card animate-rise"
          *ngFor="let tx of history; let i = index"
          [style.animationDelay.ms]="80 * i"
        >
          <div class="transaction-card-header">
            <div>
              <span class="status-chip" [ngClass]="tx.type === 'OPEN' ? 'status-open' : 'status-cancel'">
                {{ tx.type === 'OPEN' ? 'Apertura' : 'Cancelacion' }}
              </span>
              <h3>{{ formatFundName(tx.fundName) }}</h3>
              <p class="transaction-subcopy">
                {{ tx.type === 'OPEN'
                  ? 'La apertura fue confirmada y el monto quedo reservado dentro del fondo.'
                  : 'La cancelacion fue registrada y el capital regreso al saldo disponible.' }}
              </p>
            </div>

            <div class="tx-code">#{{ shortId(tx.id) }}</div>
          </div>

          <div class="transaction-details">
            <div class="detail-block">
              <span class="detail-label">Monto</span>
              <strong>{{ tx.amount | currency:'COP':'symbol':'1.0-0' }}</strong>
            </div>

            <div class="detail-block">
              <span class="detail-label">Canal</span>
              <strong>{{ getNotificationLabel(tx.notificationPreference) }}</strong>
            </div>

            <div class="detail-block">
              <span class="detail-label">Fecha</span>
              <strong>{{ tx.timestamp | date:'dd MMM yyyy' }}</strong>
            </div>

            <div class="detail-block">
              <span class="detail-label">Hora</span>
              <strong>{{ tx.timestamp | date:'h:mm a' }}</strong>
            </div>
          </div>
        </article>
      </div>
    </div>

    <ng-template #emptyState>
      <div class="page-shell">
        <div class="empty-panel section-card animate-rise">
          <div class="empty-mark">LOG</div>
          <h3>Aun no tienes transacciones</h3>
          <p>
            Cuando abras o canceles un fondo, aqui veras el historial completo con el monto, la fecha y el canal usado para notificar.
          </p>
          <button type="button" class="btn btn-primary" routerLink="/dashboard">
            Ir al portafolio
          </button>
        </div>
      </div>
    </ng-template>
  `
})
export class TransactionsComponent implements OnInit {
  history: Transaction[] = [];

  constructor(private apiService: ApiService) {}

  ngOnInit(): void {
    this.apiService.getHistory().subscribe({
      next: (data) => {
        this.history = [...data].sort(
          (a, b) => new Date(b.timestamp).getTime() - new Date(a.timestamp).getTime()
        );
      },
      error: (error) => {
        void Swal.fire({
          icon: 'error',
          title: 'No fue posible cargar el historial',
          text: error?.error?.message || 'Intenta nuevamente en unos segundos.',
          confirmButtonColor: '#b6544f'
        });
      }
    });
  }

  getOpenCount(): number {
    return this.history.filter((tx) => tx.type === 'OPEN').length;
  }

  getCancelCount(): number {
    return this.history.filter((tx) => tx.type === 'CANCEL').length;
  }

  shortId(id: string): string {
    return id.substring(0, 8).toUpperCase();
  }

  formatFundName(name: string): string {
    return name.replace('FPV_BTG_PACTUAL_', '').replaceAll('_', ' ');
  }

  getNotificationLabel(preference: NotificationPreference | null): string {
    if (preference === 'EMAIL') {
      return 'Email';
    }

    if (preference === 'SMS') {
      return 'SMS';
    }

    return 'No aplica';
  }
}
