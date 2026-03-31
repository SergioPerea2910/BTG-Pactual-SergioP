import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { ApiService, SessionRole } from '../services/api.service';

export const authGuard: CanActivateFn = () => {
  const apiService = inject(ApiService);
  const router = inject(Router);

  return apiService.isLoggedIn() ? true : router.createUrlTree(['/login']);
};

export const guestGuard: CanActivateFn = () => {
  const apiService = inject(ApiService);
  const router = inject(Router);

  return apiService.isLoggedIn() ? router.createUrlTree([apiService.getDefaultRoute()]) : true;
};

export const roleGuard = (roles: SessionRole[]): CanActivateFn => () => {
  const apiService = inject(ApiService);
  const router = inject(Router);

  if (!apiService.isLoggedIn()) {
    return router.createUrlTree(['/login']);
  }

  return apiService.hasAnyRole(roles) ? true : router.createUrlTree([apiService.getDefaultRoute()]);
};
