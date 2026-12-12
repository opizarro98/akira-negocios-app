import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { Role } from './auth.models';
import { AuthService } from './auth.service';

/** Exige sesion iniciada; si no, manda al login. */
export const authGuard: CanActivateFn = (_route, state) => {
  const auth = inject(AuthService);
  if (auth.isAuthenticated()) {
    return true;
  }
  return inject(Router).createUrlTree(['/authentication/login'], {
    queryParams: { returnUrl: state.url },
  });
};

/** Exige uno de los roles indicados en data.roles de la ruta. */
export const roleGuard: CanActivateFn = (route) => {
  const roles = (route.data['roles'] ?? []) as Role[];
  const auth = inject(AuthService);
  if (roles.length === 0 || auth.hasAnyRole(roles)) {
    return true;
  }
  return inject(Router).createUrlTree(['/']);
};

/** Evita mostrar el login a quien ya tiene sesion. */
export const guestGuard: CanActivateFn = () => {
  const auth = inject(AuthService);
  return auth.isAuthenticated() ? inject(Router).createUrlTree(['/']) : true;
};
