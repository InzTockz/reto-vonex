import { Component, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router } from '@angular/router';
import { AuthService } from '../../../core/auth/auth.service';
import { leerErrorApi } from '../../../core/http/error-api';

@Component({
  selector: 'app-login',
  imports: [ReactiveFormsModule],
  templateUrl: './login.html',
  styleUrl: './login.css',
})
export class Login {
  private readonly authService = inject(AuthService);
  private readonly router = inject(Router);

  protected readonly formulario = inject(FormBuilder).nonNullable.group({
    username: ['', Validators.required],
    password: ['', Validators.required],
  });
  protected readonly enviando = signal(false);
  protected readonly mensajeError = signal<string | null>(null);

  protected iniciarSesion(): void {
    if (this.formulario.invalid) {
      this.formulario.markAllAsTouched();
      return;
    }
    this.enviando.set(true);
    this.mensajeError.set(null);

    const { username, password } = this.formulario.getRawValue();
    this.authService.login(username.trim(), password).subscribe({
      next: () => void this.router.navigateByUrl('/contactos'),
      error: (error: unknown) => {
        this.mensajeError.set(leerErrorApi(error).mensaje);
        this.enviando.set(false);
      },
    });
  }
}
