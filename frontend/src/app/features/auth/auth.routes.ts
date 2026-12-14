import { Routes } from '@angular/router';
import { guestGuard } from '../../core/auth/auth.guards';
import { LoginPage } from './login-page';
import { RegisterPage } from './register-page';

/** Sign-in and sign-up, only for users without a session. Loaded lazily from `app.routes.ts`. */
const authRoutes: Routes = [
  {
    path: 'login',
    canMatch: [guestGuard],
    component: LoginPage,
    title: 'Iniciar sesión · E-commerce',
  },
  {
    path: 'register',
    canMatch: [guestGuard],
    component: RegisterPage,
    title: 'Crear cuenta · E-commerce',
  },
];

export default authRoutes;
