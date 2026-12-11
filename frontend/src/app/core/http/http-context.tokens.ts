import { HttpContext, HttpContextToken } from '@angular/common/http';

/** When true, the request does not trigger the global loading bar (e.g. background polling). */
export const SKIP_GLOBAL_LOADING = new HttpContextToken<boolean>(() => false);

/** When true, the ErrorInterceptor will not show a toast for this request's failure. */
export const SKIP_ERROR_TOAST = new HttpContextToken<boolean>(() => false);

/** Helper: `http.get(url, { context: silentRequest() })` */
export function silentRequest(): HttpContext {
  return new HttpContext().set(SKIP_GLOBAL_LOADING, true).set(SKIP_ERROR_TOAST, true);
}
