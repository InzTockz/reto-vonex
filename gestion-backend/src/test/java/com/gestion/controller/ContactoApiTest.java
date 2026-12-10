package com.gestion.controller;

import com.gestion.dto.request.ContactoRequest;
import com.gestion.entity.TipoContacto;
import com.gestion.soporte.CsrfComoAngular;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.test.context.support.WithAnonymousUser;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockMultipartHttpServletRequestBuilder;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.endsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Recorre la API completa (controller → service → MySQL en Testcontainers → disco) como lo hará Angular. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@WithMockUser(username = "admin", roles = "ADMINISTRADOR")
class ContactoApiTest {

    private static final byte[] PNG = {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 0, 0, 0, 0x0D};
    private static final byte[] JPEG = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 0, 0x10};

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private JsonMapper jsonMapper;
    @Autowired
    private JdbcTemplate jdbcTemplate;
    @Value("${app.fotos.directorio}")
    private Path directorioFotos;

    @BeforeEach
    void limpiarDatos() throws IOException {
        jdbcTemplate.update("DELETE FROM tbl_contacto"); // teléfonos y correos se borran por ON DELETE CASCADE
        try (Stream<Path> archivos = Files.list(directorioFotos)) {
            for (Path archivo : archivos.toList()) {
                Files.delete(archivo);
            }
        }
    }

    // ---------- Crear ----------

    @Test
    void crearContactoValidoDevuelve201ConUbicacionYDatosNormalizados() throws Exception {
        ContactoRequest datos = new ContactoRequest("  Ana   María ", "Pérez  Soto", "01234567", TipoContacto.CLIENTE,
                List.of("987654321"), List.of("ANA@Correo.PE"));

        crear(datos, foto(PNG))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", containsString("/api/contactos/")))
                .andExpect(jsonPath("$.nombres").value("Ana María"))
                .andExpect(jsonPath("$.apellidos").value("Pérez Soto"))
                .andExpect(jsonPath("$.dni").value("01234567"))
                .andExpect(jsonPath("$.correos[0]").value("ana@correo.pe"))
                .andExpect(jsonPath("$.fotoUrl").value(containsString("/foto?v=")));

        assertThat(cantidadFotosEnDisco()).isEqualTo(1);
    }

    @Test
    void datosInvalidosDevuelven400ConUnMensajePorCampo() throws Exception {
        ContactoRequest datos = new ContactoRequest("Ana1", "Pérez", "123", TipoContacto.CLIENTE,
                List.of("812345678"), List.of("no-es-correo"));

        crear(datos, foto(PNG))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores.nombres").value("Los nombres solo pueden contener letras y espacios"))
                .andExpect(jsonPath("$.errores.dni").value("El DNI debe tener exactamente 8 dígitos"))
                .andExpect(jsonPath("$.errores['telefonos[0]']").exists())
                .andExpect(jsonPath("$.errores['correos[0]']").exists());

        assertThat(cantidadFotosEnDisco()).isZero();
    }

    @Test
    void debeTenerEntreUnoYCincoTelefonos() throws Exception {
        crear(conTelefonos(List.of()), foto(PNG))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores.telefonos").value("Debe registrar entre 1 y 5 teléfonos"));

        crear(conTelefonos(List.of("911111111", "922222222", "933333333", "944444444", "955555555", "966666666")),
                foto(PNG))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores.telefonos").value("Debe registrar entre 1 y 5 teléfonos"));
    }

    @Test
    void noSePermitenTelefonosNiCorreosRepetidos() throws Exception {
        crear(conTelefonos(List.of("987654321", "987654321")), foto(PNG))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("El teléfono 987654321 está repetido"));

        // Se comparan ya normalizados: mayúsculas y minúsculas cuentan como el mismo correo.
        ContactoRequest correosRepetidos = new ContactoRequest("Ana", "Pérez", "12345678", TipoContacto.CLIENTE,
                List.of("987654321"), List.of("Ana@correo.pe", "ana@correo.pe"));
        crear(correosRepetidos, foto(PNG))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("El correo ana@correo.pe está repetido"));
    }

    @Test
    void tipoDeContactoInexistenteEsRechazado() throws Exception {
        String json = """
                {"nombres":"Ana","apellidos":"Pérez","dni":"12345678","tipo":"OTRO",
                 "telefonos":["987654321"],"correos":["ana@correo.pe"]}""";
        MockMultipartFile partesDatos = new MockMultipartFile("datos", "", MediaType.APPLICATION_JSON_VALUE,
                json.getBytes(StandardCharsets.UTF_8));

        mockMvc.perform(multipart("/api/contactos").file(partesDatos).file(foto(PNG))
                        .with(CsrfComoAngular.token(mockMvc)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.estado").value(400));
    }

    @Test
    void elDniNoSePuedeRepetir() throws Exception {
        crear(datosValidos("12345678"), foto(PNG)).andExpect(status().isCreated());

        crear(datosValidos("12345678"), foto(PNG))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje").value("Ya existe un contacto con el DNI 12345678"));

        assertThat(cantidadFotosEnDisco()).isEqualTo(1);
    }

    @Test
    void laFotoEsObligatoriaAlCrear() throws Exception {
        crear(datosValidos("12345678"), null)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("La foto es obligatoria"));
    }

    @Test
    void unArchivoQueNoEsImagenEsRechazadoAunqueSeLlameJpg() throws Exception {
        MockMultipartFile archivoFalso = new MockMultipartFile("foto", "foto.jpg", "image/jpeg",
                "<script>alert(1)</script>".getBytes(StandardCharsets.UTF_8));

        crear(datosValidos("12345678"), archivoFalso)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("Formato de foto no permitido: solo JPG, PNG o WebP"));

        assertThat(cantidadFotosEnDisco()).isZero();
    }

    // ---------- Listar y buscar ----------

    @Test
    void buscaPorNombreSinImportarTildesYPorInicioDeDni() throws Exception {
        crear(contacto("Ana", "Pérez", "11111111"), foto(PNG));
        crear(contacto("Luis", "Perez Luna", "22222222"), foto(PNG));
        crear(contacto("Carla", "Rojas", "33333333"), foto(PNG));

        mockMvc.perform(get("/api/contactos").param("busqueda", "perez"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElementos").value(2));

        mockMvc.perform(get("/api/contactos").param("busqueda", "Carla Rojas"))
                .andExpect(jsonPath("$.totalElementos").value(1));

        mockMvc.perform(get("/api/contactos").param("busqueda", "3333"))
                .andExpect(jsonPath("$.totalElementos").value(1))
                .andExpect(jsonPath("$.contenido[0].dni").value("33333333"));
    }

    @Test
    void paginaYOrdenaPorApellidos() throws Exception {
        crear(contacto("Carla", "Rojas", "33333333"), foto(PNG));
        crear(contacto("Ana", "Álvarez", "11111111"), foto(PNG));
        crear(contacto("Luis", "Mendoza", "22222222"), foto(PNG));

        mockMvc.perform(get("/api/contactos").param("page", "0").param("size", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.contenido.length()").value(2))
                .andExpect(jsonPath("$.contenido[0].apellidos").value("Álvarez"))
                .andExpect(jsonPath("$.contenido[1].apellidos").value("Mendoza"))
                .andExpect(jsonPath("$.totalElementos").value(3))
                .andExpect(jsonPath("$.totalPaginas").value(2));
    }

    @Test
    void elTamanioDePaginaMaximoEs50() throws Exception {
        mockMvc.perform(get("/api/contactos").param("size", "51"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores.size").value("El tamaño de página máximo es 50"));
    }

    @Test
    @WithAnonymousUser
    void sinSesionNoSePuedeListar() throws Exception {
        mockMvc.perform(get("/api/contactos")).andExpect(status().isUnauthorized());
    }

    // ---------- Ver, editar, eliminar y foto ----------

    @Test
    void contactoInexistenteDevuelve404() throws Exception {
        mockMvc.perform(get("/api/contactos/999999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.mensaje").value("No existe el contacto 999999"));
    }

    @Test
    void editarSinFotoConservaLaFotoYReemplazaLosTelefonos() throws Exception {
        Long idContacto = crearYObtenerId(datosValidos("12345678"));
        String fotoUrlOriginal = obtenerCampo(idContacto, "fotoUrl");

        ContactoRequest cambios = new ContactoRequest("Ana", "Pérez", "12345678", TipoContacto.PROVEEDOR,
                List.of("911111111", "922222222"), List.of("ana@correo.pe"));
        editar(idContacto, cambios, null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tipo").value("PROVEEDOR"))
                .andExpect(jsonPath("$.telefonos.length()").value(2))
                .andExpect(jsonPath("$.fotoUrl").value(fotoUrlOriginal));
    }

    @Test
    void editarConFotoNuevaBorraLaAnteriorDelDisco() throws Exception {
        Long idContacto = crearYObtenerId(datosValidos("12345678"));
        String fotoUrlOriginal = obtenerCampo(idContacto, "fotoUrl");

        editar(idContacto, datosValidos("12345678"), foto(JPEG))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fotoUrl").value(org.hamcrest.Matchers.not(fotoUrlOriginal)));

        assertThat(cantidadFotosEnDisco()).isEqualTo(1);
    }

    @Test
    void noSePuedeEditarUsandoElDniDeOtroContacto() throws Exception {
        crearYObtenerId(datosValidos("11111111"));
        Long idSegundo = crearYObtenerId(datosValidos("22222222"));

        editar(idSegundo, datosValidos("11111111"), null)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje").value("Ya existe otro contacto con el DNI 11111111"));
    }

    @Test
    void laFotoSeEntregaConSuTipoDeContenidoYSinCacheCompartida() throws Exception {
        Long idContacto = crearYObtenerId(datosValidos("12345678"));

        mockMvc.perform(get("/api/contactos/{id}/foto", idContacto))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.IMAGE_PNG))
                .andExpect(content().bytes(PNG))
                .andExpect(header().string("Cache-Control", containsString("private")));
    }

    @Test
    void eliminarBorraElContactoYSuFoto() throws Exception {
        Long idContacto = crearYObtenerId(datosValidos("12345678"));

        mockMvc.perform(delete("/api/contactos/{id}", idContacto).with(CsrfComoAngular.token(mockMvc)))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/contactos/{id}", idContacto)).andExpect(status().isNotFound());
        assertThat(cantidadFotosEnDisco()).isZero();
    }

    @Test
    @WithMockUser(username = "ana", roles = "USUARIO")
    void unUsuarioSinRolAdministradorNoPuedeEliminar() throws Exception {
        Long idContacto = crearYObtenerId(datosValidos("12345678"));

        mockMvc.perform(delete("/api/contactos/{id}", idContacto).with(CsrfComoAngular.token(mockMvc)))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/contactos/{id}", idContacto)).andExpect(status().isOk());
    }

    // ---------- Ayudas ----------

    private ResultActions crear(ContactoRequest datos, MockMultipartFile foto) throws Exception {
        return enviar(multipart("/api/contactos"), datos, foto);
    }

    private ResultActions editar(Long idContacto, ContactoRequest datos, MockMultipartFile foto) throws Exception {
        return enviar(multipart(HttpMethod.PUT, "/api/contactos/{id}", idContacto), datos, foto);
    }

    /** Multipart igual al que enviará Angular: parte "datos" en JSON y parte "foto" con el archivo. */
    private ResultActions enviar(MockMultipartHttpServletRequestBuilder peticion, ContactoRequest datos,
                                 MockMultipartFile foto) throws Exception {
        peticion.file(new MockMultipartFile("datos", "", MediaType.APPLICATION_JSON_VALUE,
                jsonMapper.writeValueAsBytes(datos)));
        if (foto != null) {
            peticion.file(foto);
        }
        return mockMvc.perform(peticion.with(CsrfComoAngular.token(mockMvc)));
    }

    private Long crearYObtenerId(ContactoRequest datos) throws Exception {
        String respuesta = crear(datos, foto(PNG)).andExpect(status().isCreated())
                .andExpect(header().string("Location", endsWith("")))
                .andReturn().getResponse().getContentAsString();
        return jsonMapper.readTree(respuesta).get("idContacto").asLong();
    }

    private String obtenerCampo(Long idContacto, String campo) throws Exception {
        String respuesta = mockMvc.perform(get("/api/contactos/{id}", idContacto))
                .andReturn().getResponse().getContentAsString();
        return jsonMapper.readTree(respuesta).get(campo).asText();
    }

    private static MockMultipartFile foto(byte[] contenido) {
        return new MockMultipartFile("foto", "foto", "application/octet-stream", contenido);
    }

    private static ContactoRequest datosValidos(String dni) {
        return contacto("Ana", "Pérez", dni);
    }

    private static ContactoRequest contacto(String nombres, String apellidos, String dni) {
        return new ContactoRequest(nombres, apellidos, dni, TipoContacto.CLIENTE,
                List.of("987654321"), List.of("contacto" + dni + "@correo.pe"));
    }

    private static ContactoRequest conTelefonos(List<String> telefonos) {
        return new ContactoRequest("Ana", "Pérez", "12345678", TipoContacto.CLIENTE, telefonos,
                List.of("ana@correo.pe"));
    }

    private long cantidadFotosEnDisco() throws IOException {
        try (Stream<Path> archivos = Files.list(directorioFotos)) {
            return archivos.count();
        }
    }
}
