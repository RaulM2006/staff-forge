import { HTTP_INTERCEPTORS, HttpClient, HttpContext, provideHttpClient, withInterceptorsFromDi } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';

import { SKIP_GLOBAL_LOADING } from '../http/http-context.tokens';
import { LoadingService } from '../services/loading.service';
import { LoadingInterceptor } from './loading.interceptor';

describe('LoadingInterceptor', () => {
  let http: HttpClient;
  let httpMock: HttpTestingController;
  let loadingService: LoadingService;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(withInterceptorsFromDi()),
        provideHttpClientTesting(),
        { provide: HTTP_INTERCEPTORS, useClass: LoadingInterceptor, multi: true }
      ]
    });

    http = TestBed.inject(HttpClient);
    httpMock = TestBed.inject(HttpTestingController);
    loadingService = TestBed.inject(LoadingService);
  });

  afterEach(() => {
    httpMock.verify();
  });

  it('should toggle LoadingService around successful HTTP requests', () => {
    expect(loadingService.isLoading()).toBeFalse();

    http.get('/api/skills').subscribe();
    expect(loadingService.isLoading()).toBeTrue();
    expect(loadingService.pendingCount()).toBe(1);

    httpMock.expectOne('/api/skills').flush([]);
    expect(loadingService.isLoading()).toBeFalse();
    expect(loadingService.pendingCount()).toBe(0);
  });

  it('should decrement LoadingService even when HTTP request errors', () => {
    http.get('/api/skills').subscribe({ error: () => undefined });
    expect(loadingService.isLoading()).toBeTrue();

    httpMock.expectOne('/api/skills').flush('Boom', { status: 500, statusText: 'Server Error' });
    expect(loadingService.isLoading()).toBeFalse();
  });

  it('should skip tracking when SKIP_GLOBAL_LOADING context token is set', () => {
    http.get('/api/health', {
      context: new HttpContext().set(SKIP_GLOBAL_LOADING, true)
    }).subscribe();

    expect(loadingService.isLoading()).toBeFalse();
    httpMock.expectOne('/api/health').flush({ status: 'ok' });
    expect(loadingService.isLoading()).toBeFalse();
  });
});
