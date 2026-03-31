import { CommonModule } from '@angular/common';
import { Component, NgZone } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import Swal from 'sweetalert2';
import { ApiService } from '../../services/api.service';

@Component({
  selector: 'app-register',
  standalone: true,
  imports: [CommonModule, FormsModule, RouterLink],
  template: `
    <div class="auth-shell">
      <section class="auth-showcase animate-rise">
        <div class="auth-brand">
          <span class="brand-mark brand-mark-light">BTG</span>
          <div>
            <span class="brand-kicker" style="color: rgba(255, 255, 255, 0.74);">Apertura digital</span>
            <strong>Cliente nuevo</strong>
          </div>
        </div>

        <p class="eyebrow eyebrow-light">Onboarding guiado</p>
        <h1 class="auth-showcase-title">Activa tu cuenta y entra con un portafolio listo para operar.</h1>
        <p class="auth-copy">
          El registro crea tu perfil, deja disponible el saldo inicial y te habilita para abrir o cancelar fondos en pocos pasos.
        </p>

        <div class="showcase-stat-grid">
          <article class="showcase-stat">
            <span>Balance inicial</span>
            <strong>COP 500.000</strong>
          </article>
          <article class="showcase-stat">
            <span>Canales</span>
            <strong>Email o SMS</strong>
          </article>
          <article class="showcase-stat">
            <span>Flujo</span>
            <strong>Alta inmediata</strong>
          </article>
        </div>

        <div class="showcase-card">
          <h3>Lo que obtienes al registrarte</h3>
          <p>
            Un panel financiero con fondos disponibles, historial de transacciones y autenticacion segura para seguir validando el proyecto.
          </p>
          <ul class="auth-feature-list">
            <li>Visibilidad instantanea del saldo disponible para invertir.</li>
            <li>Validacion de contrasena antes de crear la cuenta.</li>
            <li>Perfil listo para recibir notificaciones de apertura por el canal que elijas.</li>
          </ul>
        </div>
      </section>

      <section class="auth-card animate-rise animate-delay-1">
        <div class="auth-brand">
          <span class="brand-mark">BTG</span>
          <div>
            <span class="brand-kicker">Nuevo registro</span>
            <strong>Crea tu acceso</strong>
          </div>
        </div>

        <h2 class="auth-title">Tu cuenta en minutos</h2>
        <p class="auth-support-copy">
          Completa los datos del perfil. Cuando termines, podras ingresar y empezar a mover tus fondos.
        </p>

        <div class="auth-form-grid two-col">
          <div class="field field-span-2">
            <label for="register-name">Nombre completo</label>
            <input
              id="register-name"
              type="text"
              [(ngModel)]="name"
              placeholder="Ejemplo: Sergio Perea"
              autocomplete="name"
            >
          </div>

          <div class="field field-span-2">
            <label for="register-email">Correo electronico</label>
            <input
              id="register-email"
              type="email"
              [(ngModel)]="email"
              placeholder="cliente@correo.com"
              autocomplete="email"
            >
          </div>

          <div class="field field-span-2">
            <label>Celular</label>
            <div class="phone-grid">
              <select [(ngModel)]="countryCode" aria-label="Codigo de pais">
                <option value="+57">CO +57</option>
                <option value="+52">MX +52</option>
                <option value="+54">AR +54</option>
                <option value="+56">CL +56</option>
                <option value="+51">PE +51</option>
                <option value="+1">US +1</option>
              </select>
              <input
                type="tel"
                [(ngModel)]="phone"
                placeholder="300 000 0000"
                autocomplete="tel"
              >
            </div>
          </div>

          <div class="field">
            <label for="register-password">Contrasena</label>
            <input
              id="register-password"
              type="password"
              [(ngModel)]="password"
              placeholder="Crea una contrasena segura"
              autocomplete="new-password"
              [class.input-error]="password && !isPasswordSecure()"
              [class.input-success]="password && isPasswordSecure()"
            >
            <small [style.color]="password && isPasswordSecure() ? 'var(--mint)' : ''">
              Minimo 8 caracteres, una mayuscula y un numero.
            </small>
          </div>

          <div class="field">
            <label for="register-confirm-password">Confirmar contrasena</label>
            <input
              id="register-confirm-password"
              type="password"
              [(ngModel)]="confirmPassword"
              placeholder="Repite la contrasena"
              autocomplete="new-password"
              [class.input-error]="confirmPassword && password !== confirmPassword"
              [class.input-success]="confirmPassword && password === confirmPassword && isPasswordSecure()"
            >
            <small [style.color]="confirmPassword && password !== confirmPassword ? 'var(--coral)' : ''">
              {{ confirmPassword && password !== confirmPassword ? 'Las contrasenas no coinciden.' : 'Confirma la misma clave para continuar.' }}
            </small>
          </div>
        </div>

        <button type="button" class="btn btn-primary btn-block" (click)="register()" [disabled]="!isFormValid()">
          Crear cuenta
        </button>

        <p class="auth-footer-link">
          Ya tienes acceso?
          <a routerLink="/login">Entra aqui</a>
        </p>
      </section>
    </div>
  `
})
export class RegisterComponent {
  name = '';
  email = '';
  countryCode = '+57';
  phone = '';
  password = '';
  confirmPassword = '';

  constructor(
    private apiService: ApiService,
    private router: Router,
    private ngZone: NgZone
  ) {}

  isPasswordSecure(): boolean {
    const pass = this.password || '';
    const regex = /^(?=.*[a-z])(?=.*[A-Z])(?=.*\d)[a-zA-Z\d\w\W]{8,}$/;
    return regex.test(pass);
  }

  isFormValid(): boolean {
    return (
      !!this.name.trim() &&
      !!this.email.trim() &&
      !!this.phone.trim() &&
      this.isPasswordSecure() &&
      this.password === this.confirmPassword
    );
  }

  register(): void {
    const fullPhone = `${this.countryCode} ${this.phone.trim()}`;

    this.apiService.register({
      name: this.name.trim(),
      email: this.email.trim(),
      phoneNumber: fullPhone,
      password: this.password
    }).subscribe({
      next: async () => {
        await Swal.fire({
          icon: 'success',
          title: 'Registro exitoso',
          text: 'Cuenta creada con saldo inicial de COP 500.000.',
          confirmButtonColor: '#173a62'
        });

        await this.ngZone.run(() => this.router.navigate(['/login']));
      },
      error: (err) => {
        void Swal.fire({
          icon: 'error',
          title: 'No fue posible crear la cuenta',
          text: err?.error?.message || 'Ocurrio un error al crear la cuenta. Intenta nuevamente.',
          confirmButtonColor: '#b6544f'
        });
      }
    });
  }
}
