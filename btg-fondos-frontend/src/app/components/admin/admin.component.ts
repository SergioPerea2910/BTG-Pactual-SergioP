import { CommonModule } from '@angular/common';
import { Component, NgZone, OnInit } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router } from '@angular/router';
import Swal from 'sweetalert2';
import {
  AdminUserCreateRequest,
  ApiService,
  BootstrapAdminSetupRequest,
  ClientSummary,
  Fund,
  FundUpsertRequest,
  SessionInfo,
  SessionRole
} from '../../services/api.service';

type InternalRole = Extract<SessionRole, 'ADMIN' | 'FUND_MANAGER'>;

@Component({
  selector: 'app-admin',
  standalone: true,
  imports: [CommonModule, FormsModule],
  template: `
    <div class="page-shell">
      <section class="hero-panel admin-hero animate-rise">
        <div>
          <p class="eyebrow eyebrow-light">
            {{ isBootstrapAdmin() ? 'Bootstrap de seguridad' : 'Operacion interna' }}
          </p>
          <h1 class="hero-title">
            {{ isBootstrapAdmin()
              ? 'Activa el administrador definitivo antes de continuar.'
              : 'Gestiona usuarios internos y el catalogo de fondos desde un solo lugar.' }}
          </h1>
          <p class="hero-copy">
            {{ isBootstrapAdmin()
              ? 'El acceso sembrado por variables de entorno es temporal. En este primer ingreso debes crear el administrador definitivo y el acceso temporal quedara desactivado.'
              : 'El panel centraliza la operacion interna: visibilidad de clientes, creacion de perfiles administrativos y mantenimiento del catalogo de fondos.' }}
          </p>

          <div class="hero-metric-row" *ngIf="!isBootstrapAdmin()">
            <div class="metric-badge" *ngIf="canManageUsers()">
              <span>Clientes registrados</span>
              <strong>{{ clients.length }}</strong>
            </div>
            <div class="metric-badge" *ngIf="canManageUsers()">
              <span>Usuarios internos</span>
              <strong>{{ getInternalUsersCount() }}</strong>
            </div>
            <div class="metric-badge">
              <span>Fondos gestionados</span>
              <strong>{{ funds.length }}</strong>
            </div>
            <div class="metric-badge" *ngIf="canManageUsers()">
              <span>Cuentas activas</span>
              <strong>{{ getActiveUsersCount() }}</strong>
            </div>
          </div>

          <div class="hero-metric-row" *ngIf="isBootstrapAdmin()">
            <div class="metric-badge">
              <span>Estado</span>
              <strong>Configuracion pendiente</strong>
            </div>
            <div class="metric-badge">
              <span>Accion requerida</span>
              <strong>Crear nuevo admin</strong>
            </div>
          </div>
        </div>

        <aside class="hero-summary-card">
          <span class="summary-label" style="color: rgba(255, 255, 255, 0.68);">Sesion actual</span>
          <strong>{{ session?.name || 'Operacion interna BTG' }}</strong>
          <p>{{ session?.email || 'Sin correo cargado' }}</p>

          <div class="summary-stack">
            <div class="summary-item">
              <span>Rol</span>
              <strong>{{ getSessionRoleLabel() }}</strong>
            </div>
            <div class="summary-item">
              <span>Alcance</span>
              <strong>{{ getScopeSummary() }}</strong>
            </div>
            <div class="summary-item">
              <span>Modulo activo</span>
              <strong>{{ isBootstrapAdmin() ? 'Bootstrap admin' : 'Panel administrativo' }}</strong>
            </div>
          </div>
        </aside>
      </section>

      <section class="section-card animate-rise animate-delay-1" *ngIf="isBootstrapAdmin(); else adminWorkspace">
        <div class="section-card-header">
          <div>
            <p class="eyebrow">Primer ingreso</p>
            <h2 class="section-title">Crear administrador definitivo</h2>
            <p class="section-copy">
              Usa un correo diferente al de las credenciales sembradas. Al guardar, el usuario temporal quedara desactivado y el nuevo admin tomara el control.
            </p>
          </div>

          <div class="section-side-note">Requerido para continuar</div>
        </div>

        <div class="admin-single-column">
          <div class="admin-callout">
            <strong>Que va a pasar</strong>
            <p>
              Se crea un nuevo usuario con rol administrador, el login temporal deja de ser valido y luego debes volver a iniciar sesion con las nuevas credenciales.
            </p>
          </div>

          <div class="auth-form-grid two-col">
            <div class="field">
              <label for="bootstrap-name">Nombre completo</label>
              <input id="bootstrap-name" type="text" [(ngModel)]="bootstrapForm.name" placeholder="Administrador principal">
            </div>

            <div class="field">
              <label for="bootstrap-email">Correo del nuevo admin</label>
              <input id="bootstrap-email" type="email" [(ngModel)]="bootstrapForm.email" placeholder="admin@empresa.com">
            </div>

            <div class="field">
              <label for="bootstrap-phone">Telefono</label>
              <input id="bootstrap-phone" type="text" [(ngModel)]="bootstrapForm.phoneNumber" placeholder="+573001112233">
            </div>

            <div class="field">
              <label for="bootstrap-password">Contrasena</label>
              <input id="bootstrap-password" type="password" [(ngModel)]="bootstrapForm.password" placeholder="Minimo 8 caracteres">
              <small>Debe incluir mayuscula, minuscula y numero.</small>
            </div>
          </div>

          <button
            type="button"
            class="btn btn-primary"
            (click)="completeBootstrapSetup()"
            [disabled]="savingBootstrap || !isBootstrapFormValid()"
          >
            {{ savingBootstrap ? 'Creando administrador...' : 'Crear administrador definitivo' }}
          </button>
        </div>
      </section>

      <ng-template #adminWorkspace>
        <div class="admin-grid">
          <section class="section-card animate-rise animate-delay-1" *ngIf="canManageUsers()">
            <div class="section-card-header">
              <div>
                <p class="eyebrow">Usuarios internos</p>
                <h2 class="section-title">Crear perfiles de operacion</h2>
                <p class="section-copy">
                  ADMIN gestiona usuarios internos y consultas administrativas. FUND_MANAGER mantiene el catalogo de fondos sin exponer permisos globales.
                </p>
              </div>

              <div class="section-side-note">{{ getInternalUsersCount() }} perfiles internos</div>
            </div>

            <div class="auth-form-grid two-col">
              <div class="field">
                <label for="internal-name">Nombre completo</label>
                <input id="internal-name" type="text" [(ngModel)]="adminUserForm.name" placeholder="Analista de operaciones">
              </div>

              <div class="field">
                <label for="internal-email">Correo</label>
                <input id="internal-email" type="email" [(ngModel)]="adminUserForm.email" placeholder="operaciones@btg.com">
              </div>

              <div class="field">
                <label for="internal-phone">Telefono</label>
                <input id="internal-phone" type="text" [(ngModel)]="adminUserForm.phoneNumber" placeholder="+573001234567">
              </div>

              <div class="field">
                <label for="internal-role">Rol interno</label>
                <select id="internal-role" [(ngModel)]="adminUserForm.role">
                  <option *ngFor="let role of internalRoleOptions" [ngValue]="role">{{ getRoleLabel(role) }}</option>
                </select>
              </div>

              <div class="field field-span-2">
                <label for="internal-password">Contrasena inicial</label>
                <input id="internal-password" type="password" [(ngModel)]="adminUserForm.password" placeholder="Minimo 8 caracteres">
                <small>La persona puede cambiarla despues del primer acceso.</small>
              </div>
            </div>

            <div class="admin-actions">
              <button
                type="button"
                class="btn btn-primary"
                (click)="createInternalUser()"
                [disabled]="savingUser || !isInternalUserFormValid()"
              >
                {{ savingUser ? 'Creando usuario...' : 'Crear usuario interno' }}
              </button>
            </div>
          </section>

          <section class="section-card animate-rise animate-delay-2" *ngIf="canManageFunds()">
            <div class="section-card-header">
              <div>
                <p class="eyebrow">Catalogo</p>
                <h2 class="section-title">{{ editingFundId ? 'Editar fondo' : 'Crear nuevo fondo' }}</h2>
                <p class="section-copy">
                  El catalogo queda disponible para los clientes apenas se guarda el cambio. El nombre se normaliza automaticamente en backend.
                </p>
              </div>

              <div class="section-side-note">{{ funds.length }} fondos</div>
            </div>

            <div class="auth-form-grid two-col">
              <div class="field field-span-2">
                <label for="fund-name">Nombre del fondo</label>
                <input id="fund-name" type="text" [(ngModel)]="fundForm.name" placeholder="FPV BTG Pactual Innovacion">
              </div>

              <div class="field">
                <label for="fund-category">Categoria</label>
                <select id="fund-category" [(ngModel)]="fundForm.category">
                  <option *ngFor="let category of categoryOptions" [ngValue]="category">{{ category }}</option>
                </select>
              </div>

              <div class="field">
                <label for="fund-amount">Monto minimo</label>
                <input id="fund-amount" type="number" min="1" step="1000" [(ngModel)]="fundForm.minimumAmount">
              </div>
            </div>

            <div class="admin-actions">
              <button
                type="button"
                class="btn btn-primary"
                (click)="saveFund()"
                [disabled]="savingFund || !isFundFormValid()"
              >
                {{ savingFund ? 'Guardando...' : editingFundId ? 'Actualizar fondo' : 'Crear fondo' }}
              </button>

              <button
                type="button"
                class="btn btn-secondary"
                *ngIf="editingFundId"
                (click)="resetFundForm()"
                [disabled]="savingFund"
              >
                Cancelar edicion
              </button>
            </div>
          </section>

          <section class="section-card animate-rise animate-delay-2" *ngIf="canManageUsers()">
            <div class="section-card-header">
              <div>
                <p class="eyebrow">Base de clientes</p>
                <h2 class="section-title">Cuentas registradas</h2>
                <p class="section-copy">
                  Aqui puedes revisar el estado general de usuarios finales e internos, con visibilidad del rol y la activacion de cada cuenta.
                </p>
              </div>

              <div class="section-side-note">{{ getClientUsersCount() }} clientes finales</div>
            </div>

            <div class="admin-card-grid" *ngIf="clients.length > 0; else emptyClients">
              <article class="soft-card admin-record-card" *ngFor="let client of clients">
                <div class="admin-record-topline">
                  <span class="status-chip" [ngClass]="client.active ? 'status-active' : 'status-cancel'">
                    {{ client.active ? 'Activa' : 'Desactivada' }}
                  </span>
                  <span class="fund-category">{{ getRoleLabel(client.role) }}</span>
                </div>

                <h3>{{ client.name }}</h3>
                <p class="muted-copy">{{ client.email }}</p>

                <div class="admin-record-meta">
                  <div class="detail-block">
                    <span class="detail-label">Telefono</span>
                    <strong>{{ client.phoneNumber }}</strong>
                  </div>
                  <div class="detail-block">
                    <span class="detail-label">Saldo</span>
                    <strong>{{ client.balance | currency:'COP':'symbol':'1.0-0' }}</strong>
                  </div>
                </div>

                <div class="admin-callout admin-callout-muted" *ngIf="client.bootstrapAdmin">
                  <strong>Admin temporal</strong>
                  <p>Este acceso aun requiere completar el flujo de reemplazo.</p>
                </div>
              </article>
            </div>
          </section>

          <section class="section-card animate-rise animate-delay-3" *ngIf="canManageFunds()">
            <div class="section-card-header">
              <div>
                <p class="eyebrow">Fondos</p>
                <h2 class="section-title">Catalogo administrable</h2>
                <p class="section-copy">
                  Los fondos se listan tal como estan disponibles para el portafolio del cliente. Puedes editar montos y categorias o retirarlos si no tienen clientes vinculados.
                </p>
              </div>
            </div>

            <div class="fund-grid" *ngIf="funds.length > 0; else emptyFunds">
              <article class="fund-card soft-card" *ngFor="let fund of funds">
                <div class="fund-topline">
                  <span class="fund-category">{{ fund.category }}</span>
                  <span class="status-chip status-idle">Activo</span>
                </div>

                <div>
                  <h3 class="fund-name">{{ formatFundName(fund.name) }}</h3>
                  <p class="fund-description">Identificador: {{ fund.id }}</p>
                </div>

                <div class="fund-highlight">
                  <span>Entrada minima</span>
                  <strong>{{ fund.minimumAmount | currency:'COP':'symbol':'1.0-0' }}</strong>
                </div>

                <div class="fund-actions">
                  <button type="button" class="btn btn-secondary btn-block" (click)="editFund(fund)">
                    Editar
                  </button>
                  <button
                    type="button"
                    class="btn btn-danger btn-block"
                    (click)="deleteFund(fund)"
                    [disabled]="deletingFundId === fund.id"
                  >
                    {{ deletingFundId === fund.id ? 'Eliminando...' : 'Eliminar' }}
                  </button>
                </div>
              </article>
            </div>
          </section>
        </div>
      </ng-template>
    </div>

    <ng-template #emptyClients>
      <div class="empty-panel glass-panel">
        <div class="empty-mark">USR</div>
        <h3>Aun no hay clientes para mostrar</h3>
        <p>Cuando existan registros en la plataforma, aqui veras el estado de las cuentas y sus roles internos o finales.</p>
      </div>
    </ng-template>

    <ng-template #emptyFunds>
      <div class="empty-panel glass-panel">
        <div class="empty-mark">FND</div>
        <h3>No hay fondos cargados</h3>
        <p>Usa el formulario superior para crear el primer fondo y dejarlo disponible en el dashboard del cliente.</p>
      </div>
    </ng-template>
  `
})
export class AdminComponent implements OnInit {
  readonly internalRoleOptions: InternalRole[] = ['ADMIN', 'FUND_MANAGER'];
  readonly categoryOptions = ['FIC', 'FPV'];

  clients: ClientSummary[] = [];
  funds: Fund[] = [];

  savingBootstrap = false;
  savingUser = false;
  savingFund = false;
  deletingFundId: string | null = null;

  bootstrapForm: BootstrapAdminSetupRequest = {
    name: '',
    email: '',
    phoneNumber: '',
    password: ''
  };

  adminUserForm: AdminUserCreateRequest = {
    name: '',
    email: '',
    phoneNumber: '',
    password: '',
    role: 'FUND_MANAGER'
  };

  fundForm: FundUpsertRequest = {
    name: '',
    minimumAmount: 50000,
    category: 'FIC'
  };

  editingFundId: string | null = null;

  constructor(
    private apiService: ApiService,
    private router: Router,
    private ngZone: NgZone
  ) {}

  ngOnInit(): void {
    if (!this.isBootstrapAdmin()) {
      this.loadWorkspace();
    }
  }

  get session(): SessionInfo | null {
    return this.apiService.getSessionInfo();
  }

  isBootstrapAdmin(): boolean {
    return this.session?.bootstrapAdmin ?? false;
  }

  canManageUsers(): boolean {
    return !this.isBootstrapAdmin() && this.session?.role === 'ADMIN';
  }

  canManageFunds(): boolean {
    return !this.isBootstrapAdmin() && !!this.session && ['ADMIN', 'FUND_MANAGER'].includes(this.session.role);
  }

  getSessionRoleLabel(): string {
    if (this.isBootstrapAdmin()) {
      return 'Administrador temporal';
    }

    return this.getRoleLabel(this.session?.role || 'USER');
  }

  getScopeSummary(): string {
    if (this.isBootstrapAdmin()) {
      return 'Solo alta de admin definitivo';
    }

    if (this.session?.role === 'FUND_MANAGER') {
      return 'Catalogo de fondos';
    }

    if (this.session?.role === 'ADMIN') {
      return 'Usuarios internos y catalogo';
    }

    return 'Portafolio de cliente';
  }

  completeBootstrapSetup(): void {
    if (!this.isBootstrapFormValid()) {
      this.showError('Completa todos los campos del nuevo administrador.');
      return;
    }

    this.savingBootstrap = true;
    this.apiService.completeBootstrapSetup(this.buildBootstrapRequest()).subscribe({
      next: async (response) => {
        this.savingBootstrap = false;
        this.apiService.logout();

        await Swal.fire({
          icon: 'success',
          title: 'Administrador creado',
          text: response.message,
          confirmButtonColor: '#173a62'
        });

        await this.ngZone.run(() => this.router.navigate(['/login']));
      },
      error: (error) => {
        this.savingBootstrap = false;
        this.showError(this.getErrorMessage(error));
      }
    });
  }

  createInternalUser(): void {
    if (!this.isInternalUserFormValid()) {
      this.showError('Completa la informacion del usuario interno antes de continuar.');
      return;
    }

    this.savingUser = true;
    this.apiService.createInternalUser(this.buildInternalUserRequest()).subscribe({
      next: (createdUser) => {
        this.savingUser = false;
        this.clients = this.sortClients([createdUser, ...this.clients]);
        this.resetInternalUserForm();

        void Swal.fire({
          icon: 'success',
          title: 'Usuario interno creado',
          text: 'El nuevo perfil ya puede iniciar sesion con el rol asignado.',
          confirmButtonColor: '#173a62'
        });
      },
      error: (error) => {
        this.savingUser = false;
        this.showError(this.getErrorMessage(error));
      }
    });
  }

  saveFund(): void {
    if (!this.isFundFormValid()) {
      this.showError('Completa el nombre, categoria y monto minimo del fondo.');
      return;
    }

    this.savingFund = true;
    const isEditing = !!this.editingFundId;
    const request = this.buildFundRequest();
    const operation = this.editingFundId
      ? this.apiService.updateFund(this.editingFundId, request)
      : this.apiService.createFund(request);

    operation.subscribe({
      next: (fund) => {
        this.savingFund = false;
        this.upsertFund(fund);
        this.resetFundForm();

        void Swal.fire({
          icon: 'success',
          title: isEditing ? 'Fondo actualizado' : 'Fondo creado',
          text: 'El catalogo ya refleja el cambio realizado.',
          confirmButtonColor: '#173a62'
        });
      },
      error: (error) => {
        this.savingFund = false;
        this.showError(this.getErrorMessage(error));
      }
    });
  }

  editFund(fund: Fund): void {
    this.editingFundId = fund.id;
    this.fundForm = {
      name: this.formatFundName(fund.name),
      minimumAmount: fund.minimumAmount,
      category: fund.category
    };
  }

  async deleteFund(fund: Fund): Promise<void> {
    const result = await Swal.fire({
      icon: 'warning',
      title: 'Eliminar fondo',
      text: 'Solo podras eliminarlo si no tiene clientes vinculados actualmente.',
      showCancelButton: true,
      confirmButtonText: 'Eliminar',
      cancelButtonText: 'Volver',
      confirmButtonColor: '#b6544f'
    });

    if (!result.isConfirmed) {
      return;
    }

    this.deletingFundId = fund.id;
    this.apiService.deleteFund(fund.id).subscribe({
      next: () => {
        this.deletingFundId = null;
        this.funds = this.funds.filter((currentFund) => currentFund.id !== fund.id);

        if (this.editingFundId === fund.id) {
          this.resetFundForm();
        }

        void Swal.fire({
          icon: 'success',
          title: 'Fondo eliminado',
          text: 'El catalogo ya no muestra este fondo.',
          confirmButtonColor: '#173a62'
        });
      },
      error: (error) => {
        this.deletingFundId = null;
        this.showError(this.getErrorMessage(error));
      }
    });
  }

  resetFundForm(): void {
    this.editingFundId = null;
    this.fundForm = {
      name: '',
      minimumAmount: 50000,
      category: 'FIC'
    };
  }

  getRoleLabel(role: SessionRole): string {
    if (role === 'ADMIN') {
      return 'Administrador';
    }

    if (role === 'FUND_MANAGER') {
      return 'Gestor de fondos';
    }

    return 'Cliente';
  }

  formatFundName(name: string): string {
    return name.replaceAll('_', ' ');
  }

  getInternalUsersCount(): number {
    return this.clients.filter((client) => client.role !== 'USER').length;
  }

  getActiveUsersCount(): number {
    return this.clients.filter((client) => client.active).length;
  }

  getClientUsersCount(): number {
    return this.clients.filter((client) => client.role === 'USER').length;
  }

  isBootstrapFormValid(): boolean {
    return this.isComplete(this.bootstrapForm.name)
      && this.isComplete(this.bootstrapForm.email)
      && this.isComplete(this.bootstrapForm.phoneNumber)
      && this.hasValidPassword(this.bootstrapForm.password);
  }

  isInternalUserFormValid(): boolean {
    return this.isComplete(this.adminUserForm.name)
      && this.isComplete(this.adminUserForm.email)
      && this.isComplete(this.adminUserForm.phoneNumber)
      && this.hasValidPassword(this.adminUserForm.password);
  }

  isFundFormValid(): boolean {
    return this.isComplete(this.fundForm.name)
      && this.isComplete(this.fundForm.category)
      && Number(this.fundForm.minimumAmount) >= 1;
  }

  private loadWorkspace(): void {
    if (this.canManageUsers()) {
      this.apiService.getAdminClients().subscribe({
        next: (clients) => {
          this.clients = this.sortClients(clients);
        },
        error: (error) => {
          this.showError(this.getErrorMessage(error));
        }
      });
    }

    if (this.canManageFunds()) {
      this.apiService.getManagedFunds().subscribe({
        next: (funds) => {
          this.funds = this.sortFunds(funds);
        },
        error: (error) => {
          this.showError(this.getErrorMessage(error));
        }
      });
    }
  }

  private upsertFund(fund: Fund): void {
    const otherFunds = this.funds.filter((currentFund) => currentFund.id !== fund.id);
    this.funds = this.sortFunds([fund, ...otherFunds]);
  }

  private resetInternalUserForm(): void {
    this.adminUserForm = {
      name: '',
      email: '',
      phoneNumber: '',
      password: '',
      role: 'FUND_MANAGER'
    };
  }

  private buildBootstrapRequest(): BootstrapAdminSetupRequest {
    return {
      name: this.bootstrapForm.name.trim(),
      email: this.bootstrapForm.email.trim(),
      phoneNumber: this.bootstrapForm.phoneNumber.trim(),
      password: this.bootstrapForm.password
    };
  }

  private buildInternalUserRequest(): AdminUserCreateRequest {
    return {
      name: this.adminUserForm.name.trim(),
      email: this.adminUserForm.email.trim(),
      phoneNumber: this.adminUserForm.phoneNumber.trim(),
      password: this.adminUserForm.password,
      role: this.adminUserForm.role
    };
  }

  private buildFundRequest(): FundUpsertRequest {
    return {
      name: this.fundForm.name.trim(),
      minimumAmount: Number(this.fundForm.minimumAmount),
      category: this.fundForm.category.trim().toUpperCase()
    };
  }

  private sortClients(clients: ClientSummary[]): ClientSummary[] {
    return [...clients].sort((left, right) => {
      const rolePriority = this.getRolePriority(left.role) - this.getRolePriority(right.role);
      if (rolePriority !== 0) {
        return rolePriority;
      }

      return left.name.localeCompare(right.name);
    });
  }

  private sortFunds(funds: Fund[]): Fund[] {
    return [...funds].sort((left, right) => left.name.localeCompare(right.name));
  }

  private getRolePriority(role: SessionRole): number {
    if (role === 'ADMIN') {
      return 0;
    }

    if (role === 'FUND_MANAGER') {
      return 1;
    }

    return 2;
  }

  private isComplete(value: string | null | undefined): boolean {
    return !!value?.trim();
  }

  private hasValidPassword(password: string): boolean {
    return /^(?=.*[a-z])(?=.*[A-Z])(?=.*\d).{8,}$/.test(password);
  }

  private getErrorMessage(error: any): string {
    if (error?.error?.validationErrors) {
      const details = Object.values(error.error.validationErrors);
      if (details.length > 0) {
        return String(details[0]);
      }
    }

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
