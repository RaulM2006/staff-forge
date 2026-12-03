import { HttpErrorResponse } from '@angular/common/http';

/**
 * Errors that the global ErrorInterceptor already reports with a toast.
 * Feature components should NOT show an additional toast for these, to avoid duplicates:
 *  - 0   : network / server unreachable
 *  - 401 : session expired (user is redirected to /login)
 *  - 403 : insufficient permissions
 *  - 5xx : server errors
 *
 * Client errors (400, 404, 409, 422) are left to the feature, which knows the context
 * (inline form validation, specific messages, etc.).
 */
export function isGloballyHandledError(error: unknown): boolean {
  if (!(error instanceof HttpErrorResponse)) {
    return false;
  }
  return error.status === 0 || error.status === 401 || error.status === 403 || error.status >= 500;
}

/**
 * Extracts a human-readable message from a backend error response.
 *
 * Supports the StaffForge backend shapes:
 *  - `{ message: string }`
 *  - `{ error: 'Validation failed', fieldErrors: { field: message } }`
 */
export function extractErrorMessage(error: unknown, fallback: string): string {
  if (!(error instanceof HttpErrorResponse)) {
    return fallback;
  }

  const body = error.error;

  if (body && typeof body === 'object') {
    if (typeof body.message === 'string' && body.message.trim()) {
      return body.message;
    }

    if (body.fieldErrors && typeof body.fieldErrors === 'object') {
      const messages = Object.values(body.fieldErrors).filter(
        (value): value is string => typeof value === 'string' && value.trim().length > 0
      );
      if (messages.length > 0) {
        return messages.join(' ');
      }
    }
  }

  if (typeof body === 'string' && body.trim() && !body.trim().startsWith('<')) {
    return body;
  }

  return fallback;
}

/** Default user-facing message per HTTP status, used by the global ErrorInterceptor. */
export function defaultMessageForStatus(status: number): string {
  if (status === 0) {
    return 'Unable to reach the server. Please check your connection and try again.';
  }
  if (status === 400) {
    return 'The request was invalid. Please review the data and try again.';
  }
  if (status === 401) {
    return 'Your session has expired. Please sign in again.';
  }
  if (status === 403) {
    return 'You do not have permission to perform this action.';
  }
  if (status === 404) {
    return 'The requested resource was not found.';
  }
  if (status === 409) {
    return 'This operation conflicts with existing data.';
  }
  if (status >= 500) {
    return 'Something went wrong on our side. Please try again in a moment.';
  }
  return 'An unexpected error occurred. Please try again.';
}
