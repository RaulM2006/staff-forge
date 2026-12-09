import { HTTP_INTERCEPTORS, HttpClient, HttpContext, HttpErrorResponse, provideHttpClient, withInterceptorsFromDi } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { Router } from '@angular/router';

import { SKIP_ERROR_TOAST } from '../http/http-context.tokens';
import { AuthService } from '../services/auth.service';
import { NotificationService } from '../services/notification.service';
import { ErrorInterceptor } from './error.interceptor';

describe('ErrorInterceptor', () => {
  let http: HttpClient;
  let httpMock: HttpTestingController;
  let notifySpy: jasmine.SpyObj<NotificationService>;
  let authSpy: jasmine.SpyObj<AuthService>;
  let routerSpy: jasmine.SpyObj<Router>;

  beforeEach(() => {
    notifySpy = jasmine.createSpyObj('NotificationService', ['success', 'error', 'warning', 'info']);
    authSpy = jasmine.createSpyObj('AuthService', ['logout']);
    routerSpy = jasmine.createSpyObj('Router', ['navigate'], { url: '/skills' });

    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(withInterceptorsFromDi()),
        provideHttpClientTesting(),
        { provide: NotificationService, useValue: notifySpy },
        { provide: AuthService, useValue: authSpy },
        { provide: Router, useValue: routerSpy },
        { provide: HTTP_INTERCEPTORS, useClass: ErrorInterceptor, multi: true }
      ]
    });

    http = TestBed.inject(HttpClient);
    httpMock = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    httpMock.verify();
  });

  it('should show a friendly generic toast on 500 server errors and rethrow', () => {
    let caught: HttpErrorResponse | null = null;
    http.get('/api/skills').subscribe({
      error: (err: HttpErrorResponse) => { caught = err; }
    });

    httpMock.expectOne('/api/skills').flush(
      { message: 'NullPointerException at line 42' },
      { status: 500, statusText: 'Internal Server Error' }
    );

    expect(caught).toBeTruthy();
    expect(notifySpy.error).toHaveBeenCalledWith(jasmine.stringContaining('Something went wrong on our side'));
  });

  it('should logout, notify warning, and redirect to /login with returnUrl on 401', () => {
    http.get('/api/profiles/me').subscribe({ error: () => undefined });

    httpMock.expectOne('/api/profiles/me').flush({}, { status: 401, statusText: 'Unauthorized' });

    expect(authSpy.logout).toHaveBeenCalledTimes(1);
    expect(notifySpy.warning).toHaveBeenCalledWith(jasmine.stringContaining('session has expired'));
    expect(routerSpy.navigate).toHaveBeenCalledWith(['/login'], { queryParams: { returnUrl: '/skills' } });
  });

  it('should show error toast on 403 Forbidden', () => {
    http.delete('/api/skills/1').subscribe({ error: () => undefined });

    httpMock.expectOne('/api/skills/1').flush(
      { message: 'Admin role required' },
      { status: 403, statusText: 'Forbidden' }
    );

    expect(notifySpy.error).toHaveBeenCalledWith('Admin role required');
  });

  it('should show unreachable toast on network error (status 0)', () => {
    http.get('/api/skills').subscribe({ error: () => undefined });

    httpMock.expectOne('/api/skills').error(new ProgressEvent('error'));

    expect(notifySpy.error).toHaveBeenCalledWith(jasmine.stringContaining('Unable to reach the server'));
  });

  it('should NOT show a toast for 400 or 409 client errors so features handle them inline', () => {
    http.post('/api/skills', { name: '' }).subscribe({ error: () => undefined });
    httpMock.expectOne('/api/skills').flush({ message: 'Invalid' }, { status: 400, statusText: 'Bad Request' });

    http.post('/api/skills', { name: 'Java' }).subscribe({ error: () => undefined });
    httpMock.expectOne('/api/skills').flush({ message: 'Duplicate' }, { status: 409, statusText: 'Conflict' });

    expect(notifySpy.error).not.toHaveBeenCalled();
    expect(notifySpy.warning).not.toHaveBeenCalled();
  });

  it('should skip login/register endpoints even on 401 or 500', () => {
    http.post('/api/auth/login', {}).subscribe({ error: () => undefined });
    httpMock.expectOne('/api/auth/login').flush({}, { status: 401, statusText: 'Unauthorized' });

    expect(authSpy.logout).not.toHaveBeenCalled();
    expect(notifySpy.warning).not.toHaveBeenCalled();
    expect(routerSpy.navigate).not.toHaveBeenCalled();
  });

  it('should NOT logout on 401 INVALID_TOTP_CODE from /api/auth/totp/confirm', () => {
    http.post('/api/auth/totp/confirm', { code: '000000' }).subscribe({ error: () => undefined });
    httpMock.expectOne('/api/auth/totp/confirm').flush(
      { code: 'INVALID_TOTP_CODE', message: 'Invalid TOTP code' },
      { status: 401, statusText: 'Unauthorized' }
    );

    expect(authSpy.logout).not.toHaveBeenCalled();
    expect(notifySpy.warning).not.toHaveBeenCalled();
    expect(routerSpy.navigate).not.toHaveBeenCalled();
  });

  it('should skip toast when SKIP_ERROR_TOAST context token is set', () => {
    http.get('/api/skills', {
      context: new HttpContext().set(SKIP_ERROR_TOAST, true)
    }).subscribe({ error: () => undefined });

    httpMock.expectOne('/api/skills').flush({}, { status: 500, statusText: 'Server Error' });
    expect(notifySpy.error).not.toHaveBeenCalled();
  });
});
