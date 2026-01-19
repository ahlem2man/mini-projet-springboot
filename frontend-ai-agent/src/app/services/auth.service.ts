import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable, tap } from 'rxjs';

@Injectable({
  providedIn: 'root'
})
export class AuthService {
  // URL du Auth Service (port actuel: 8081)
  private readonly AUTH_API = 'http://localhost:8081/auth';

  constructor(private http: HttpClient) {}

  /**
   * Envoie le login/password au backend (Point 4.1 & 4.4)
   */
  login(credentials: any): Observable<any> {
    return this.http.post<any>(`${this.AUTH_API}/login`, credentials).pipe(
      tap(response => {
        if (response && response.token) {
          // On sauvegarde le token pour les futures requêtes
          this.saveToken(response.token);
        }
      })
    );
  }

  /**
   * Stockage du Token JWT (Point 5.4 - Stateless)
   */
  private saveToken(token: string): void {
    localStorage.setItem('jwt_token', token);
  }

  /**
   * Récupération du Token pour l'intercepteur
   */
  getToken(): string | null {
    return localStorage.getItem('jwt_token');
  }

  /**
   * Vérifie si l'utilisateur est connecté
   */
  isLoggedIn(): boolean {
    return !!this.getToken();
  }

  /**
   * Déconnexion (Suppression du token)
   */
  logout(): void {
    localStorage.removeItem('jwt_token');
  }
}