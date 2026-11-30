package ar.edu.ub.club.reservas.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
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
import ar.edu.ub.club.compartido.dominio.Reloj;
import ar.edu.ub.club.compartido.excepciones.ConcurrenciaException;
import ar.edu.ub.club.compartido.excepciones.ErrorNegocio;
import ar.edu.ub.club.compartido.ui.FormatoUI;
import ar.edu.ub.club.compartido.ui.OpcionSeleccion;
import ar.edu.ub.club.notificaciones.aplicacion.ServicioNotificaciones;
import ar.edu.ub.club.recursos.aplicacion.ServicioRecursos;
import ar.edu.ub.club.recursos.dominio.Cancha;
import ar.edu.ub.club.reservas.aplicacion.FiltroReservas;
import ar.edu.ub.club.reservas.aplicacion.ServicioReservas;
import ar.edu.ub.club.reservas.dominio.Reserva;
import ar.edu.ub.club.reservas.dominio.ValidadorTurnoLibre;
import ar.edu.ub.club.socios.aplicacion.SocioActual;
import ar.edu.ub.club.socios.dominio.Socio;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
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

    /** Momento actual del club en las pruebas. */
    private static final LocalDateTime AHORA = LocalDateTime.of(2026, 11, 20, 18, 30);

    /** Reloj simulado que devuelve {@code AHORA} y su fecha. */
    private Reloj reloj;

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
        reloj = mock(Reloj.class);
        when(reloj.ahora()).thenReturn(AHORA);
        when(reloj.hoy()).thenReturn(AHORA.toLocalDate());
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
        verify(pantalla).cerrarConExito("Reserva confirmada para el " + FormatoUI.fecha(turno.fecha())
                + " de 18:00 a 19:00 en Cancha 10");
    }

    /**
     * P-20 en una reserva manual confirma con el apellido y el nombre del socio y los datos de la reserva (P-32).
     *
     * <p>Casos de uso: CU-28
     */
    @Test
    void confirmarReservaManualMuestraSocio() {
        PantallaConfirmarReserva pantalla = mock(PantallaConfirmarReserva.class);
        PresentadorConfirmarReserva presentador = new PresentadorConfirmarReserva(reservas, mock(SocioActual.class),
                mock(UsuarioActual.class));
        presentador.vincular(pantalla);
        Socio socio = mock(Socio.class);
        when(socio.getApellido()).thenReturn("Ruiz");
        when(socio.getNombre()).thenReturn("Pedro");
        Reserva registrada = mock(Reserva.class);
        when(registrada.getSocio()).thenReturn(socio);
        when(reservas.registrarReservaManual(any(), eq(5L), eq(10L), any())).thenReturn(registrada);

        presentador.alAbrir(turno, 5L, "Ruiz, Pedro (30111222)");
        presentador.alConfirmar();

        verify(pantalla).cerrarConExito("Reserva registrada para Ruiz, Pedro el " + FormatoUI.fecha(turno.fecha())
                + " de 18:00 a 19:00 en Cancha 10");
    }

    /**
     * P-21 arranca con «Vigentes» (CONFIRMADA) y las fechas de hoy a hoy + 30 días, donde «hoy» es la fecha del
     * reloj del club inyectado ({@code Reloj.hoy()}), no la del sistema (MODELO §12.4, punto 10).
     *
     * <p>Casos de uso: CU-29
     */
    @Test
    void misReservasFiltroInicial() {
        PantallaMisReservas pantalla = mock(PantallaMisReservas.class);
        PresentadorMisReservas presentador = new PresentadorMisReservas(reservas, notificaciones, agenda,
                mock(SocioActual.class), mock(UsuarioActual.class), reloj);
        presentador.vincular(pantalla);

        presentador.cargarInicial();

        LocalDate hoy = LocalDate.of(2026, 11, 20);
        verify(pantalla).mostrarFiltro(hoy, LocalDate.of(2026, 12, 20), "CONFIRMADA");
        ArgumentCaptor<FiltroReservas> filtro = ArgumentCaptor.forClass(FiltroReservas.class);
        verify(reservas).consultarReservasPropias(any(), filtro.capture());
        assertEquals("CONFIRMADA", filtro.getValue().getEstado());
        assertEquals(hoy, filtro.getValue().getDesde());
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
                mock(SocioActual.class), mock(UsuarioActual.class), reloj);
        presentador.vincular(pantalla);

        presentador.alCancelar(8L, 1);
        doThrow(new ConcurrenciaException("Reserva", 9L)).when(reservas).cancelarReservaPropia(any(), eq(9L), any());
        presentador.alCancelar(9L, 1);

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
                notificaciones, agenda, mock(UsuarioActual.class), reloj);
        presentador.vincular(pantalla);

        presentador.alCancelar(8L, 1, "Lluvia intensa");
        doThrow(new ConcurrenciaException("Reserva", 9L)).when(reservas)
                .cancelarReservaAdministrativa(any(), eq(9L), any(), any());
        presentador.alCancelar(9L, 1, "Lluvia intensa");

        verify(reservas).consultarReserva(8L);
        verify(reservas).consultarReserva(9L);
        verify(pantalla, times(2)).mostrarDetalle(any());
    }

    /**
     * P-21 y P-22 envían a la fachada la versión de la reserva que vio el usuario (control optimista).
     *
     * <p>Casos de uso: CU-30, CU-33
     */
    @Test
    void cancelacionesEnvianLaVersionMostrada() {
        PresentadorMisReservas misReservas = new PresentadorMisReservas(reservas, notificaciones, agenda,
                mock(SocioActual.class), mock(UsuarioActual.class), reloj);
        misReservas.vincular(mock(PantallaMisReservas.class));
        PresentadorReservasClub club = new PresentadorReservasClub(mock(ServicioRecursos.class), reservas,
                notificaciones, agenda, mock(UsuarioActual.class), reloj);
        club.vincular(mock(PantallaReservasClub.class));

        misReservas.alCancelar(8L, 3);
        club.alCancelar(9L, 5, "Lluvia intensa");

        verify(reservas).cancelarReservaPropia(any(), eq(8L), eq(3));
        verify(reservas).cancelarReservaAdministrativa(any(), eq(9L), eq(5), eq("Lluvia intensa"));
    }

    /**
     * P-22 carga el filtro «Cancha» con todas las canchas y, al elegir un deporte, con las de ese deporte.
     *
     * <p>Casos de uso: CU-31
     */
    @Test
    void reservasClubFiltroDeCanchaSegunDeporte() {
        PantallaReservasClub pantalla = mock(PantallaReservasClub.class);
        ServicioRecursos recursos = mock(ServicioRecursos.class);
        Cancha uno = mock(Cancha.class);
        when(uno.getId()).thenReturn(1L);
        when(uno.getNombre()).thenReturn("Pádel 1");
        Cancha dos = mock(Cancha.class);
        when(dos.getId()).thenReturn(2L);
        when(dos.getNombre()).thenReturn("Tenis 1");
        when(recursos.listarCanchas(null)).thenReturn(List.of(uno, dos));
        when(recursos.listarCanchas(7L)).thenReturn(List.of(uno));
        PresentadorReservasClub presentador = new PresentadorReservasClub(recursos, reservas, notificaciones, agenda,
                mock(UsuarioActual.class), reloj);
        presentador.vincular(pantalla);

        presentador.cargar(new FiltroReservas());
        presentador.alCambiarDeporte(7L);

        verify(pantalla).mostrarCanchas(List.of(new OpcionSeleccion(1L, "Pádel 1"), new OpcionSeleccion(2L, "Tenis 1")));
        verify(pantalla).mostrarCanchas(List.of(new OpcionSeleccion(1L, "Pádel 1")));
    }

    /**
     * Una vista nueva de P-22 (segunda visita, por ejemplo al volver de P-23) vuelve a recibir los filtros de deporte
     * aunque el presentador, de alcance de UI, ya se hubiera cargado.
     *
     * <p>Casos de uso: CU-31, CU-32
     */
    @Test
    void reservasClubVuelveALlenarLosFiltrosEnCadaVista() {
        ServicioRecursos recursos = mock(ServicioRecursos.class);
        when(recursos.listarDeportes()).thenReturn(List.of());
        PresentadorReservasClub presentador = new PresentadorReservasClub(recursos, reservas, notificaciones, agenda,
                mock(UsuarioActual.class), reloj);
        PantallaReservasClub primera = mock(PantallaReservasClub.class);
        presentador.vincular(primera);
        presentador.cargar(new FiltroReservas());
        PantallaReservasClub segunda = mock(PantallaReservasClub.class);
        presentador.vincular(segunda);
        presentador.cargar(new FiltroReservas());

        verify(primera).mostrarFiltros(List.of());
        verify(segunda).mostrarFiltros(List.of());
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
                mock(ServicioRecursos.class), agenda, mock(UsuarioActual.class), reloj);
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
                mock(ServicioRecursos.class), agenda, mock(UsuarioActual.class), reloj);
        presentador.vincular(pantalla);
        FiltroDisponibilidad filtro = new FiltroDisponibilidad();
        filtro.setFecha(turno.fecha());
        when(reservas.modificarReserva(any(), any(), any(), eq(10L), any()))
                .thenThrow(new ErrorNegocio("Socio inactivo"));

        presentador.alConsultarTurnos(filtro);
        presentador.alGuardar(turno);

        verify(agenda, times(1)).consultarDisponibilidad(filtro);
    }

    /**
     * Crea una reserva simulada (stubs profundos) que es vigente o no en {@code AHORA}.
     *
     * <p>Casos de uso: CU-30, CU-33
     * @param id identificador
     * @param vigente resultado de {@code esVigente(AHORA)}
     * @return reserva simulada
     */
    private static Reserva reserva(Long id, boolean vigente) {
        Reserva r = mock(Reserva.class, RETURNS_DEEP_STUBS);
        when(r.getId()).thenReturn(id);
        when(r.esVigente(AHORA)).thenReturn(vigente);
        return r;
    }

    /**
     * P-22 marca como cancelables solo las reservas confirmadas cuyo turno no comenzó según el reloj del club
     * ({@code Reserva.esVigente(reloj.ahora())}), en la grilla y en el detalle.
     *
     * <p>Casos de uso: CU-31, CU-33
     */
    @Test
    @SuppressWarnings("unchecked")
    void reservasClubMarcaCancelablesConElReloj() {
        PantallaReservasClub pantalla = mock(PantallaReservasClub.class);
        PresentadorReservasClub presentador = new PresentadorReservasClub(mock(ServicioRecursos.class), reservas,
                notificaciones, agenda, mock(UsuarioActual.class), reloj);
        presentador.vincular(pantalla);
        Reserva futura = reserva(1L, true);
        Reserva comenzada = reserva(2L, false);
        when(reservas.consultarReservasClub(any())).thenReturn(List.of(futura, comenzada));
        when(reservas.consultarReserva(2L)).thenReturn(comenzada);

        presentador.cargar(new FiltroReservas());
        presentador.alSeleccionar(2L);

        ArgumentCaptor<List<FilaReserva>> filas = ArgumentCaptor.forClass(List.class);
        verify(pantalla).mostrarReservas(filas.capture());
        assertTrue(filas.getValue().get(0).cancelable());
        assertFalse(filas.getValue().get(1).cancelable());
        ArgumentCaptor<DetalleReserva> detalle = ArgumentCaptor.forClass(DetalleReserva.class);
        verify(pantalla).mostrarDetalle(detalle.capture());
        assertFalse(detalle.getValue().cancelable());
        assertFalse(detalle.getValue().aFila().cancelable());
    }

    /**
     * P-21 marca como cancelable el detalle de una reserva cuyo turno no comenzó según el reloj del club.
     *
     * <p>Casos de uso: CU-29, CU-30
     */
    @Test
    @SuppressWarnings("unchecked")
    void misReservasMarcaCancelablesConElReloj() {
        PantallaMisReservas pantalla = mock(PantallaMisReservas.class);
        PresentadorMisReservas presentador = new PresentadorMisReservas(reservas, notificaciones, agenda,
                mock(SocioActual.class), mock(UsuarioActual.class), reloj);
        presentador.vincular(pantalla);
        Reserva futura = reserva(1L, true);
        Reserva comenzada = reserva(2L, false);
        when(reservas.consultarReservasPropias(any(), any())).thenReturn(List.of(futura, comenzada));
        when(reservas.consultarReserva(1L)).thenReturn(futura);

        presentador.cargar(new FiltroReservas());
        presentador.alVerDetalle(1L);

        ArgumentCaptor<List<FilaReserva>> filas = ArgumentCaptor.forClass(List.class);
        verify(pantalla).mostrarReservas(filas.capture());
        assertTrue(filas.getValue().get(0).cancelable());
        assertFalse(filas.getValue().get(1).cancelable());
        ArgumentCaptor<DetalleReserva> detalle = ArgumentCaptor.forClass(DetalleReserva.class);
        verify(pantalla).mostrarDetalle(detalle.capture());
        assertTrue(detalle.getValue().cancelable());
    }

    /**
     * P-23, después de guardar la modificación, vuelve a P-22 con el detalle de la reserva modificada (CU-32 paso
     * 16), y P-22 al entrar con esa reserva carga la grilla y muestra su detalle.
     *
     * <p>Casos de uso: CU-32
     */
    @Test
    void modificarVuelveConElDetalleDeLaReserva() {
        PantallaModificarReserva pantallaModificar = mock(PantallaModificarReserva.class);
        PresentadorModificarReserva modificar = new PresentadorModificarReserva(reservas,
                mock(ServicioRecursos.class), agenda, mock(UsuarioActual.class), reloj);
        modificar.vincular(pantallaModificar);
        when(reservas.modificarReserva(any(), any(), any(), eq(10L), any())).thenReturn(mock(Reserva.class));
        modificar.cargar(7L);

        modificar.alGuardar(turno);

        verify(pantallaModificar).mostrarMensaje("La reserva fue modificada.");
        verify(pantallaModificar).volverConDetalle(7L);

        PantallaReservasClub pantallaClub = mock(PantallaReservasClub.class);
        PresentadorReservasClub club = new PresentadorReservasClub(mock(ServicioRecursos.class), reservas,
                notificaciones, agenda, mock(UsuarioActual.class), reloj);
        club.vincular(pantallaClub);
        FiltroReservas delDia = new FiltroReservas();

        club.cargarConDetalle(delDia, 7L);

        verify(reservas).consultarReservasClub(delDia);
        verify(reservas, times(2)).consultarReserva(7L);
        verify(pantallaClub).mostrarDetalle(any());
    }
}
