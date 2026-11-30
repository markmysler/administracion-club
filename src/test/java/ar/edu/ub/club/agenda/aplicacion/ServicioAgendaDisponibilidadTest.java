package ar.edu.ub.club.agenda.aplicacion;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import ar.edu.ub.club.accesos.aplicacion.UsuarioActual;
import ar.edu.ub.club.agenda.dominio.CalendarioTurnos;
import ar.edu.ub.club.agenda.dominio.ConsultaTurnosOcupados;
import ar.edu.ub.club.auditoria.aplicacion.ServicioAuditoria;
import ar.edu.ub.club.compartido.dominio.ConsultaReservasFuturas;
import ar.edu.ub.club.compartido.dominio.Reloj;
import ar.edu.ub.club.compartido.excepciones.ErrorNegocio;
import ar.edu.ub.club.compartido.persistencia.FachadaPersistencia;
import ar.edu.ub.club.compartido.seguridad.ControlAcceso;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;

/**
 * Prueba de {@code ServicioAgenda.consultarDisponibilidad} con colaboradores dobles de Mockito: la fachada exige el
 * deporte (CU-26), no solo la pantalla P-19.
 *
 * <p>Casos de uso: CU-26
 */
class ServicioAgendaDisponibilidadTest {

    /**
     * Sin deporte, la fachada lanza {@code ErrorNegocio} con el campo {@code idDeporte} y no consulta canchas.
     *
     * <p>Casos de uso: CU-26
     */
    @Test
    void consultarDisponibilidadExigeElDeporte() {
        FachadaPersistencia persistencia = mock(FachadaPersistencia.class);
        ServicioAgenda servicio = new ServicioAgenda(persistencia, mock(ConsultaTurnosOcupados.class),
                mock(ConsultaReservasFuturas.class), mock(CalendarioTurnos.class), mock(ServicioAuditoria.class),
                mock(Reloj.class), mock(ControlAcceso.class), mock(UsuarioActual.class));
        FiltroDisponibilidad filtro = new FiltroDisponibilidad();
        filtro.setFecha(LocalDate.of(2026, 11, 20));

        ErrorNegocio error = assertThrows(ErrorNegocio.class, () -> servicio.consultarDisponibilidad(filtro));

        assertEquals("idDeporte", error.getCampo());
        assertEquals("Elija el deporte.", error.getMensaje());
        verify(persistencia, never()).buscar(any());
        verify(persistencia, never()).get(any(), any());
    }
}
