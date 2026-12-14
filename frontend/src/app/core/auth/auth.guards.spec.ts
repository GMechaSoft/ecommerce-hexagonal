import { Component } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { provideRouter, Router } from '@angular/router';
import { AuthSession } from './auth-session';
import { authGuard, roleGuard } from './auth.guards';
import { loginResult } from './auth.testing';

@Component({ template: '' })
class Blank {}

describe('route guards', () => {
  let router: Router;
  let session: AuthSession;

  beforeEach(() => {
    sessionStorage.clear();
    TestBed.configureTestingModule({
      providers: [
        provideRouter([
          { path: '', component: Blank },
          { path: 'login', component: Blank },
          { path: 'orders/:id', component: Blank, canMatch: [authGuard] },
          { path: 'users', component: Blank, canMatch: [roleGuard('ADMIN')] },
        ]),
      ],
    });
    router = TestBed.inject(Router);
    session = TestBed.inject(AuthSession);
  });

  describe('authGuard', () => {
    it('sends an anonymous user to the login page, keeping where they were going', async () => {
      await router.navigateByUrl('/orders/42?tab=lines');

      expect(router.url).toBe('/login?returnUrl=%2Forders%2F42%3Ftab%3Dlines');
    });

    it('lets a signed-in user in', async () => {
      session.start(loginResult('CUSTOMER'));

      await router.navigateByUrl('/orders/42');

      expect(router.url).toBe('/orders/42');
    });
  });

  describe('roleGuard', () => {
    it('sends an anonymous user to the login page', async () => {
      await router.navigateByUrl('/users');

      expect(router.url).toBe('/login?returnUrl=%2Fusers');
    });

    it('sends a user without the role to the home page', async () => {
      session.start(loginResult('CUSTOMER'));

      await router.navigateByUrl('/users');

      expect(router.url).toBe('/');
    });

    it('lets a user with the role in', async () => {
      session.start(loginResult('ADMIN'));

      await router.navigateByUrl('/users');

      expect(router.url).toBe('/users');
    });
  });
});
