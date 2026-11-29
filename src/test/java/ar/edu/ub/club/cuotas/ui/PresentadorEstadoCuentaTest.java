package ar.edu.ub.club.cuotas.ui;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import ar.edu.ub.club.compartido.dominio.Dinero;
import ar.edu.ub.club.compartido.excepciones.ErrorNegocio;
import ar.edu.ub.club.cuotas.aplicacion.ServicioCuotas;
import ar.edu.ub.club.cuotas.dominio.Cuota;
import ar.edu.ub.club.cuotas.dominio.EstadoCuota;
import ar.edu.ub.club.grupos.dominio.GrupoFamiliar;
import ar.edu.ub.club.pagos.aplicacion.ServicioPagos;
import ar.edu.ub.club.socios.aplicacion.PerfilSocio;
import ar.edu.ub.club.socios.aplicacion.ServicioSocios;
import ar.edu.ub.club.socios.aplicacion.SocioActual;
import ar.edu.ub.club.socios.dominio.Socio;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

/**
 * Pruebas de {@code PresentadorEstadoCuenta} (P-25) con una pantalla y fachadas simuladas: flujo Pago online
 * deshabilitado (sin botones y aviso de pago en la administración) y recarga de la grilla cuando la fachada rechaza el
 * inicio del pago, para que «Pagar online» vuelva a estar disponible.
 *
 * <p>Casos de uso: CU-35
 */
class PresentadorEstadoCuentaTest {

    /** Pantalla simulada. */
    private PantallaEstadoCuenta pantalla;

    /** Fachada de cuotas simulada. */
    private ServicioCuotas servicioCuotas;

    /** Fachada de pagos simulada. */
    private ServicioPagos servicioPagos;

    /** Presentador bajo prueba. */
    private PresentadorEstadoCuenta presentador;

    /**
     * Arma un grupo cuyo titular es el socio de la sesión, con una cuota pendiente.
     *
     * <p>Casos de uso: CU-35
     */
    @BeforeEach
    void preparar() {
        pantalla = mock(PantallaEstadoCuenta.class);
        ServicioSocios servicioSocios = mock(ServicioSocios.class);
        servicioCuotas = mock(ServicioCuotas.class);
        servicioPagos = mock(ServicioPagos.class);
        SocioActual socioActual = mock(SocioActual.class);
        Socio socio = mock(Socio.class);
        when(socio.getId()).thenReturn(7L);
        GrupoFamiliar grupo = mock(GrupoFamiliar.class);
        when(grupo.getId()).thenReturn(10L);
        when(grupo.getTitular()).thenReturn(socio);
        when(socioActual.obtener()).thenReturn(socio);
        when(servicioSocios.consultarPerfilPropio(socio)).thenReturn(new PerfilSocio(socio, grupo, null, List.of()));
        Cuota cuota = Cuota.reconstituir(1L, 10L, "2026-10", Dinero.de("1000"), Dinero.cero(), LocalDate.of(2026, 10, 1),
                LocalDate.of(2026, 10, 10), EstadoCuota.desdeCodigo("PENDIENTE"), List.of());
        when(servicioCuotas.consultarCuotasDeGrupo(10L)).thenReturn(List.of(cuota));
        presentador = new PresentadorEstadoCuenta(servicioSocios, servicioCuotas, servicioPagos, socioActual);
        presentador.vincular(pantalla);
    }

    /**
     * Con la pasarela deshabilitada el titular ve las cuotas sin «Pagar online» y el aviso de 07A.
     *
     * <p>Casos de uso: CU-35
     */
    @Test
    @SuppressWarnings("unchecked")
    void pagoOnlineDeshabilitadoInformaPagoEnAdministracion() {
        when(servicioCuotas.pagoOnlineHabilitado()).thenReturn(false);
        presentador.cargar();
        ArgumentCaptor<List<FilaCuota>> filas = ArgumentCaptor.forClass(List.class);
        verify(pantalla).mostrarCuotas(filas.capture(), eq(true));
        assertTrue(filas.getValue().get(0).admitePago());
        assertFalse(filas.getValue().get(0).admitePagoOnline());
        verify(pantalla).mostrarMensaje("El pago puede realizarse en la administración del club");
    }

    /**
     * Con la pasarela habilitada no se muestra el aviso y la cuota ofrece «Pagar online».
     *
     * <p>Casos de uso: CU-35
     */
    @Test
    @SuppressWarnings("unchecked")
    void pagoOnlineHabilitadoNoMuestraAviso() {
        when(servicioCuotas.pagoOnlineHabilitado()).thenReturn(true);
        presentador.cargar();
        ArgumentCaptor<List<FilaCuota>> filas = ArgumentCaptor.forClass(List.class);
        verify(pantalla).mostrarCuotas(filas.capture(), eq(true));
        assertTrue(filas.getValue().get(0).admitePagoOnline());
        verify(pantalla, never()).mostrarMensaje(any());
    }

    /**
     * Si la pasarela no crea la intención, se muestra el error y se recarga la grilla (el botón vuelve a quedar
     * disponible); no se redirige.
     *
     * <p>Casos de uso: CU-35
     */
    @Test
    void errorAlIniciarPagoRecargaLaGrilla() {
        when(servicioCuotas.pagoOnlineHabilitado()).thenReturn(true);
        when(servicioPagos.iniciarPagoOnline(any(), eq(1L))).thenThrow(
                new ErrorNegocio("El pago online no está disponible en este momento. La cuota sigue impaga"));
        presentador.alPagar(1L);
        verify(pantalla).mostrarError("El pago online no está disponible en este momento. La cuota sigue impaga");
        verify(pantalla, times(1)).mostrarCuotas(anyList(), anyBoolean());
        verify(pantalla, never()).redirigirA(any());
    }
}
