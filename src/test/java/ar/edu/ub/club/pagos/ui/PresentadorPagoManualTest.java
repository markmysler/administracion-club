package ar.edu.ub.club.pagos.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import ar.edu.ub.club.accesos.aplicacion.UsuarioActual;
import ar.edu.ub.club.compartido.dominio.Dinero;
import ar.edu.ub.club.compartido.dominio.Reloj;
import ar.edu.ub.club.compartido.excepciones.ConcurrenciaException;
import ar.edu.ub.club.cuotas.aplicacion.ServicioCuotas;
import ar.edu.ub.club.grupos.aplicacion.ServicioGruposFamiliares;
import ar.edu.ub.club.pagos.aplicacion.ServicioPagos;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * Pruebas de {@code PresentadorPagoManual} (P-30): validación del texto de búsqueda (obligatorio, de 2 a 60
 * caracteres; fuera de rango se marca el campo y no se llama a la fachada), la fecha del reloj del club y el
 * mensaje del pago simultáneo de la misma cuota.
 *
 * <p>Casos de uso: CU-36
 */
class PresentadorPagoManualTest {

    /** Pantalla simulada. */
    private PantallaPagoManual pantalla;

    /** Fachada de grupos simulada. */
    private ServicioGruposFamiliares servicioGrupos;

    /** Fachada de pagos simulada. */
    private ServicioPagos servicioPagos;

    /** Reloj del club simulado. */
    private Reloj reloj;

    /** Presentador bajo prueba. */
    private PresentadorPagoManual presentador;

    /**
     * Arma el presentador con fachadas simuladas.
     *
     * <p>Casos de uso: CU-36
     */
    @BeforeEach
    void preparar() {
        pantalla = mock(PantallaPagoManual.class);
        servicioGrupos = mock(ServicioGruposFamiliares.class);
        when(servicioGrupos.buscarGrupos(any())).thenReturn(List.of());
        servicioPagos = mock(ServicioPagos.class);
        reloj = mock(Reloj.class);
        presentador = new PresentadorPagoManual(servicioPagos, servicioGrupos, mock(ServicioCuotas.class),
                mock(UsuarioActual.class), reloj);
        presentador.vincular(pantalla);
    }

    /**
     * Texto vacío, de un carácter o de más de 60: marca el campo y no busca.
     *
     * <p>Casos de uso: CU-36
     * @param texto texto inválido
     */
    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", " ", "a", " b ",
        "1234567890123456789012345678901234567890123456789012345678901"})
    void textoFueraDeRangoMarcaElCampo(String texto) {
        presentador.alBuscarGrupo(texto);
        verify(pantalla).marcarCampo("texto", "Ingrese entre 2 y 60 caracteres");
        verify(servicioGrupos, never()).buscarGrupos(any());
    }

    /**
     * Texto de 2 caracteres: busca y, sin resultados, informa «No hay coincidencias».
     *
     * <p>Casos de uso: CU-36
     */
    @Test
    void textoValidoBusca() {
        presentador.alBuscarGrupo("ab");
        verify(servicioGrupos).buscarGrupos(any());
        verify(pantalla, never()).marcarCampo(any(), any());
        verify(pantalla).mostrarMensaje("No hay coincidencias");
    }

    /**
     * La fecha que muestra la confirmación es la del reloj del club (P-47).
     *
     * <p>Casos de uso: CU-36
     */
    @Test
    void ahoraUsaElRelojDelClub() {
        LocalDateTime momento = LocalDateTime.of(2026, 11, 5, 10, 30);
        when(reloj.ahora()).thenReturn(momento);
        assertEquals(momento, presentador.ahora());
    }

    /**
     * Un conflicto al registrar el pago (otro operador pagó la misma cuota) muestra «La cuota ya fue pagada.» en
     * lugar del mensaje común de concurrencia (P-24).
     *
     * <p>Casos de uso: CU-36
     */
    @Test
    void conflictoAlRegistrarInformaCuotaPagada() {
        when(servicioPagos.registrarPagoManual(any(), any(), any(), any()))
                .thenThrow(new ConcurrenciaException("Cuota", 20L));
        presentador.alRegistrar(20L, 5L, Dinero.de("35000"));
        verify(pantalla).mostrarError("La cuota ya fue pagada.");
        verify(pantalla, never()).mostrarError("Los datos cambiaron mientras los editaba. Se vuelven a cargar.");
    }
}
