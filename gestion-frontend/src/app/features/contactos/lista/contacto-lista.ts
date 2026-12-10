import { Component, computed, inject, signal } from '@angular/core';
import { takeUntilDestroyed, toObservable, toSignal } from '@angular/core/rxjs-interop';
import { RouterLink } from '@angular/router';
import { catchError, debounceTime, distinctUntilChanged, map, of, switchMap, tap } from 'rxjs';
import { AuthService } from '../../../core/auth/auth.service';
import { leerErrorApi } from '../../../core/http/error-api';
import { PaginaResponse } from '../../../core/modelos/pagina-response';
import { Contacto } from '../contacto.model';
import { ContactoService } from '../contacto.service';

const TAMANIO_PAGINA = 10;
const ESPERA_BUSQUEDA_MS = 300;

@Component({
  selector: 'app-contacto-lista',
  imports: [RouterLink],
  templateUrl: './contacto-lista.html',
  styleUrl: './contacto-lista.css',
})
export class ContactoLista {
  private readonly contactoService = inject(ContactoService);
  protected readonly authService = inject(AuthService);

  protected readonly textoBusqueda = signal('');
  protected readonly numeroPagina = signal(0);
  protected readonly resultado = signal<PaginaResponse<Contacto> | null>(null);
  protected readonly cargando = signal(true);
  protected readonly mensajeError = signal<string | null>(null);
  private readonly recargas = signal(0);

  /** Espera a que el usuario deje de escribir: una consulta por búsqueda, no una por tecla. */
  private readonly textoBusquedaConEspera = toSignal(
    toObservable(this.textoBusqueda).pipe(debounceTime(ESPERA_BUSQUEDA_MS), distinctUntilChanged()),
    { initialValue: '' },
  );

  protected readonly rangoMostrado = computed(() => {
    const pagina = this.resultado();
    if (!pagina || pagina.totalElementos === 0) {
      return '';
    }
    const desde = pagina.pagina * pagina.tamanio + 1;
    const hasta = desde + pagina.contenido.length - 1;
    return `Mostrando ${desde}–${hasta} de ${pagina.totalElementos}`;
  });

  constructor() {
    const consulta = computed(() => ({
      texto: this.textoBusquedaConEspera(),
      pagina: this.numeroPagina(),
      recarga: this.recargas(),
    }));

    // switchMap: si llega una consulta nueva antes de que responda la anterior, la anterior se cancela
    // (así una respuesta lenta y vieja nunca pisa a la más reciente).
    toObservable(consulta)
      .pipe(
        tap(() => this.cargando.set(true)),
        switchMap(({ texto, pagina }) =>
          this.contactoService.listar(texto, pagina, TAMANIO_PAGINA).pipe(
            map((respuesta) => ({ respuesta, error: null })),
            catchError((error: unknown) => of({ respuesta: null, error: leerErrorApi(error).mensaje })),
          ),
        ),
        takeUntilDestroyed(),
      )
      .subscribe(({ respuesta, error }) => {
        this.cargando.set(false);
        this.mensajeError.set(error);
        if (respuesta && respuesta.contenido.length === 0 && respuesta.pagina > 0) {
          // Se borró el último contacto de la última página: volver a la anterior.
          this.numeroPagina.update((pagina) => pagina - 1);
          return;
        }
        this.resultado.set(respuesta);
      });
  }

  protected buscar(texto: string): void {
    this.textoBusqueda.set(texto);
    this.numeroPagina.set(0);
  }

  protected cambiarPagina(desplazamiento: number): void {
    this.numeroPagina.update((pagina) => pagina + desplazamiento);
  }

  protected eliminar(contacto: Contacto): void {
    const confirmado = confirm(
      `¿Eliminar a ${contacto.nombres} ${contacto.apellidos}? Esta acción no se puede deshacer.`,
    );
    if (!confirmado) {
      return;
    }
    this.contactoService.eliminar(contacto.idContacto).subscribe({
      next: () => this.recargas.update((cantidad) => cantidad + 1),
      error: (error: unknown) => this.mensajeError.set(leerErrorApi(error).mensaje),
    });
  }

  protected iniciales(contacto: Contacto): string {
    return (contacto.nombres.charAt(0) + contacto.apellidos.charAt(0)).toUpperCase();
  }
}
