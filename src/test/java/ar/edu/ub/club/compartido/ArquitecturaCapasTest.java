package ar.edu.ub.club.compartido;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/**
 * Pruebas de arquitectura sobre los fuentes de {@code src/main/java} (imports y nombres calificados):
 * <ul>
 *   <li>ninguna clase fuera de un paquete {@code ui} depende de un paquete {@code ui} (notas de las Figuras 27, 28 y
 *   30 del 07B; MODELO §12 punto 3);</li>
 *   <li>el grafo de dependencias entre módulos de la capa de dominio no tiene ciclos (regla 5 del 04B; MODELO §12
 *   punto 2, opción A). Una clase de {@code <modulo>/dominio} depende del módulo B si referencia
 *   {@code ar.edu.ub.club.B.} (cualquier capa); {@code compartido} no cuenta porque no depende de ningún módulo.</li>
 * </ul>
 *
 * <p>Casos de uso: ninguno (arquitectura)
 */
class ArquitecturaCapasTest {

    /** Raíz de los fuentes del sistema. */
    private static final Path RAIZ = Path.of("src", "main", "java", "ar", "edu", "ub", "club");

    /** Referencia a un paquete {@code ui} del sistema. */
    private static final Pattern REFERENCIA_UI = Pattern.compile("ar\\.edu\\.ub\\.club\\.[a-z]+\\.ui\\.");

    /** Referencia a un módulo del sistema (grupo 1: nombre del módulo). */
    private static final Pattern REFERENCIA_MODULO = Pattern.compile("ar\\.edu\\.ub\\.club\\.([a-z]+)\\.");

    /**
     * Ningún fuente fuera de {@code /ui/} referencia {@code ar.edu.ub.club.<modulo>.ui.}.
     *
     * <p>Casos de uso: ninguno (arquitectura)
     * @throws IOException si no se pueden leer los fuentes
     */
    @Test
    void ningunaClaseFueraDeUiDependeDeUi() throws IOException {
        List<String> violaciones;
        try (Stream<Path> fuentes = Files.walk(RAIZ)) {
            violaciones = fuentes
                    .filter(p -> p.toString().endsWith(".java"))
                    .filter(p -> !relativa(p).matches("[a-z]+/ui/.*"))
                    .filter(p -> REFERENCIA_UI.matcher(leer(p)).find())
                    .map(Path::toString)
                    .toList();
        }
        assertEquals(List.of(), violaciones);
    }

    /**
     * El grafo de módulos de la capa de dominio es acíclico (antes de la 7.0 tenía la componente
     * {cuotas, pagos, socios, grupos} con cuatro ciclos). Si falla, el mensaje lista un ciclo encontrado.
     *
     * <p>Casos de uso: ninguno (arquitectura)
     * @throws IOException si no se pueden leer los fuentes
     */
    @Test
    void elDominioNoTieneCiclosEntreModulos() throws IOException {
        Map<String, Set<String>> grafo = grafoDeDominio();
        assertEquals(List.of(), cicloEn(grafo), "ciclo en el grafo de dominio " + grafo);
    }

    /**
     * Arma el grafo módulo → módulos que referencian las clases de {@code <modulo>/dominio}.
     *
     * <p>Casos de uso: ninguno (arquitectura)
     * @return grafo ordenado
     * @throws IOException si no se pueden leer los fuentes
     */
    static Map<String, Set<String>> grafoDeDominio() throws IOException {
        Map<String, Set<String>> grafo = new TreeMap<>();
        try (Stream<Path> fuentes = Files.walk(RAIZ)) {
            for (Path p : fuentes.filter(f -> f.toString().endsWith(".java")).toList()) {
                String relativa = relativa(p);
                if (!relativa.matches("[a-z]+/dominio/.*")) {
                    continue;
                }
                String origen = relativa.substring(0, relativa.indexOf('/'));
                Set<String> destinos = grafo.computeIfAbsent(origen, k -> new TreeSet<>());
                Matcher m = REFERENCIA_MODULO.matcher(leer(p));
                while (m.find()) {
                    String destino = m.group(1);
                    if (!destino.equals(origen) && !destino.equals("compartido")) {
                        destinos.add(destino);
                    }
                }
            }
        }
        return grafo;
    }

    /**
     * Busca un ciclo con una búsqueda en profundidad.
     *
     * <p>Casos de uso: ninguno (arquitectura)
     * @param grafo grafo de módulos
     * @return módulos del primer ciclo encontrado (el primero se repite al final) o lista vacía
     */
    static List<String> cicloEn(Map<String, Set<String>> grafo) {
        Map<String, Integer> estado = new TreeMap<>();
        for (String nodo : grafo.keySet()) {
            List<String> camino = new ArrayList<>();
            List<String> ciclo = visitar(nodo, grafo, estado, camino);
            if (!ciclo.isEmpty()) {
                return ciclo;
            }
        }
        return List.of();
    }

    /**
     * Paso recursivo de la búsqueda (0 sin visitar, 1 en el camino actual, 2 terminado).
     *
     * <p>Casos de uso: ninguno (arquitectura)
     * @param nodo nodo actual
     * @param grafo grafo
     * @param estado estado de cada nodo
     * @param camino camino desde la raíz
     * @return ciclo encontrado o lista vacía
     */
    private static List<String> visitar(String nodo, Map<String, Set<String>> grafo, Map<String, Integer> estado,
                                        List<String> camino) {
        int actual = estado.getOrDefault(nodo, 0);
        if (actual == 2) {
            return List.of();
        }
        if (actual == 1) {
            List<String> ciclo = new ArrayList<>(camino.subList(camino.indexOf(nodo), camino.size()));
            ciclo.add(nodo);
            return ciclo;
        }
        estado.put(nodo, 1);
        camino.add(nodo);
        for (String vecino : grafo.getOrDefault(nodo, Set.of())) {
            List<String> ciclo = visitar(vecino, grafo, estado, camino);
            if (!ciclo.isEmpty()) {
                return ciclo;
            }
        }
        camino.remove(camino.size() - 1);
        estado.put(nodo, 2);
        return List.of();
    }

    /**
     * Ningún literal de texto del código (mensajes, rótulos, ayudas) muestra códigos internos de casos de uso
     * («CU-08»): el usuario no los conoce (decisión del usuario sobre P-35, MODELO §12.3). Revisa las líneas de código,
     * no los comentarios ni el Javadoc.
     *
     * <p>Casos de uso: todos
     * @throws IOException si no se pueden leer los fuentes
     */
    @Test
    void ningunTextoVisibleMuestraCodigosDeCasoDeUso() throws IOException {
        Pattern literalConCodigo = Pattern.compile("\"(?:\\\\.|[^\"\\\\])*CU-\\d+(?:\\\\.|[^\"\\\\])*\"");
        List<String> violaciones = new ArrayList<>();
        try (Stream<Path> fuentes = Files.walk(RAIZ)) {
            for (Path p : fuentes.filter(f -> f.toString().endsWith(".java")).toList()) {
                List<String> lineas = leer(p).lines().toList();
                for (int i = 0; i < lineas.size(); i++) {
                    String codigo = lineas.get(i).strip();
                    if (codigo.startsWith("*") || codigo.startsWith("/*") || codigo.startsWith("//")) {
                        continue;
                    }
                    if (literalConCodigo.matcher(codigo).find()) {
                        violaciones.add(relativa(p) + ":" + (i + 1));
                    }
                }
            }
        }
        assertEquals(List.of(), violaciones);
    }

    /**
     * La búsqueda de ciclos detecta uno conocido (control de la propia prueba).
     *
     * <p>Casos de uso: ninguno (arquitectura)
     */
    @Test
    void laBusquedaDetectaUnCiclo() {
        Map<String, Set<String>> grafo = new TreeMap<>(Map.of("cuotas", Set.of("pagos"), "pagos", Set.of("cuotas")));
        assertEquals(List.of("cuotas", "pagos", "cuotas"), cicloEn(grafo));
    }

    /**
     * Ruta relativa a la raíz con barras normales.
     *
     * <p>Casos de uso: ninguno (arquitectura)
     * @param fuente archivo
     * @return ruta relativa
     */
    private static String relativa(Path fuente) {
        return RAIZ.relativize(fuente).toString().replace('\\', '/');
    }

    /**
     * Lee un fuente.
     *
     * <p>Casos de uso: ninguno (arquitectura)
     * @param fuente archivo
     * @return contenido
     */
    private static String leer(Path fuente) {
        try {
            return Files.readString(fuente, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }
}
