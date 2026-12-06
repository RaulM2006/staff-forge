import { HttpErrorResponse } from '@angular/common/http';

import {
  defaultMessageForStatus,
  extractErrorMessage,
  isGloballyHandledError
} from './http-error.util';

describe('http-error.util', () => {
  describe('isGloballyHandledError', () => {
    it('should return true for 0, 401, 403, and 5xx', () => {
      expect(isGloballyHandledError(new HttpErrorResponse({ status: 0 }))).toBeTrue();
      expect(isGloballyHandledError(new HttpErrorResponse({ status: 401 }))).toBeTrue();
      expect(isGloballyHandledError(new HttpErrorResponse({ status: 403 }))).toBeTrue();
      expect(isGloballyHandledError(new HttpErrorResponse({ status: 500 }))).toBeTrue();
      expect(isGloballyHandledError(new HttpErrorResponse({ status: 503 }))).toBeTrue();
    });

    it('should return false for 400, 404, 409 and non-HTTP errors', () => {
      expect(isGloballyHandledError(new HttpErrorResponse({ status: 400 }))).toBeFalse();
      expect(isGloballyHandledError(new HttpErrorResponse({ status: 404 }))).toBeFalse();
      expect(isGloballyHandledError(new HttpErrorResponse({ status: 409 }))).toBeFalse();
      expect(isGloballyHandledError(new Error('Plain error'))).toBeFalse();
    });
  });

  describe('extractErrorMessage', () => {
    it('should prefer body.message when present', () => {
      const err = new HttpErrorResponse({
        status: 409,
        error: { message: 'Skill already exists' }
      });
      expect(extractErrorMessage(err, 'Fallback')).toBe('Skill already exists');
    });

    it('should join fieldErrors when body.message is absent', () => {
      const err = new HttpErrorResponse({
        status: 400,
        error: {
          error: 'Validation failed',
          fieldErrors: { name: 'Name is required', capacity: 'Must be <= 100' }
        }
      });
      expect(extractErrorMessage(err, 'Fallback')).toBe('Name is required Must be <= 100');
    });

    it('should ignore HTML error pages and return fallback', () => {
      const err = new HttpErrorResponse({
        status: 502,
        error: '<html><body>Bad Gateway</body></html>'
      });
      expect(extractErrorMessage(err, 'Fallback')).toBe('Fallback');
    });

    it('should return fallback for non-HTTP errors', () => {
      expect(extractErrorMessage(new Error('Oops'), 'Fallback')).toBe('Fallback');
    });
  });

  describe('defaultMessageForStatus', () => {
    it('should return friendly messages for common statuses', () => {
      expect(defaultMessageForStatus(0)).toContain('Unable to reach the server');
      expect(defaultMessageForStatus(400)).toContain('invalid');
      expect(defaultMessageForStatus(401)).toContain('session has expired');
      expect(defaultMessageForStatus(403)).toContain('permission');
      expect(defaultMessageForStatus(500)).toContain('Something went wrong');
    });
  });
});
