package ar.edu.ub.club.reservas.aplicacion;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import ar.edu.ub.club.accesos.aplicacion.UsuarioActual;
import ar.edu.ub.club.accesos.dominio.Administrador;
import ar.edu.ub.club.compartido.dominio.Reloj;
import ar.edu.ub.club.compartido.excepciones.ConcurrenciaException;
import ar.edu.ub.club.compartido.excepciones.ErrorNegocio;
import ar.edu.ub.club.compartido.persistencia.FachadaPersistencia;
import ar.edu.ub.club.compartido.seguridad.ControlAcceso;
import ar.edu.ub.club.reservas.dominio.PublicadorEventosReserva;
import ar.edu.ub.club.reservas.dominio.Reserva;
import ar.edu.ub.club.socios.dominio.Socio;
import ar.edu.ub.club.socios.aplicacion.SocioActual;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Pruebas de las validaciones de entrada de reservas sin base de datos: amplitud máxima del filtro de fechas
 * (P-21, P-22), largo del motivo de la cancelación administrativa (CU-33) y control de versión de las
 * cancelaciones (CU-30 FA5, CU-33 FA4).
 *
 * <p>Casos de uso: CU-29, CU-30, CU-31, CU-33
 */
class ValidacionesReservasTest {

    /**
     * El filtro admite hasta 366 días de amplitud y rechaza más, marcando el campo «hasta».
     *
     * <p>Casos de uso: CU-29, CU-31
     */
    @Test
    void filtroLimitaAmplitudA366Dias() {
        FiltroReservas filtro = new FiltroReservas();
        LocalDate desde = LocalDate.of(2026, 1, 1);
        filtro.setDesde(desde);
        filtro.setHasta(desde.plusDays(366));
        assertDoesNotThrow(filtro::validar);

        filtro.setHasta(desde.plusDays(367));
        ErrorNegocio ex = assertThrows(ErrorNegocio.class, filtro::validar);
        assertEquals("hasta", ex.getCampo());
    }

    /**
     * El motivo de la cancelación administrativa debe tener de 3 a 200 caracteres.
     *
     * <p>Casos de uso: CU-33
     */
    @Test
    void motivoDeCancelacionAdministrativaDe3A200() {
        FachadaPersistencia fachada = mock(FachadaPersistencia.class);
        ServicioReservas servicio = new ServicioReservas(fachada, mock(FabricaCadenaValidacion.class),
                mock(PublicadorEventosReserva.class), mock(ControlAcceso.class), mock(UsuarioActual.class),
                mock(SocioActual.class), mock(Reloj.class),
                new TransactionTemplate(mock(PlatformTransactionManager.class)));
        Administrador admin = mock(Administrador.class);

        ErrorNegocio corto = assertThrows(ErrorNegocio.class,
                () -> servicio.cancelarReservaAdministrativa(admin, 1L, 0, " ab "));
        ErrorNegocio largo = assertThrows(ErrorNegocio.class,
                () -> servicio.cancelarReservaAdministrativa(admin, 1L, 0, "x".repeat(201)));

        assertEquals("motivo", corto.getCampo());
        assertEquals("motivo", largo.getCampo());
        verify(fachada, never()).put(any());
    }

    /**
     * Si la versión que vio el usuario difiere de la actual, las dos cancelaciones lanzan {@code
     * ConcurrenciaException} y no guardan ni publican nada (CU-30 FA5, CU-33 FA4).
     *
     * <p>Casos de uso: CU-30, CU-33
     */
    @Test
    void cancelacionesDetectanCambioDeVersion() {
        FachadaPersistencia fachada = mock(FachadaPersistencia.class);
        PublicadorEventosReserva publicador = mock(PublicadorEventosReserva.class);
        ServicioReservas servicio = new ServicioReservas(fachada, mock(FabricaCadenaValidacion.class), publicador,
                mock(ControlAcceso.class), mock(UsuarioActual.class), mock(SocioActual.class), mock(Reloj.class),
                new TransactionTemplate(mock(PlatformTransactionManager.class)));
        Socio socio = mock(Socio.class);
        Reserva r = mock(Reserva.class);
        when(r.getId()).thenReturn(1L);
        when(r.getVersion()).thenReturn(4);
        when(r.perteneceA(socio)).thenReturn(true);
        when(fachada.get(1L, Reserva.class)).thenReturn(r);

        assertThrows(ConcurrenciaException.class, () -> servicio.cancelarReservaPropia(socio, 1L, 3));
        assertThrows(ConcurrenciaException.class,
                () -> servicio.cancelarReservaAdministrativa(mock(Administrador.class), 1L, 3, "Lluvia intensa"));

        verify(r, never()).cancelar(any(), any(), any());
        verify(fachada, never()).put(any());
        verify(publicador, never()).publicar(any());
    }
}
