import { provideHttpClient } from '@angular/common/http';
import {
  HttpTestingController,
  provideHttpClientTesting,
  TestRequest,
} from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { MATERIAL_ANIMATIONS } from '@angular/material/core';
import { provideRouter, Router } from '@angular/router';
import { RouterTestingHarness } from '@angular/router/testing';
import { routes } from '../../app.routes';
import { Page } from '../../core/api/page';
import { AuthSession } from '../../core/auth/auth-session';
import { Role, User } from '../../core/auth/auth.models';
import { loginResult } from '../../core/auth/auth.testing';
// Loads the lazy chunk once, when the spec file is imported: the routes still load it with
// `loadChildren`, but no longer within the time limit of the first test of each file.
import './users.routes';

/** Test data: a user other than the signed-in one. */
export function user(overrides: Partial<User> = {}): User {
  return {
    id: '0b6f3c2a-1d4e-4f8a-9b7c-5e2d1a3f4b6c',
    email: 'luis@example.com',
    fullName: 'Luis Gómez',
    role: 'CUSTOMER',
    enabled: true,
    createdAt: '2026-12-10T09:30:00Z',
    ...overrides,
  };
}

export function page(items: User[], overrides: Partial<Page<User>> = {}): Page<User> {
  return { items, page: 0, size: 20, totalItems: items.length, ...overrides };
}

/** Test helpers for the user pages, rendered through the app routes, guards included. */
export interface UsersPageTest {
  harness: RouterTestingHarness;
  backend: HttpTestingController;
  router: Router;
  page: () => HTMLElement;
  /**
   * The first button or link, in the page or in an open dialog, whose text or accessible label
   * includes `text`.
   */
  button: (text: string) => HTMLElement;
  type: (controlName: string, value: string) => void;
  /**
   * Waits for the page to settle. Not while a request is open: the app is not stable until it
   * gets an answer, so use `request` for that.
   */
  settle: () => Promise<void>;
  /** Waits until the page sends a request to `url` and returns it, to answer it. */
  request: (url: string) => Promise<TestRequest>;
}

export async function openUsersPage(url: string, role: Role = 'ADMIN'): Promise<UsersPageTest> {
  sessionStorage.clear();
  TestBed.configureTestingModule({
    providers: [
      provideRouter(routes),
      provideHttpClient(),
      provideHttpClientTesting(),
      // Dialogs and snack bars close at once, without waiting for an animation.
      { provide: MATERIAL_ANIMATIONS, useValue: { animationsDisabled: true } },
    ],
  });
  TestBed.inject(AuthSession).start(loginResult(role));
  const harness = await RouterTestingHarness.create(url);
  const backend = TestBed.inject(HttpTestingController);
  const pageElement = () => harness.routeNativeElement as HTMLElement;
  return {
    harness,
    backend,
    router: TestBed.inject(Router),
    page: pageElement,
    settle: () => harness.fixture.whenStable(),
    request: (requestUrl) => vi.waitFor(() => backend.expectOne(requestUrl)),
    button: (text) => {
      const found = [...document.querySelectorAll<HTMLElement>('button, a')].find(
        (element) =>
          element.textContent?.includes(text) || element.ariaLabel?.includes(text) === true,
      );
      if (found === undefined) {
        throw new Error(`No button with the text ${text}`);
      }
      return found;
    },
    type: (controlName, value) => {
      const input = pageElement().querySelector<HTMLInputElement>(
        `input[formcontrolname="${controlName}"]`,
      );
      if (input === null) {
        throw new Error(`No input for ${controlName}`);
      }
      input.value = value;
      input.dispatchEvent(new Event('input'));
      input.dispatchEvent(new Event('blur'));
    },
  };
}
