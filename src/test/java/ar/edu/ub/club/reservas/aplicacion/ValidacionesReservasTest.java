package ar.edu.ub.club.reservas.aplicacion;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import ar.edu.ub.club.accesos.aplicacion.UsuarioActual;
import ar.edu.ub.club.accesos.dominio.Administrador;
import ar.edu.ub.club.compartido.dominio.Reloj;
import ar.edu.ub.club.compartido.excepciones.ErrorNegocio;
import ar.edu.ub.club.compartido.persistencia.FachadaPersistencia;
import ar.edu.ub.club.compartido.seguridad.ControlAcceso;
import ar.edu.ub.club.reservas.dominio.PublicadorEventosReserva;
import ar.edu.ub.club.socios.aplicacion.SocioActual;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Pruebas de las validaciones de entrada de reservas sin base de datos: amplitud máxima del filtro de fechas
 * (P-21, P-22) y largo del motivo de la cancelación administrativa (CU-33).
 *
 * <p>Casos de uso: CU-29, CU-31, CU-33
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
                () -> servicio.cancelarReservaAdministrativa(admin, 1L, " ab "));
        ErrorNegocio largo = assertThrows(ErrorNegocio.class,
                () -> servicio.cancelarReservaAdministrativa(admin, 1L, "x".repeat(201)));

        assertEquals("motivo", corto.getCampo());
        assertEquals("motivo", largo.getCampo());
        verify(fachada, never()).put(any());
    }
}
