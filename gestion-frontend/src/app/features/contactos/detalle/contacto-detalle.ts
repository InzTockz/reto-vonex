import { DatePipe } from '@angular/common';
import { Component, inject, input, OnInit, signal } from '@angular/core';
import { Router, RouterLink } from '@angular/router';
import { AuthService } from '../../../core/auth/auth.service';
import { leerErrorApi } from '../../../core/http/error-api';
import { Contacto } from '../contacto.model';
import { ContactoService } from '../contacto.service';

@Component({
  selector: 'app-contacto-detalle',
  imports: [RouterLink, DatePipe],
  templateUrl: './contacto-detalle.html',
  styleUrl: './contacto-detalle.css',
})
export class ContactoDetalle implements OnInit {
  private readonly contactoService = inject(ContactoService);
  private readonly router = inject(Router);
  protected readonly authService = inject(AuthService);

  /** Parámetro :id de la ruta. */
  readonly id = input.required<string>();

  protected readonly contacto = signal<Contacto | null>(null);
  protected readonly mensajeError = signal<string | null>(null);
  protected readonly eliminando = signal(false);

  ngOnInit(): void {
    this.contactoService.obtener(Number(this.id())).subscribe({
      next: (contacto) => this.contacto.set(contacto),
      error: (error: unknown) => this.mensajeError.set(leerErrorApi(error).mensaje),
    });
  }

  protected eliminar(contacto: Contacto): void {
    const confirmado = confirm(
      `¿Eliminar a ${contacto.nombres} ${contacto.apellidos}? Esta acción no se puede deshacer.`,
    );
    if (!confirmado) {
      return;
    }
    this.eliminando.set(true);
    this.contactoService.eliminar(contacto.idContacto).subscribe({
      next: () => void this.router.navigateByUrl('/contactos'),
      error: (error: unknown) => {
        this.mensajeError.set(leerErrorApi(error).mensaje);
        this.eliminando.set(false);
      },
    });
  }
}
