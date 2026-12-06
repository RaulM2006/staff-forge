import { HttpEvent, HttpHandler, HttpInterceptor, HttpRequest } from '@angular/common/http';
import { Injectable } from '@angular/core';
import { Observable } from 'rxjs';

@Injectable()
export class BaseUrlInterceptor implements HttpInterceptor {
  private readonly backendOrigin = 'http://localhost:8080';

  intercept(req: HttpRequest<unknown>, next: HttpHandler): Observable<HttpEvent<unknown>> {
    if (req.url.startsWith('/api')) {
      const apiReq = req.clone({
        url: `${this.backendOrigin}${req.url}`
      });
      return next.handle(apiReq);
    }

    return next.handle(req);
  }
}