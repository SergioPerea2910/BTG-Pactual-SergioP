import { CommonModule } from '@angular/common';
import { Component } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import Swal from 'sweetalert2';
import { ApiService } from '../../services/api.service';

@Component({
  selector: 'app-login',
  standalone: true,
  imports: [CommonModule, FormsModule, RouterLink],
  template: `
    <div class="auth-shell">
      <section class="auth-showcase animate-rise">
        <div class="auth-brand">
          <span class="brand-mark brand-mark-light">BTG</span>
          <div>
            <span class="brand-kicker" style="color: rgba(255, 255, 255, 0.74);">Plataforma premium</span>
            <strong>BTG Pactual Fondos</strong>
          </div>
        </div>

        <p class="eyebrow eyebrow-light">Gestion patrimonial digital</p>
        <h1 class="auth-showcase-title">Mueve tu portafolio con una experiencia clara, elegante y segura.</h1>
        <p class="auth-copy">
          Consulta tu saldo disponible, abre fondos y sigue cada movimiento con trazabilidad completa desde un solo lugar.
        </p>

        <div class="showcase-stat-grid">
          <article class="showcase-stat">
            <span>Saldo inicial</span>
            <strong>COP 500.000</strong>
          </article>
          <article class="showcase-stat">
            <span>Notificaciones</span>
            <strong>Email y SMS</strong>
          </article>
          <article class="showcase-stat">
            <span>Seguridad</span>
            <strong>JWT y roles</strong>
          </article>
        </div>

        <div class="showcase-card">
          <h3>Tu panel desde el primer ingreso</h3>
          <p>
            La plataforma muestra el estado del portafolio, los fondos activos y el historial de operaciones sin perder claridad.
          </p>
          <ul class="auth-feature-list">
            <li>Resumen visual del capital disponible y del capital comprometido.</li>
            <li>Acciones de apertura y cancelacion con confirmacion inmediata.</li>
            <li>Historial ordenado para revisar cada transaccion con detalle.</li>
          </ul>
        </div>
      </section>

      <section class="auth-card animate-rise animate-delay-1">
        <div class="auth-brand">
          <span class="brand-mark">BTG</span>
          <div>
            <span class="brand-kicker">Acceso a clientes</span>
            <strong>Ingresa a tu portal</strong>
          </div>
        </div>

        <h2 class="auth-title">Bienvenido de nuevo</h2>
        <p class="auth-support-copy">
          Inicia sesion para administrar tus fondos y revisar tus movimientos en tiempo real.
        </p>

        <div class="auth-note">
          Usa el mismo correo con el que registraste tu cuenta para recuperar tu portafolio y tus suscripciones activas.
        </div>

        <div class="auth-form-grid">
          <div class="field">
            <label for="login-email">Correo electronico</label>
            <input
              id="login-email"
              type="email"
              [(ngModel)]="email"
              placeholder="cliente@btgpactual.com"
              autocomplete="email"
            >
          </div>

          <div class="field">
            <label for="login-password">Contrasena</label>
            <input
              id="login-password"
              type="password"
              [(ngModel)]="password"
              placeholder="Ingresa tu contrasena"
              autocomplete="current-password"
            >
          </div>
        </div>

        <button type="button" class="btn btn-primary btn-block" (click)="login()" [disabled]="!email || !password">
          Entrar al portal
        </button>

        <p class="auth-footer-link">
          Aun no tienes cuenta?
          <a routerLink="/register">Crea tu acceso</a>
        </p>
      </section>
    </div>
  `
})
export class LoginComponent {
  email = '';
  password = '';

  constructor(private apiService: ApiService, private router: Router) {}

  login(): void {
    this.apiService.login(this.email.trim(), this.password).subscribe({
      next: (response) => {
        const nextRoute = this.apiService.getDefaultRoute();
        const isBootstrapAdmin = response.bootstrapAdmin;

        void this.router.navigateByUrl(nextRoute).then((navigated) => {
          if (!navigated) {
            void Swal.fire({
              icon: 'error',
              title: 'No fue posible abrir tu portal',
              text: 'La sesion se creo, pero la navegacion no pudo completarse. Intenta nuevamente.',
              confirmButtonColor: '#b6544f'
            });
            return;
          }

          void Swal.fire({
            toast: true,
            position: 'top-end',
            icon: 'success',
            title: isBootstrapAdmin ? 'Configura el admin definitivo' : 'Sesion iniciada',
            text: isBootstrapAdmin
              ? 'El acceso temporal quedo listo para completar el alta del administrador final.'
              : 'Tu portafolio ya esta disponible.',
            timer: 2200,
            timerProgressBar: true,
            showConfirmButton: false
          });
        });
      },
      error: (err) => {
        void Swal.fire({
          icon: 'error',
          title: 'Acceso denegado',
          text: err?.error?.message || 'Credenciales invalidas. Verifica tu correo y tu contrasena.',
          confirmButtonColor: '#173a62'
        });
      }
    });
  }
}
