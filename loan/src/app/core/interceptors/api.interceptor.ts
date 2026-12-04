import { HttpInterceptorFn } from '@angular/common/http';
import { environment } from '../../../environments/environment';

/**
 * Préfixe les URLs relatives avec environment.apiUrl (.../api/v1/loans).
 * Path vide → base exacte sans trailing slash (évite 404 Spring sur /loans/).
 */
export const apiInterceptor: HttpInterceptorFn = (req, next) => {
  if (req.url.startsWith('http://') || req.url.startsWith('https://')) {
    return next(req);
  }

  const path = req.url ?? '';
  const url = !path
    ? environment.apiUrl
    : path.startsWith('/')
      ? `${environment.apiUrl}${path}`
      : `${environment.apiUrl}/${path}`;

  // blob/arraybuffer (PDF, pièces jointes) : ne pas forcer Accept JSON → 406 Spring
  const binary =
    req.responseType === 'blob' || req.responseType === 'arraybuffer';

  const apiReq = req.clone({
    url,
    setHeaders: binary
      ? { Accept: 'application/pdf,application/octet-stream,*/*' }
      : { Accept: 'application/json' },
  });

  return next(apiReq);
};
