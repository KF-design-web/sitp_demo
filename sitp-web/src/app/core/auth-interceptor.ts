import { inject } from '@angular/core';
import {
  HttpErrorResponse,
  HttpInterceptorFn,
} from '@angular/common/http';
import { catchError, throwError } from 'rxjs';
import { API_URL } from './api-url';
import { SessionService } from './session.service';
import { SessionExpiredService } from './session-expired.service';
import { ServerErrorService } from './server-error.service';

export const authInterceptor: HttpInterceptorFn = (req, next) => {
  const session = inject(SessionService);
  const sessionExpired = inject(SessionExpiredService);
  const serverError = inject(ServerErrorService);

  const withCreds = req.url.startsWith(API_URL)
    ? req.clone({ withCredentials: true })
    : req;

  return next(withCreds).pipe(
    catchError((err: HttpErrorResponse) => {
      if (
        req.url.startsWith(API_URL) &&
        err.status === 401 &&
        !req.url.endsWith('/auth/login') &&
        !req.url.endsWith('/auth/me')
      ) {
        const hadUser = session.user() !== null;
        session.clear();
        if (hadUser) {
          sessionExpired.trigger();
        }
      }
      if (req.url.startsWith(API_URL) && err.status >= 500) {
        serverError.trigger();
      }
      return throwError(() => err);
    })
  );
};
