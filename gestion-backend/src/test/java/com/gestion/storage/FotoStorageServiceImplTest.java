package com.gestion.storage;

import com.gestion.exception.ReglaNegocioException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Test unitario: sin Spring ni base de datos, solo una carpeta temporal. */
class FotoStorageServiceImplTest {

    static final byte[] JPEG = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 0, 0x10};
    static final byte[] PNG = {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 0, 0, 0, 0x0D};
    static final byte[] WEBP = {'R', 'I', 'F', 'F', 0x24, 0, 0, 0, 'W', 'E', 'B', 'P', 'V', 'P', '8', ' '};

    @TempDir
    Path carpetaTemporal;

    private FotoStorageServiceImpl fotoStorageService;

    @BeforeEach
    void crearServicio() throws Exception {
        fotoStorageService = new FotoStorageServiceImpl(carpetaTemporal.toString());
    }

    @Test
    void guardaJpegPngYWebpConNombreGeneradoYExtensionSegunSuContenido() {
        // El nombre original y la extensión engañosa ("foto.gif") se ignoran: manda el contenido.
        assertThat(guardar(JPEG, "foto.gif")).endsWith(".jpg");
        assertThat(guardar(PNG, "foto.gif")).endsWith(".png");
        assertThat(guardar(WEBP, "foto.gif")).endsWith(".webp");
        assertThat(carpetaTemporal.toFile().list()).hasSize(3);
    }

    @Test
    void elNombreGuardadoEsUnUuidYNoElNombreOriginal() {
        String nombreGuardado = guardar(PNG, "../../mi foto.png");
        assertThat(nombreGuardado).matches("^[0-9a-f\\-]{36}\\.png$");
    }

    @Test
    void rechazaUnArchivoQueNoEsImagenAunqueSeLlameJpg() {
        assertThatThrownBy(() -> guardar("no soy una imagen".getBytes(), "foto.jpg"))
                .isInstanceOf(ReglaNegocioException.class)
                .hasMessageContaining("solo JPG, PNG o WebP");
        assertThat(carpetaTemporal.toFile().list()).isEmpty();
    }

    @Test
    void rechazaFotosDeMasDe2Mb() {
        byte[] fotoGrande = new byte[(int) FotoStorageServiceImpl.TAMANIO_MAXIMO_BYTES + 1];
        System.arraycopy(JPEG, 0, fotoGrande, 0, JPEG.length);
        assertThatThrownBy(() -> guardar(fotoGrande, "grande.jpg"))
                .isInstanceOf(ReglaNegocioException.class)
                .hasMessageContaining("2 MB");
    }

    @Test
    void cargaLaFotoConSuTipoDeContenido() throws Exception {
        String nombre = guardar(PNG, "foto.png");
        FotoArchivo foto = fotoStorageService.cargar(nombre);
        assertThat(foto.tipoContenido()).isEqualTo(MediaType.IMAGE_PNG);
        assertThat(foto.contenido().getContentAsByteArray()).isEqualTo(PNG);
    }

    @Test
    void noPermiteSalirDeLaCarpetaDeFotos() throws Exception {
        Files.writeString(carpetaTemporal.getParent().resolve("secreto.txt"), "dato privado");
        assertThatThrownBy(() -> fotoStorageService.cargar("../secreto.txt"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void eliminarBorraElArchivoYNoFallaSiYaNoExiste() {
        String nombre = guardar(JPEG, "foto.jpg");
        fotoStorageService.eliminar(nombre);
        fotoStorageService.eliminar(nombre);
        assertThat(carpetaTemporal.toFile().list()).isEmpty();
    }

    private String guardar(byte[] contenido, String nombreOriginal) {
        return fotoStorageService.guardar(new MockMultipartFile("foto", nombreOriginal, "image/jpeg", contenido));
    }
}
