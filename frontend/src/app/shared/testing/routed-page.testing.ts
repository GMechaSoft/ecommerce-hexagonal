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
import { AuthSession } from '../../core/auth/auth-session';
import { Role } from '../../core/auth/auth.models';
import { loginResult } from '../../core/auth/auth.testing';

/** Test helpers for a page rendered through the app routes, guards included. */
export interface RoutedPageTest {
  harness: RouterTestingHarness;
  backend: HttpTestingController;
  router: Router;
  page: () => HTMLElement;
  /**
   * The first button or link, in the page or in an open dialog, whose text or accessible label
   * includes `text`.
   */
  button: (text: string) => HTMLElement;
  /** Types into the input or textarea bound to `controlName` and leaves it, as a user would. */
  type: (controlName: string, value: string) => void;
  /** Opens the `mat-select` bound to `controlName` and picks the option with `label`. */
  choose: (controlName: string, label: string) => Promise<void>;
  /**
   * Waits for the page to settle. Not while a request is open: the app is not stable until it
   * gets an answer, so use `request` for that.
   */
  settle: () => Promise<void>;
  /** Waits until the page sends a request to `url` and returns it, to answer it. */
  request: (url: string) => Promise<TestRequest>;
}

/**
 * Opens `url` with the app routes, signed in with `role` or anonymous with `null`. Import the
 * feature's routes file in the helper of each feature, so its lazy chunk loads with the spec
 * file and not within the time limit of the first test.
 */
export async function openRoutedPage(url: string, role: Role | null): Promise<RoutedPageTest> {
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
  if (role !== null) {
    TestBed.inject(AuthSession).start(loginResult(role));
  }
  const harness = await RouterTestingHarness.create(url);
  const backend = TestBed.inject(HttpTestingController);
  const page = (): HTMLElement => {
    const element = harness.routeNativeElement;
    if (element === null) {
      throw new Error('No page is shown');
    }
    return element;
  };
  const settle = () => harness.fixture.whenStable();
  return {
    harness,
    backend,
    router: TestBed.inject(Router),
    page,
    settle,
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
      const input = page().querySelector<HTMLInputElement | HTMLTextAreaElement>(
        `input[formcontrolname="${controlName}"], textarea[formcontrolname="${controlName}"]`,
      );
      if (input === null) {
        throw new Error(`No input for ${controlName}`);
      }
      input.value = value;
      input.dispatchEvent(new Event('input'));
      input.dispatchEvent(new Event('blur'));
    },
    choose: async (controlName, label) => {
      page().querySelector<HTMLElement>(`mat-select[formcontrolname="${controlName}"]`)?.click();
      await settle();
      const option = [...document.querySelectorAll<HTMLElement>('mat-option')].find((element) =>
        element.textContent?.includes(label),
      );
      if (option === undefined) {
        throw new Error(`No option ${label} for ${controlName}`);
      }
      option.click();
      await settle();
    },
  };
}
