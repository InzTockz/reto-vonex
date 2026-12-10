import { Component, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { AuthService } from '../../auth/auth.service';

@Component({
  selector: 'app-encabezado',
  imports: [RouterLink],
  templateUrl: './encabezado.html',
  styleUrl: './encabezado.css',
})
export class Encabezado {
  protected readonly authService = inject(AuthService);
  protected readonly cerrandoSesion = signal(false);

  protected cerrarSesion(): void {
    this.cerrandoSesion.set(true);
    this.authService.logout().subscribe({ error: () => this.cerrandoSesion.set(false) });
  }
}
