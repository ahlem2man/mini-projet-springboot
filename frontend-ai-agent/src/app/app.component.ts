import { Component } from '@angular/core';
import { CommonModule } from '@angular/common'; // Requis pour le *ngIf
import { RouterOutlet, Router } from '@angular/router'; // Requis pour <router-outlet>
import { AuthService } from './services/auth.service';

@Component({
  selector: 'app-root',
  standalone: true,
  // On importe CommonModule pour utiliser *ngIf dans le HTML
  imports: [CommonModule, RouterOutlet], 
  templateUrl: './app.component.html',
  styleUrls: ['./app.component.css']
})
export class AppComponent {
  
  // On met le service en "public" pour que le HTML puisse y accéder
  constructor(public authService: AuthService, private router: Router) {}

  onLogout() {
    this.authService.logout(); // Supprime le token
    this.router.navigate(['/login']); // Redirige vers la connexion
  }
}