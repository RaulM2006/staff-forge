import { Injectable, computed, signal } from '@angular/core';

/**
 * Tracks the number of in-flight HTTP requests.
 * Driven automatically by the LoadingInterceptor; consumed by the global progress bar.
 */
@Injectable({ providedIn: 'root' })
export class LoadingService {
  private readonly activeRequests = signal(0);

  /** True while at least one tracked HTTP request is pending. */
  readonly isLoading = computed(() => this.activeRequests() > 0);

  /** Number of tracked requests currently pending. */
  readonly pendingCount = this.activeRequests.asReadonly();

  start(): void {
    this.activeRequests.update((count) => count + 1);
  }

  stop(): void {
    this.activeRequests.update((count) => Math.max(0, count - 1));
  }

  reset(): void {
    this.activeRequests.set(0);
  }
}
