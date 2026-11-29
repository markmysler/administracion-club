package ar.edu.ub.club.compartido;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/**
 * Prueba de arquitectura: ninguna clase fuera de un paquete {@code ui} depende de un paquete {@code ui} (notas de
 * las Figuras 27, 28 y 30 del 07B; MODELO §12 punto 3). Revisa los fuentes de {@code src/main/java}: imports y
 * nombres calificados.
 *
 * <p>Casos de uso: ninguno (arquitectura)
 */
class ArquitecturaCapasTest {

    /** Referencia a un paquete {@code ui} del sistema. */
    private static final Pattern REFERENCIA_UI = Pattern.compile("ar\\.edu\\.ub\\.club\\.[a-z]+\\.ui\\.");

    /**
     * Ningún fuente fuera de {@code /ui/} referencia {@code ar.edu.ub.club.<modulo>.ui.}.
     *
     * <p>Casos de uso: ninguno (arquitectura)
     * @throws IOException si no se pueden leer los fuentes
     */
    @Test
    void ningunaClaseFueraDeUiDependeDeUi() throws IOException {
        Path raiz = Path.of("src", "main", "java", "ar", "edu", "ub", "club");
        List<String> violaciones;
        try (Stream<Path> fuentes = Files.walk(raiz)) {
            violaciones = fuentes
                    .filter(p -> p.toString().endsWith(".java"))
                    .filter(p -> !raiz.relativize(p).toString().replace('\\', '/').matches("[a-z]+/ui/.*"))
                    .filter(ArquitecturaCapasTest::referenciaUi)
                    .map(Path::toString)
                    .toList();
        }
        assertEquals(List.of(), violaciones);
    }

    /**
     * Indica si el fuente referencia un paquete {@code ui}.
     *
     * <p>Casos de uso: ninguno (arquitectura)
     * @param fuente archivo fuente
     * @return true si lo referencia
     */
    private static boolean referenciaUi(Path fuente) {
        try {
            return REFERENCIA_UI.matcher(Files.readString(fuente, StandardCharsets.UTF_8)).find();
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }
}
