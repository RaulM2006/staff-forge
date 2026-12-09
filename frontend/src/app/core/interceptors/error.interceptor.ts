import {
  HttpErrorResponse,
  HttpEvent,
  HttpHandler,
  HttpInterceptor,
  HttpRequest
} from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Router } from '@angular/router';
import { Observable, throwError } from 'rxjs';
import { catchError } from 'rxjs/operators';

import { SKIP_ERROR_TOAST } from '../http/http-context.tokens';
import { defaultMessageForStatus, extractErrorMessage } from '../http/http-error.util';
import { AuthService } from '../services/auth.service';
import { NotificationService } from '../services/notification.service';

const AUTH_ENDPOINTS = ['/api/auth/login', '/api/auth/register'];

/**
 * Centralized HTTP error handling.
 *
 *  - 0    → "server unreachable" toast
 *  - 401  → clears the session, toast, redirect to /login (keeps returnUrl)
 *  - 403  → "no permission" toast
 *  - 5xx  → generic server error toast
 *  - 4xx  → re-thrown untouched so the feature can show contextual / inline messages
 *
 * Login & register requests are skipped entirely: the login page renders its own inline errors.
 * The error is ALWAYS re-thrown so components can reset their local state (spinners, buttons).
 */
@Injectable()
export class ErrorInterceptor implements HttpInterceptor {
  private readonly notify = inject(NotificationService);
  private readonly authService = inject(AuthService);
  private readonly router = inject(Router);

  intercept(req: HttpRequest<unknown>, next: HttpHandler): Observable<HttpEvent<unknown>> {
    return next.handle(req).pipe(
      catchError((error: unknown) => {
        if (error instanceof HttpErrorResponse) {
          this.handle(req, error);
        }
        return throwError(() => error);
      })
    );
  }

  private handle(req: HttpRequest<unknown>, error: HttpErrorResponse): void {
    const isAuthEndpoint = AUTH_ENDPOINTS.some((url) => req.url.includes(url));
    if (isAuthEndpoint || req.context.get(SKIP_ERROR_TOAST)) {
      return;
    }

    const status = error.status;

    if (status === 401) {
      // An invalid 6-digit code during 2FA confirmation returns 401 with INVALID_TOTP_CODE;
      // do not log the user out — let the 2FA setup screen display an inline error.
      if (error.error?.code === 'INVALID_TOTP_CODE' && req.url.includes('/api/auth/totp/confirm')) {
        return;
      }

      this.authService.logout();
      this.notify.warning(defaultMessageForStatus(401));
      const returnUrl = this.router.url && !this.router.url.startsWith('/login') ? this.router.url : undefined;
      this.router.navigate(['/login'], returnUrl ? { queryParams: { returnUrl } } : undefined);
      return;
    }

    if (status === 0) {
      this.notify.error(defaultMessageForStatus(0));
      return;
    }

    if (status === 403) {
      this.notify.error(extractErrorMessage(error, defaultMessageForStatus(403)));
      return;
    }

    if (status >= 500) {
      // Never surface raw server internals for 5xx — use a friendly generic message.
      this.notify.error(defaultMessageForStatus(status));
    }
  }
}
