package ar.edu.ub.club.recursos.ui;

import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import ar.edu.ub.club.compartido.dominio.ResultadoBaja;
import ar.edu.ub.club.compartido.excepciones.ConcurrenciaException;
import ar.edu.ub.club.recursos.aplicacion.ServicioRecursos;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;

/**
 * Prueba del flujo Falla al guardar la baja de P-15 y P-16 con pantallas y fachada dobles de Mockito: ante una
 * {@code ConcurrenciaException} en el segundo paso, el presentador informa el conflicto y repite el primer paso
 * para pedir la confirmación con la lista actualizada.
 *
 * <p>Casos de uso: CU-20, CU-23
 */
class PresentadorBajaRecursosTest {

    /** Fachada simulada. */
    private ServicioRecursos servicio;

    /** Resultado del primer paso: baja no realizada, sin reservas afectadas. */
    private final ResultadoBaja pendiente = new ResultadoBaja(false, List.of());

    /**
     * Prepara la fachada simulada.
     *
     * <p>Casos de uso: CU-20, CU-23
     */
    @BeforeEach
    void preparar() {
        servicio = mock(ServicioRecursos.class);
    }

    /**
     * CU-20: el conflicto al confirmar la baja del deporte vuelve a pedir la confirmación.
     *
     * <p>Casos de uso: CU-20
     */
    @Test
    void conflictoAlConfirmarBajaDeDeporteRepitePrimerPaso() {
        PantallaDeportes pantalla = mock(PantallaDeportes.class);
        PresentadorDeportes presentador = new PresentadorDeportes(servicio);
        presentador.vincular(pantalla);
        when(servicio.desactivarDeporte(7L, true)).thenThrow(new ConcurrenciaException("Reserva", 1L));
        when(servicio.desactivarDeporte(7L, false)).thenReturn(pendiente);

        presentador.alConfirmarDesactivacion(7L);

        InOrder orden = inOrder(pantalla, servicio);
        orden.verify(pantalla).mostrarError("Los datos cambiaron mientras los editaba. Se vuelven a cargar.");
        orden.verify(servicio).desactivarDeporte(7L, false);
        orden.verify(pantalla).pedirConfirmacionBaja(eq(7L), anyList());
    }

    /**
     * CU-23: el conflicto al confirmar la baja de la cancha vuelve a pedir la confirmación.
     *
     * <p>Casos de uso: CU-23
     */
    @Test
    void conflictoAlConfirmarBajaDeCanchaRepitePrimerPaso() {
        PantallaCanchas pantalla = mock(PantallaCanchas.class);
        PresentadorCanchas presentador = new PresentadorCanchas(servicio);
        presentador.vincular(pantalla);
        when(servicio.desactivarCancha(3L, true)).thenThrow(new ConcurrenciaException("Reserva", 1L));
        when(servicio.desactivarCancha(3L, false)).thenReturn(pendiente);

        presentador.alConfirmarDesactivacion(3L);

        InOrder orden = inOrder(pantalla, servicio);
        orden.verify(pantalla).mostrarError("Los datos cambiaron mientras los editaba. Se vuelven a cargar.");
        orden.verify(servicio).desactivarCancha(3L, false);
        orden.verify(pantalla).pedirConfirmacionBaja(eq(3L), anyList());
    }

    /**
     * Un conflicto fuera de la confirmación de la baja no repite el primer paso.
     *
     * <p>Casos de uso: CU-23
     */
    @Test
    void conflictoEnPrimerPasoNoRepite() {
        PantallaCanchas pantalla = mock(PantallaCanchas.class);
        PresentadorCanchas presentador = new PresentadorCanchas(servicio);
        presentador.vincular(pantalla);
        when(servicio.desactivarCancha(3L, false)).thenThrow(new ConcurrenciaException("Reserva", 1L));

        presentador.alDesactivar(3L);

        verify(servicio, never()).desactivarCancha(3L, true);
        verify(pantalla, never()).pedirConfirmacionBaja(eq(3L), anyList());
    }
}
