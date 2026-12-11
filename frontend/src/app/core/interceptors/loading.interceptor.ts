import { HttpEvent, HttpHandler, HttpInterceptor, HttpRequest } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { finalize } from 'rxjs/operators';

import { SKIP_GLOBAL_LOADING } from '../http/http-context.tokens';
import { LoadingService } from '../services/loading.service';

/**
 * Increments the global loading counter for every outgoing request and decrements it
 * when the request completes, errors, or is cancelled (finalize covers all three).
 */
@Injectable()
export class LoadingInterceptor implements HttpInterceptor {
  private readonly loadingService = inject(LoadingService);

  intercept(req: HttpRequest<unknown>, next: HttpHandler): Observable<HttpEvent<unknown>> {
    if (req.context.get(SKIP_GLOBAL_LOADING)) {
      return next.handle(req);
    }

    this.loadingService.start();
    return next.handle(req).pipe(finalize(() => this.loadingService.stop()));
  }
}
