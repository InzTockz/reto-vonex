import { Component, computed, DestroyRef, inject, input, OnInit, signal } from '@angular/core';
import { AbstractControl, FormArray, FormBuilder, FormControl, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { ErrorApi, leerErrorApi } from '../../../core/http/error-api';
import { Contacto, ContactoRequest, TipoContacto } from '../contacto.model';
import { ContactoService } from '../contacto.service';
import { MAXIMO_CORREOS, MAXIMO_TELEFONOS, PATRONES, sinRepetidos, validarFoto } from '../validaciones';

/** Una sola pantalla para crear (/contactos/nuevo) y editar (/contactos/:id/editar). */
@Component({
  selector: 'app-contacto-formulario',
  imports: [ReactiveFormsModule, RouterLink],
  templateUrl: './contacto-formulario.html',
  styleUrl: './contacto-formulario.css',
})
export class ContactoFormulario implements OnInit {
  private readonly contactoService = inject(ContactoService);
  private readonly router = inject(Router);
  private readonly formBuilder = inject(FormBuilder).nonNullable;

  /** Parámetro :id de la ruta. Solo existe al editar. */
  readonly id = input<string>();

  protected readonly MAXIMO_TELEFONOS = MAXIMO_TELEFONOS;
  protected readonly MAXIMO_CORREOS = MAXIMO_CORREOS;
  protected readonly esEdicion = computed(() => this.id() !== undefined);

  protected readonly formulario = this.formBuilder.group({
    nombres: ['', [Validators.required, Validators.minLength(2), Validators.maxLength(100), Validators.pattern(PATRONES.nombre)]],
    apellidos: ['', [Validators.required, Validators.minLength(2), Validators.maxLength(100), Validators.pattern(PATRONES.nombre)]],
    dni: ['', [Validators.required, Validators.pattern(PATRONES.dni)]],
    tipo: ['CLIENTE' as TipoContacto, Validators.required],
    telefonos: this.formBuilder.array([this.crearTelefono()], [sinRepetidos()]),
    correos: this.formBuilder.array([this.crearCorreo()], [sinRepetidos(true)]),
  });
  protected readonly telefonos = this.formulario.controls.telefonos;
  protected readonly correos = this.formulario.controls.correos;

  protected readonly foto = signal<File | null>(null);
  protected readonly vistaPreviaFoto = signal<string | null>(null);
  protected readonly errorFoto = signal<string | null>(null);

  protected readonly cargando = signal(false);
  protected readonly guardando = signal(false);
  protected readonly intentoGuardar = signal(false);
  protected readonly errorServidor = signal<ErrorApi | null>(null);
  protected readonly mensajesServidor = computed(() => Object.values(this.errorServidor()?.errores ?? {}));

  private urlVistaPreviaLocal: string | null = null;

  constructor() {
    // La vista previa local es un objeto en memoria del navegador: se libera al salir de la pantalla.
    inject(DestroyRef).onDestroy(() => this.liberarVistaPreviaLocal());
  }

  ngOnInit(): void {
    const id = this.id();
    if (id === undefined) {
      return;
    }
    this.cargando.set(true);
    this.contactoService.obtener(Number(id)).subscribe({
      next: (contacto) => {
        this.cargarEnFormulario(contacto);
        this.cargando.set(false);
      },
      error: (error: unknown) => {
        this.errorServidor.set(leerErrorApi(error));
        this.cargando.set(false);
      },
    });
  }

  protected mostrarError(control: AbstractControl): boolean {
    return control.invalid && (control.touched || this.intentoGuardar());
  }

  protected agregarTelefono(): void {
    if (this.telefonos.length < MAXIMO_TELEFONOS) {
      this.telefonos.push(this.crearTelefono());
    }
  }

  protected quitarTelefono(posicion: number): void {
    if (this.telefonos.length > 1) {
      this.telefonos.removeAt(posicion);
    }
  }

  protected agregarCorreo(): void {
    if (this.correos.length < MAXIMO_CORREOS) {
      this.correos.push(this.crearCorreo());
    }
  }

  protected quitarCorreo(posicion: number): void {
    if (this.correos.length > 1) {
      this.correos.removeAt(posicion);
    }
  }

  protected seleccionarFoto(campoArchivo: HTMLInputElement): void {
    const archivo = campoArchivo.files?.item(0) ?? null;
    if (!archivo) {
      return;
    }
    const error = validarFoto(archivo);
    if (error) {
      this.errorFoto.set(error);
      campoArchivo.value = '';
      return;
    }
    this.errorFoto.set(null);
    this.foto.set(archivo);
    this.liberarVistaPreviaLocal();
    this.urlVistaPreviaLocal = URL.createObjectURL(archivo);
    this.vistaPreviaFoto.set(this.urlVistaPreviaLocal);
  }

  protected guardar(): void {
    this.intentoGuardar.set(true);
    this.formulario.markAllAsTouched();
    if (!this.esEdicion() && !this.foto()) {
      this.errorFoto.set('La foto es obligatoria');
    }
    if (this.formulario.invalid || this.errorFoto()) {
      return;
    }

    const valores = this.formulario.getRawValue();
    const datos: ContactoRequest = {
      nombres: valores.nombres.trim(),
      apellidos: valores.apellidos.trim(),
      dni: valores.dni.trim(),
      tipo: valores.tipo,
      telefonos: valores.telefonos.map((telefono) => telefono.trim()),
      correos: valores.correos.map((correo) => correo.trim()),
    };
    const id = this.id();
    const foto = this.foto();
    const operacion =
      id !== undefined
        ? this.contactoService.actualizar(Number(id), datos, foto)
        : this.contactoService.crear(datos, foto as File);

    this.guardando.set(true);
    this.errorServidor.set(null);
    operacion.subscribe({
      next: (contacto) => void this.router.navigate(['/contactos', contacto.idContacto]),
      error: (error: unknown) => {
        this.errorServidor.set(leerErrorApi(error));
        this.guardando.set(false);
      },
    });
  }

  private cargarEnFormulario(contacto: Contacto): void {
    this.formulario.patchValue({
      nombres: contacto.nombres,
      apellidos: contacto.apellidos,
      dni: contacto.dni,
      tipo: contacto.tipo,
    });
    this.reemplazarElementos(this.telefonos, contacto.telefonos, (numero) => this.crearTelefono(numero));
    this.reemplazarElementos(this.correos, contacto.correos, (correo) => this.crearCorreo(correo));
    this.vistaPreviaFoto.set(contacto.fotoUrl);
  }

  private reemplazarElementos(
    lista: FormArray<FormControl<string>>,
    valores: string[],
    crearControl: (valor: string) => FormControl<string>,
  ): void {
    lista.clear();
    valores.forEach((valor) => lista.push(crearControl(valor)));
  }

  private crearTelefono(numero = ''): FormControl<string> {
    return this.formBuilder.control(numero, [Validators.required, Validators.pattern(PATRONES.celularPeru)]);
  }

  private crearCorreo(correo = ''): FormControl<string> {
    return this.formBuilder.control(correo, [
      Validators.required,
      Validators.maxLength(150),
      Validators.pattern(PATRONES.correo),
    ]);
  }

  private liberarVistaPreviaLocal(): void {
    if (this.urlVistaPreviaLocal) {
      URL.revokeObjectURL(this.urlVistaPreviaLocal);
      this.urlVistaPreviaLocal = null;
    }
  }
}
