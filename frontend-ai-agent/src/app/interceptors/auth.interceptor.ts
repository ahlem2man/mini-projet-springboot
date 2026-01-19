import { HttpInterceptorFn } from '@angular/common/http';

export const authInterceptor: HttpInterceptorFn = (req, next) => {
  // 1. Récupérer le token depuis le localStorage
  const token = localStorage.getItem('jwt_token');

  // 2. Si le token existe, on clone la requête pour ajouter le header Authorization
  // On ne modifie pas la requête originale (immutabilité)
  if (token) {
    const cloned = req.clone({
      setHeaders: {
        Authorization: `Bearer ${token}` // Format standard JWT (Point 5.4)
      }
    });
    return next(cloned);
  }

  // 3. Si pas de token (ex: page de login), on laisse passer la requête normale
  return next(req);
};