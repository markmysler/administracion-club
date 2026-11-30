package ar.edu.ub.club.socios.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import ar.edu.ub.club.accesos.dominio.EstadoCuenta;
import ar.edu.ub.club.socios.aplicacion.CriterioBusquedaSocio;
import ar.edu.ub.club.socios.aplicacion.ServicioSocios;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * Prueba del presentador de P-06 con una {@code PantallaListadoSocios} falsa y la fachada como doble de Mockito:
 * estado inicial «Activos» y conservación del último criterio al volver desde la ficha (07A P-06).
 *
 * <p>Casos de uso: CU-02, CU-04
 */
class PresentadorListadoSociosTest {

    /**
     * Pantalla falsa que registra los criterios restablecidos.
     *
     * <p>Casos de uso: CU-02, CU-04
     */
    private static final class PantallaFalsa implements PantallaListadoSocios {

        /** Criterios restablecidos en los campos. */
        private final List<CriterioBusquedaSocio> criterios = new ArrayList<>();

        /**
         * Ignora las filas.
         *
         * <p>Casos de uso: CU-04
         * @param filas filas
         */
        @Override
        public void mostrarSocios(List<FilaSocio> filas) {
        }

        /**
         * Registra el criterio.
         *
         * <p>Casos de uso: CU-02, CU-04
         * @param criterio criterio
         */
        @Override
        public void mostrarCriterio(CriterioBusquedaSocio criterio) {
            criterios.add(criterio);
        }

        /**
         * Ignora los errores.
         *
         * <p>Casos de uso: CU-04
         * @param mensaje mensaje
         */
        @Override
        public void mostrarError(String mensaje) {
        }

        /**
         * Ignora los mensajes.
         *
         * <p>Casos de uso: CU-04
         * @param mensaje mensaje
         */
        @Override
        public void mostrarMensaje(String mensaje) {
        }

        /**
         * Ignora los errores de campo.
         *
         * <p>Casos de uso: CU-04
         * @param campo campo
         * @param mensaje mensaje
         */
        @Override
        public void marcarCampo(String campo, String mensaje) {
        }

        /**
         * Ignora la navegación.
         *
         * <p>Casos de uso: CU-04
         * @param ruta ruta
         */
        @Override
        public void navegarA(String ruta) {
        }
    }

    /**
     * Al entrar por primera vez restablece y busca con el estado «Activos»; al volver usa el último criterio.
     *
     * <p>Casos de uso: CU-02, CU-04
     */
    @Test
    void estadoInicialActivosYConservaElUltimoCriterio() {
        ServicioSocios servicio = mock(ServicioSocios.class);
        when(servicio.buscarSocios(any())).thenReturn(List.of());
        PresentadorListadoSocios presentador = new PresentadorListadoSocios(servicio);
        PantallaFalsa pantalla = new PantallaFalsa();
        presentador.vincular(pantalla);

        presentador.alEntrar();
        assertEquals(EstadoCuenta.ACTIVA, pantalla.criterios.get(0).getEstado());
        assertNull(pantalla.criterios.get(0).getTexto());
        verify(servicio).buscarSocios(argThat(c -> c.getEstado() == EstadoCuenta.ACTIVA));

        CriterioBusquedaSocio ultimo = new CriterioBusquedaSocio();
        ultimo.setTexto("Gómez");
        presentador.alBuscar(ultimo);

        PantallaFalsa otraVista = new PantallaFalsa();
        presentador.vincular(otraVista);
        presentador.alEntrar();
        assertSame(ultimo, otraVista.criterios.get(0));
    }
}
