import { TestBed } from '@angular/core/testing';

import { LoadingService } from './loading.service';

describe('LoadingService', () => {
  let service: LoadingService;

  beforeEach(() => {
    TestBed.configureTestingModule({});
    service = TestBed.inject(LoadingService);
  });

  it('should start idle', () => {
    expect(service.isLoading()).toBeFalse();
    expect(service.pendingCount()).toBe(0);
  });

  it('should track concurrent requests and return to idle only when all complete', () => {
    service.start();
    service.start();

    expect(service.isLoading()).toBeTrue();
    expect(service.pendingCount()).toBe(2);

    service.stop();
    expect(service.isLoading()).toBeTrue();
    expect(service.pendingCount()).toBe(1);

    service.stop();
    expect(service.isLoading()).toBeFalse();
    expect(service.pendingCount()).toBe(0);
  });

  it('should never drop below zero on extra stop calls', () => {
    service.stop();
    expect(service.pendingCount()).toBe(0);
    expect(service.isLoading()).toBeFalse();
  });

  it('should reset pending count to zero', () => {
    service.start();
    service.start();
    service.reset();

    expect(service.pendingCount()).toBe(0);
    expect(service.isLoading()).toBeFalse();
  });
});
