package ar.edu.ub.club.auditoria.aplicacion;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import ar.edu.ub.club.agenda.dominio.Turno;
import ar.edu.ub.club.recursos.dominio.Cancha;
import ar.edu.ub.club.reservas.dominio.Reserva;
import ar.edu.ub.club.reservas.dominio.ReservaCanceladaEvento;
import ar.edu.ub.club.reservas.dominio.ReservaModificadaEvento;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

/**
 * Prueba del observador de auditoría de reservas con un {@code ServicioAuditoria} simulado: la modificación
 * registra los valores anteriores y los nuevos (cancha, fecha y horario) y los demás eventos solo el momento.
 *
 * <p>Casos de uso: CU-30, CU-32
 */
class AuditorReservasTest {

    /** Momento de los eventos de prueba. */
    private static final LocalDateTime AHORA = LocalDateTime.of(2026, 10, 25, 10, 0);

    /**
     * Crea una cancha simulada.
     *
     * <p>Casos de uso: CU-32
     * @param id identificador
     * @param nombre nombre
     * @return cancha
     */
    private static Cancha cancha(Long id, String nombre) {
        Cancha c = mock(Cancha.class);
        when(c.getId()).thenReturn(id);
        when(c.getNombre()).thenReturn(nombre);
        return c;
    }

    /**
     * La modificación guarda en el detalle la cancha, la fecha y el horario anteriores y los nuevos (CU-32 paso 15).
     *
     * <p>Casos de uso: CU-32
     */
    @Test
    void modificacionRegistraValoresAnterioresYNuevos() {
        ServicioAuditoria servicio = mock(ServicioAuditoria.class);
        AuditorReservas auditor = new AuditorReservas(servicio);
        Cancha anterior = cancha(1L, "Pádel 1");
        Cancha nueva = cancha(2L, "Pádel 2");
        Turno turnoAnterior = new Turno(LocalDate.of(2026, 10, 27), LocalTime.of(18, 0), LocalTime.of(19, 0));
        Turno turnoNuevo = new Turno(LocalDate.of(2026, 10, 28), LocalTime.of(19, 0), LocalTime.of(20, 0));
        Reserva r = mock(Reserva.class);
        when(r.getId()).thenReturn(214L);
        when(r.getCancha()).thenReturn(nueva);
        when(r.getTurno()).thenReturn(turnoNuevo);

        auditor.alOcurrir(new ReservaModificadaEvento(r, null, AHORA, turnoAnterior, anterior));

        ArgumentCaptor<String> detalle = ArgumentCaptor.forClass(String.class);
        verify(servicio).registrar(any(), eq("MODIFICACION"), eq("Reserva"), eq(214L), detalle.capture());
        String json = detalle.getValue();
        assertTrue(json.contains("\"canchaAnterior\":\"Pádel 1\""), json);
        assertTrue(json.contains("\"fechaAnterior\":\"2026-10-27\""), json);
        assertTrue(json.contains("\"horaInicioAnterior\":\"18:00\""), json);
        assertTrue(json.contains("\"horaFinAnterior\":\"19:00\""), json);
        assertTrue(json.contains("\"idCanchaNuevo\":\"2\""), json);
        assertTrue(json.contains("\"canchaNuevo\":\"Pádel 2\""), json);
        assertTrue(json.contains("\"fechaNuevo\":\"2026-10-28\""), json);
        assertTrue(json.contains("\"horaInicioNuevo\":\"19:00\""), json);
        assertTrue(json.contains("\"horaFinNuevo\":\"20:00\""), json);
    }

    /**
     * Los eventos que no son de modificación registran solo el momento.
     *
     * <p>Casos de uso: CU-30
     */
    @Test
    void cancelacionRegistraSoloElMomento() {
        ServicioAuditoria servicio = mock(ServicioAuditoria.class);
        AuditorReservas auditor = new AuditorReservas(servicio);
        Reserva r = mock(Reserva.class);
        when(r.getId()).thenReturn(7L);

        auditor.alOcurrir(new ReservaCanceladaEvento(r, null, AHORA));

        verify(servicio).registrar(any(), any(), eq("Reserva"), eq(7L), eq("{\"fechaHora\":\"2026-10-25T10:00\"}"));
    }
}
