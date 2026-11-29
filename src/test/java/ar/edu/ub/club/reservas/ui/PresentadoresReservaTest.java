package ar.edu.ub.club.reservas.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.RETURNS_DEEP_STUBS;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import ar.edu.ub.club.accesos.aplicacion.UsuarioActual;
import ar.edu.ub.club.agenda.aplicacion.FiltroDisponibilidad;
import ar.edu.ub.club.agenda.aplicacion.ServicioAgenda;
import ar.edu.ub.club.compartido.dominio.RelojSistema;
import ar.edu.ub.club.compartido.excepciones.ConcurrenciaException;
import ar.edu.ub.club.compartido.excepciones.ErrorNegocio;
import ar.edu.ub.club.notificaciones.aplicacion.ServicioNotificaciones;
import ar.edu.ub.club.recursos.aplicacion.ServicioRecursos;
import ar.edu.ub.club.reservas.aplicacion.FiltroReservas;
import ar.edu.ub.club.reservas.aplicacion.ServicioReservas;
import ar.edu.ub.club.reservas.dominio.Reserva;
import ar.edu.ub.club.reservas.dominio.ValidadorTurnoLibre;
import ar.edu.ub.club.socios.aplicacion.SocioActual;
import java.time.LocalDate;
import java.time.LocalTime;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;

/**
 * Pruebas de los presentadores de P-20, P-21, P-22 y P-23 con pantallas y fachadas dobles de Mockito (sin
 * Vaadin): botón «Confirmar» durante el proceso, filtro inicial de P-21, detalle después de cancelar o de un
 * conflicto y grilla refrescada después de un turno ocupado.
 *
 * <p>Casos de uso: CU-27, CU-28, CU-29, CU-30, CU-32, CU-33
 */
class PresentadoresReservaTest {

    /** Fachada de reservas simulada. */
    private ServicioReservas reservas;

    /** Fachada de agenda simulada. */
    private ServicioAgenda agenda;

    /** Fachada de notificaciones simulada. */
    private ServicioNotificaciones notificaciones;

    /** Turno libre de prueba. */
    private final FilaTurno turno = new FilaTurno(10L, "Cancha 10", "Tenis", LocalDate.now().plusDays(2),
            LocalTime.of(18, 0), LocalTime.of(19, 0), "LIBRE", null);

    /**
     * Prepara las fachadas simuladas; {@code consultarReserva} devuelve una reserva con stubs profundos.
     *
     * <p>Casos de uso: CU-30, CU-33
     */
    @BeforeEach
    void preparar() {
        reservas = mock(ServicioReservas.class);
        agenda = mock(ServicioAgenda.class);
        notificaciones = mock(ServicioNotificaciones.class);
        when(reservas.consultarReserva(any())).thenReturn(mock(Reserva.class, RETURNS_DEEP_STUBS));
    }

    /**
     * P-20 deshabilita «Confirmar» al procesar y lo vuelve a habilitar si la reserva es rechazada.
     *
     * <p>Casos de uso: CU-27, CU-28
     */
    @Test
    void confirmarSeRehabilitaSiFalla() {
        PantallaConfirmarReserva pantalla = mock(PantallaConfirmarReserva.class);
        PresentadorConfirmarReserva presentador = new PresentadorConfirmarReserva(reservas, mock(SocioActual.class),
                mock(UsuarioActual.class));
        presentador.vincular(pantalla);
        when(reservas.registrarReservaManual(any(), eq(5L), eq(10L), any())).thenThrow(new ErrorNegocio("Rechazada"));

        presentador.alAbrir(turno, 5L, "Pérez, Ana (30111222)");
        presentador.alConfirmar();

        verify(pantalla).mostrarTurno(turno, "Pérez, Ana (30111222)");
        InOrder orden = inOrder(pantalla);
        orden.verify(pantalla).habilitarConfirmacion(false);
        orden.verify(pantalla).mostrarError("Rechazada");
        orden.verify(pantalla).habilitarConfirmacion(true);
    }

    /**
     * P-20 cierra con éxito sin volver a habilitar «Confirmar».
     *
     * <p>Casos de uso: CU-27
     */
    @Test
    void confirmarConExitoCierra() {
        PantallaConfirmarReserva pantalla = mock(PantallaConfirmarReserva.class);
        PresentadorConfirmarReserva presentador = new PresentadorConfirmarReserva(reservas, mock(SocioActual.class),
                mock(UsuarioActual.class));
        presentador.vincular(pantalla);
        when(reservas.reservarOnline(any(), eq(10L), any())).thenReturn(mock(Reserva.class));

        presentador.alAbrir(turno, null, null);
        presentador.alConfirmar();

        verify(pantalla).mostrarTurno(turno, null);
        verify(pantalla).habilitarConfirmacion(false);
        verify(pantalla, times(0)).habilitarConfirmacion(true);
        verify(pantalla).cerrarConExito();
    }

    /**
     * P-21 arranca con «Vigentes» (CONFIRMADA) y las fechas de hoy a hoy + 30 días.
     *
     * <p>Casos de uso: CU-29
     */
    @Test
    void misReservasFiltroInicial() {
        PantallaMisReservas pantalla = mock(PantallaMisReservas.class);
        PresentadorMisReservas presentador = new PresentadorMisReservas(reservas, notificaciones, agenda,
                mock(SocioActual.class), mock(UsuarioActual.class));
        presentador.vincular(pantalla);

        presentador.cargarInicial();

        LocalDate hoy = LocalDate.now(RelojSistema.ZONA_CLUB);
        verify(pantalla).mostrarFiltro(hoy, hoy.plusDays(30), "CONFIRMADA");
        ArgumentCaptor<FiltroReservas> filtro = ArgumentCaptor.forClass(FiltroReservas.class);
        verify(reservas).consultarReservasPropias(any(), filtro.capture());
        assertEquals("CONFIRMADA", filtro.getValue().getEstado());
        assertEquals(hoy.plusDays(30), filtro.getValue().getHasta());
    }

    /**
     * P-21 vuelve a mostrar el detalle después de cancelar y después de un conflicto.
     *
     * <p>Casos de uso: CU-30
     */
    @Test
    void misReservasMuestraDetalleTrasCancelarYConflicto() {
        PantallaMisReservas pantalla = mock(PantallaMisReservas.class);
        PresentadorMisReservas presentador = new PresentadorMisReservas(reservas, notificaciones, agenda,
                mock(SocioActual.class), mock(UsuarioActual.class));
        presentador.vincular(pantalla);

        presentador.alCancelar(8L);
        doThrow(new ConcurrenciaException("Reserva", 9L)).when(reservas).cancelarReservaPropia(any(), eq(9L));
        presentador.alCancelar(9L);

        verify(reservas).consultarReserva(8L);
        verify(reservas).consultarReserva(9L);
        verify(pantalla, times(2)).mostrarDetalle(any());
    }

    /**
     * P-22 vuelve a mostrar el detalle después de cancelar y después de un conflicto.
     *
     * <p>Casos de uso: CU-33
     */
    @Test
    void reservasClubMuestraDetalleTrasCancelarYConflicto() {
        PantallaReservasClub pantalla = mock(PantallaReservasClub.class);
        PresentadorReservasClub presentador = new PresentadorReservasClub(mock(ServicioRecursos.class), reservas,
                notificaciones, agenda, mock(UsuarioActual.class));
        presentador.vincular(pantalla);

        presentador.alCancelar(8L, "Lluvia intensa");
        doThrow(new ConcurrenciaException("Reserva", 9L)).when(reservas)
                .cancelarReservaAdministrativa(any(), eq(9L), any());
        presentador.alCancelar(9L, "Lluvia intensa");

        verify(reservas).consultarReserva(8L);
        verify(reservas).consultarReserva(9L);
        verify(pantalla, times(2)).mostrarDetalle(any());
    }

    /**
     * P-23 vuelve a consultar los turnos con el último filtro cuando el turno ya fue reservado.
     *
     * <p>Casos de uso: CU-32
     */
    @Test
    void modificarRefrescaTurnosTrasTurnoOcupado() {
        PantallaModificarReserva pantalla = mock(PantallaModificarReserva.class);
        PresentadorModificarReserva presentador = new PresentadorModificarReserva(reservas,
                mock(ServicioRecursos.class), agenda, mock(UsuarioActual.class));
        presentador.vincular(pantalla);
        FiltroDisponibilidad filtro = new FiltroDisponibilidad();
        filtro.setFecha(turno.fecha());
        when(reservas.modificarReserva(any(), any(), any(), eq(10L), any()))
                .thenThrow(new ErrorNegocio(ValidadorTurnoLibre.MENSAJE_TURNO_OCUPADO));

        presentador.alConsultarTurnos(filtro);
        presentador.alGuardar(turno);

        verify(pantalla).mostrarError(ValidadorTurnoLibre.MENSAJE_TURNO_OCUPADO);
        verify(agenda, times(2)).consultarDisponibilidad(filtro);
    }

    /**
     * P-23 no vuelve a consultar los turnos ante otros rechazos.
     *
     * <p>Casos de uso: CU-32
     */
    @Test
    void modificarNoRefrescaTurnosAnteOtroRechazo() {
        PantallaModificarReserva pantalla = mock(PantallaModificarReserva.class);
        PresentadorModificarReserva presentador = new PresentadorModificarReserva(reservas,
                mock(ServicioRecursos.class), agenda, mock(UsuarioActual.class));
        presentador.vincular(pantalla);
        FiltroDisponibilidad filtro = new FiltroDisponibilidad();
        filtro.setFecha(turno.fecha());
        when(reservas.modificarReserva(any(), any(), any(), eq(10L), any()))
                .thenThrow(new ErrorNegocio("Socio inactivo"));

        presentador.alConsultarTurnos(filtro);
        presentador.alGuardar(turno);

        verify(agenda, times(1)).consultarDisponibilidad(filtro);
    }
}
