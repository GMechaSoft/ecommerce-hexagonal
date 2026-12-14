import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { Component } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { provideRouter, Router } from '@angular/router';
import { RouterTestingHarness } from '@angular/router/testing';
import authRoutes from './auth.routes';

@Component({ template: '' })
class Blank {}

/** Test helpers for the auth pages, rendered through the real routes. */
export interface AuthPageTest {
  harness: RouterTestingHarness;
  backend: HttpTestingController;
  router: Router;
  page: () => HTMLElement;
  type: (controlName: string, value: string) => void;
  submit: () => Promise<void>;
  settle: () => Promise<void>;
}

export async function openAuthPage(url: string): Promise<AuthPageTest> {
  sessionStorage.clear();
  TestBed.configureTestingModule({
    providers: [
      provideRouter([
        { path: '', pathMatch: 'full', component: Blank },
        { path: 'orders/:id', component: Blank },
        ...authRoutes,
      ]),
      provideHttpClient(),
      provideHttpClientTesting(),
    ],
  });
  const harness = await RouterTestingHarness.create(url);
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
    backend: TestBed.inject(HttpTestingController),
    router: TestBed.inject(Router),
    page,
    settle,
    type: (controlName, value) => {
      const input = page().querySelector<HTMLInputElement>(`[formcontrolname="${controlName}"]`);
      if (input === null) {
        throw new Error(`No input for ${controlName}`);
      }
      input.value = value;
      input.dispatchEvent(new Event('input'));
      input.dispatchEvent(new Event('blur'));
    },
    submit: async () => {
      page().querySelector<HTMLButtonElement>('button[type="submit"]')?.click();
      await settle();
    },
  };
}
