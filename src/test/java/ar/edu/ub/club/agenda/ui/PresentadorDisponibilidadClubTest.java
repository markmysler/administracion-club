package ar.edu.ub.club.agenda.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import ar.edu.ub.club.agenda.aplicacion.ServicioAgenda;
import ar.edu.ub.club.agenda.dominio.DisponibilidadClub;
import ar.edu.ub.club.agenda.dominio.Feriado;
import ar.edu.ub.club.agenda.dominio.ReglaReserva;
import ar.edu.ub.club.compartido.dominio.Reloj;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

/**
 * Prueba del presentador de P-17 con pantalla, fachada y reloj dobles de Mockito (sin Vaadin): la fecha de hoy sale
 * del reloj del club inyectado, no del reloj del sistema (MODELO §12.4, punto 10).
 *
 * <p>Agregado en la versión 7.0 (MODELO §12.4, punto 10).
 *
 * <p>Casos de uso: CU-24
 */
class PresentadorDisponibilidadClubTest {

    /** Fecha de hoy que devuelve el reloj del club simulado. */
    private static final LocalDate HOY = LocalDate.of(2026, 11, 20);

    /**
     * Crea un feriado simulado en la fecha indicada.
     *
     * <p>Casos de uso: CU-24
     * @param id identificador
     * @param fecha fecha del feriado
     * @return feriado simulado
     */
    private static Feriado feriado(Long id, LocalDate fecha) {
        Feriado f = mock(Feriado.class);
        when(f.getId()).thenReturn(id);
        when(f.getFecha()).thenReturn(fecha);
        return f;
    }

    /**
     * Al cargar, el calendario de feriados va de mañana a hoy + anticipación máxima y solo se listan los feriados
     * posteriores a hoy, con «hoy» tomado de {@code Reloj.hoy()}.
     *
     * <p>Casos de uso: CU-24
     */
    @SuppressWarnings("unchecked")
    @Test
    void cargaUsaLaFechaDelRelojDelClub() {
        ServicioAgenda agenda = mock(ServicioAgenda.class);
        DisponibilidadClub disponibilidad = mock(DisponibilidadClub.class);
        List<Feriado> lista = List.of(feriado(1L, HOY), feriado(2L, HOY.plusDays(1)));
        when(disponibilidad.getFeriados()).thenReturn(lista);
        when(agenda.consultarDisponibilidadClub()).thenReturn(disponibilidad);
        ReglaReserva regla = mock(ReglaReserva.class);
        when(regla.getAnticipacionMaximaDias()).thenReturn(14);
        when(agenda.consultarReglas()).thenReturn(regla);
        Reloj reloj = mock(Reloj.class);
        when(reloj.hoy()).thenReturn(HOY);
        PantallaDisponibilidadClub pantalla = mock(PantallaDisponibilidadClub.class);
        PresentadorDisponibilidadClub presentador = new PresentadorDisponibilidadClub(agenda, reloj);
        presentador.vincular(pantalla);

        presentador.cargar();

        verify(pantalla).mostrarRangoCalendario(LocalDate.of(2026, 11, 21), LocalDate.of(2026, 12, 4));
        ArgumentCaptor<List<FilaFeriado>> feriados = ArgumentCaptor.forClass(List.class);
        verify(pantalla).mostrarDisponibilidad(any(), feriados.capture());
        assertEquals(List.of(2L), feriados.getValue().stream().map(FilaFeriado::id).toList());
    }
}
