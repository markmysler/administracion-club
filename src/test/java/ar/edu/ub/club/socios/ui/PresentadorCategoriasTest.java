package ar.edu.ub.club.socios.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import ar.edu.ub.club.compartido.excepciones.ErrorNegocio;
import ar.edu.ub.club.socios.aplicacion.DatosCategoria;
import ar.edu.ub.club.socios.aplicacion.ServicioSocios;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * Prueba del presentador de P-10 con una {@code PantallaCategorias} falsa y la fachada como doble de Mockito
 * (flujo Categoría en uso) y de las reglas de formato del importe de {@code VistaCategorias}.
 *
 * <p>Casos de uso: CU-06
 */
class PresentadorCategoriasTest {

    /**
     * Pantalla falsa que registra los errores y si se volvió a marcar «Activa».
     *
     * <p>Casos de uso: CU-06
     */
    private static final class PantallaFalsa implements PantallaCategorias {

        /** Errores mostrados. */
        private final List<String> errores = new ArrayList<>();

        /** Si se volvió a marcar la casilla «Activa». */
        private boolean activaMarcada;

        /**
         * Ignora el listado.
         *
         * <p>Casos de uso: CU-06
         * @param filas filas
         */
        @Override
        public void mostrarCategorias(List<FilaCategoria> filas) {
        }

        /**
         * Ignora la edición.
         *
         * <p>Casos de uso: CU-06
         * @param datos datos
         * @param idCategoria categoría
         */
        @Override
        public void editar(DatosCategoria datos, Long idCategoria) {
        }

        /**
         * Registra que se volvió a marcar «Activa».
         *
         * <p>Casos de uso: CU-06
         */
        @Override
        public void marcarActiva() {
            activaMarcada = true;
        }

        /**
         * Registra un error.
         *
         * <p>Casos de uso: CU-06
         * @param mensaje mensaje
         */
        @Override
        public void mostrarError(String mensaje) {
            errores.add(mensaje);
        }

        /**
         * Ignora los mensajes.
         *
         * <p>Casos de uso: CU-06
         * @param mensaje mensaje
         */
        @Override
        public void mostrarMensaje(String mensaje) {
        }

        /**
         * Ignora la marca de campo (la casilla no muestra errores).
         *
         * <p>Casos de uso: CU-06
         * @param campo campo
         * @param mensaje mensaje
         */
        @Override
        public void marcarCampo(String campo, String mensaje) {
        }

        /**
         * Ignora la navegación.
         *
         * <p>Casos de uso: CU-06
         * @param ruta ruta
         */
        @Override
        public void navegarA(String ruta) {
        }
    }

    /**
     * Categoría en uso: muestra el mensaje y vuelve a marcar «Activa».
     *
     * <p>Casos de uso: CU-06
     */
    @Test
    void categoriaEnUsoVuelveAMarcarActiva() {
        ServicioSocios servicio = mock(ServicioSocios.class);
        when(servicio.modificarCategoria(eq(3L), any())).thenThrow(new ErrorNegocio("activa",
                "La categoría está asignada a 2 socio(s) activo(s): primero cambie la categoría de esos socios."));
        PresentadorCategorias presentador = new PresentadorCategorias(servicio);
        PantallaFalsa pantalla = new PantallaFalsa();
        presentador.vincular(pantalla);

        presentador.alGuardar(3L, new DatosCategoria());
        assertEquals(1, pantalla.errores.size());
        assertTrue(pantalla.activaMarcada);
    }

    /**
     * Un nombre duplicado no toca la casilla «Activa».
     *
     * <p>Casos de uso: CU-06
     */
    @Test
    void nombreDuplicadoNoMarcaActiva() {
        ServicioSocios servicio = mock(ServicioSocios.class);
        when(servicio.registrarCategoria(any()))
                .thenThrow(new ErrorNegocio("nombre", "Ya existe una categoría con ese nombre."));
        PresentadorCategorias presentador = new PresentadorCategorias(servicio);
        PantallaFalsa pantalla = new PantallaFalsa();
        presentador.vincular(pantalla);

        presentador.alGuardar(null, new DatosCategoria());
        assertFalse(pantalla.activaMarcada);
    }

    /**
     * Formato del importe: hasta 2 decimales y hasta 9.999.999.999,99 (07A P-10).
     *
     * <p>Casos de uso: CU-06
     */
    @Test
    void formatoDelImporte() {
        assertTrue(VistaCategorias.hastaDosDecimales(new BigDecimal("1500.50")));
        assertTrue(VistaCategorias.hastaDosDecimales(new BigDecimal("1500.500")));
        assertFalse(VistaCategorias.hastaDosDecimales(new BigDecimal("1500.505")));
        assertTrue(VistaCategorias.noSuperaMaximo(new BigDecimal("9999999999.99")));
        assertFalse(VistaCategorias.noSuperaMaximo(new BigDecimal("10000000000")));
        assertTrue(VistaCategorias.hastaDosDecimales(null));
        assertTrue(VistaCategorias.noSuperaMaximo(null));
    }
}
