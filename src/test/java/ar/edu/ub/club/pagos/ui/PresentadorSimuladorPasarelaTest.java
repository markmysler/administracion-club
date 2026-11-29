package ar.edu.ub.club.pagos.ui;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import ar.edu.ub.club.pagos.aplicacion.ServicioPagos;
import ar.edu.ub.club.pagos.integracion.PasarelaSimuladaAdapter;
import org.junit.jupiter.api.Test;

/**
 * Prueba de la guarda de P-27 (versión 7.0, PREGUNTAS P-52, MODELO §12.3): el simulador solo se muestra en modo
 * SIMULADA; en modo MERCADO_PAGO la vista responde «no encontrado».
 *
 * <p>Casos de uso: CU-35
 */
class PresentadorSimuladorPasarelaTest {

    /**
     * {@code disponible()} sigue al modo que informa la fachada.
     *
     * <p>Casos de uso: CU-35
     */
    @Test
    void disponibleSoloEnModoSimulada() {
        ServicioPagos servicio = mock(ServicioPagos.class);
        PresentadorSimuladorPasarela presentador =
                new PresentadorSimuladorPasarela(mock(PasarelaSimuladaAdapter.class), servicio);
        when(servicio.simuladorActivo()).thenReturn(true);
        assertTrue(presentador.disponible());
        when(servicio.simuladorActivo()).thenReturn(false);
        assertFalse(presentador.disponible());
    }
}
