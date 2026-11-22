import { signal } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import {
  ActivatedRouteSnapshot,
  provideRouter,
  Router,
  RouterStateSnapshot,
  UrlTree,
} from '@angular/router';
import { UserResponse } from '../auth/auth.models';
import { SessionService } from './session.service';
import { authGuard, rolesGuard } from './auth.guard';

describe('R2 guards', () => {
  const fakeSession = {
    user: signal<UserResponse | null>(null),
  };

  const route = {} as ActivatedRouteSnapshot;
  const state = { url: '/admin' } as RouterStateSnapshot;

  beforeEach(() => {
    fakeSession.user.set(null);
    TestBed.configureTestingModule({
      providers: [
        provideRouter([]),
        { provide: SessionService, useValue: fakeSession },
      ],
    });
  });

  it('lets a signed-in user through and sends a guest to login with a returnUrl', () => {
    const guestResult = TestBed.runInInjectionContext(() => authGuard(route, state));
    expect(guestResult).toBeInstanceOf(UrlTree);
    expect(TestBed.inject(Router).serializeUrl(guestResult as UrlTree)).toContain(
      '/login?returnUrl=%2Fadmin'
    );

    fakeSession.user.set({ id: 1, role: 'INTERN' } as UserResponse);
    const signedInResult = TestBed.runInInjectionContext(() => authGuard(route, state));
    expect(signedInResult).toBe(true);
  });

  it('allows the configured roles and sends a wrong role to /403', () => {
    fakeSession.user.set({ id: 1, role: 'BOSS' } as UserResponse);
    const allowed = TestBed.runInInjectionContext(() =>
      rolesGuard('BOSS', 'ADMIN_ASSISTANT')(route, state)
    );
    expect(allowed).toBe(true);

    fakeSession.user.set({ id: 2, role: 'INTERN' } as UserResponse);
    const denied = TestBed.runInInjectionContext(() =>
      rolesGuard('BOSS', 'ADMIN_ASSISTANT')(route, state)
    );
    expect(denied).toBeInstanceOf(UrlTree);
    expect(TestBed.inject(Router).serializeUrl(denied as UrlTree)).toBe('/403');
  });

  it('sends a guest to login before it checks roles', () => {
    const result = TestBed.runInInjectionContext(() =>
      rolesGuard('TRAINER')(route, state)
    );
    expect(result).toBeInstanceOf(UrlTree);
    expect(TestBed.inject(Router).serializeUrl(result as UrlTree)).toContain('/login');
  });
});
