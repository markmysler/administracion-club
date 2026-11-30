package ar.edu.ub.club.reservas.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import ar.edu.ub.club.accesos.aplicacion.UsuarioActual;
import ar.edu.ub.club.accesos.dominio.EstadoCuenta;
import ar.edu.ub.club.agenda.aplicacion.FiltroDisponibilidad;
import ar.edu.ub.club.agenda.aplicacion.ServicioAgenda;
import ar.edu.ub.club.agenda.dominio.EstadoTurno;
import ar.edu.ub.club.agenda.dominio.ReglaReserva;
import ar.edu.ub.club.agenda.dominio.Turno;
import ar.edu.ub.club.agenda.dominio.TurnoDisponible;
import ar.edu.ub.club.compartido.dominio.Reloj;
import ar.edu.ub.club.compartido.seguridad.ControlAcceso;
import ar.edu.ub.club.compartido.ui.OpcionSeleccion;
import ar.edu.ub.club.cuotas.dominio.Cuota;
import ar.edu.ub.club.cuotas.ui.FilaCuota;
import ar.edu.ub.club.grupos.dominio.GrupoFamiliar;
import ar.edu.ub.club.recursos.aplicacion.ServicioRecursos;
import ar.edu.ub.club.recursos.dominio.Cancha;
import ar.edu.ub.club.recursos.dominio.Deporte;
import ar.edu.ub.club.reservas.aplicacion.FiltroReservas;
import ar.edu.ub.club.reservas.aplicacion.ServicioReservas;
import ar.edu.ub.club.reservas.dominio.Reserva;
import ar.edu.ub.club.socios.aplicacion.CriterioBusquedaSocio;
import ar.edu.ub.club.socios.aplicacion.FichaSocio;
import ar.edu.ub.club.socios.aplicacion.ServicioSocios;
import ar.edu.ub.club.socios.dominio.Socio;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

/**
 * Prueba del presentador de P-19 con una pantalla y fachadas dobles de Mockito (sin Vaadin): filtros iniciales,
 * rango del calendario, deporte obligatorio, búsqueda de socios activos y texto del socio para P-20.
 *
 * <p>Casos de uso: CU-26, CU-28
 */
class PresentadorDisponibilidadCanchasTest {

    /** Fachada de recursos simulada. */
    private ServicioRecursos recursos;

    /** Fachada de agenda simulada. */
    private ServicioAgenda agenda;

    /** Fachada de socios simulada. */
    private ServicioSocios socios;

    /** Fachada de reservas simulada (ocupantes de los turnos para el administrador). */
    private ServicioReservas reservas;

    /** Control de acceso simulado. */
    private ControlAcceso controlAcceso;

    /** Pantalla simulada. */
    private PantallaDisponibilidadCanchas pantalla;

    /** Fecha de hoy que devuelve el reloj del club simulado. */
    private static final LocalDate HOY = LocalDate.of(2026, 11, 20);

    /** Presentador bajo prueba. */
    private PresentadorDisponibilidadCanchas presentador;

    /**
     * Arma el presentador con colaboradores simulados.
     *
     * <p>Casos de uso: CU-26, CU-28
     */
    @BeforeEach
    void preparar() {
        recursos = mock(ServicioRecursos.class);
        agenda = mock(ServicioAgenda.class);
        socios = mock(ServicioSocios.class);
        controlAcceso = mock(ControlAcceso.class);
        pantalla = mock(PantallaDisponibilidadCanchas.class);
        reservas = mock(ServicioReservas.class);
        Reloj reloj = mock(Reloj.class);
        when(reloj.hoy()).thenReturn(HOY);
        presentador = new PresentadorDisponibilidadCanchas(recursos, agenda, socios, reservas,
                mock(UsuarioActual.class), controlAcceso, reloj);
        presentador.vincular(pantalla);
    }

    /**
     * Crea un deporte simulado.
     *
     * <p>Casos de uso: CU-26
     * @param id identificador
     * @param activo si está activo
     * @return deporte
     */
    private static Deporte deporte(Long id, boolean activo) {
        Deporte d = mock(Deporte.class);
        when(d.getId()).thenReturn(id);
        when(d.getNombre()).thenReturn("Deporte " + id);
        when(d.estaActivo()).thenReturn(activo);
        return d;
    }

    /**
     * Crea una cancha simulada disponible del deporte indicado.
     *
     * <p>Casos de uso: CU-26
     * @param id identificador
     * @param deporte deporte de la cancha
     * @return cancha
     */
    private static Cancha cancha(Long id, Deporte deporte) {
        Cancha c = mock(Cancha.class);
        when(c.getId()).thenReturn(id);
        when(c.getNombre()).thenReturn("Cancha " + id);
        when(c.getDeporte()).thenReturn(deporte);
        when(c.estaDisponibleParaReservar()).thenReturn(true);
        return c;
    }

    /**
     * Sin deportes activos, la pantalla deshabilita los filtros y muestra el mensaje del flujo Sin deportes activos.
     *
     * <p>Casos de uso: CU-26
     */
    @Test
    void sinDeportesActivosDeshabilitaFiltros() {
        Deporte inactivo = deporte(1L, false);
        when(recursos.listarDeportes()).thenReturn(List.of(inactivo));

        presentador.cargar();

        verify(pantalla).mostrarSinDeportes("No hay canchas disponibles para reservar.");
        verify(pantalla, never()).mostrarFiltros(anyList(), anyList());
    }

    /**
     * Al cargar, el combo de canchas trae solo las del primer deporte activo y el calendario va de hoy a hoy +
     * anticipación máxima, con «hoy» tomado del reloj del club inyectado (MODELO §12.4, punto 10).
     *
     * <p>Casos de uso: CU-26
     */
    @SuppressWarnings("unchecked")
    @Test
    void cargaLimitaCanchasAlPrimerDeporteYRangoDesdeHoy() {
        Deporte inactivo = deporte(1L, false);
        Deporte tenis = deporte(2L, true);
        Deporte padel = deporte(3L, true);
        when(recursos.listarDeportes()).thenReturn(List.of(inactivo, tenis, padel));
        Cancha deTenis = cancha(10L, tenis);
        Cancha dePadel = cancha(20L, padel);
        when(recursos.listarCanchas(null)).thenReturn(List.of(deTenis, dePadel));
        ReglaReserva regla = mock(ReglaReserva.class);
        when(regla.getAnticipacionMaximaDias()).thenReturn(14);
        when(regla.getAnticipacionMinimaHoras()).thenReturn(48);
        when(agenda.consultarReglas()).thenReturn(regla);

        presentador.cargar();

        ArgumentCaptor<List<OpcionSeleccion>> deportes = ArgumentCaptor.forClass(List.class);
        ArgumentCaptor<List<OpcionSeleccion>> canchas = ArgumentCaptor.forClass(List.class);
        verify(pantalla).mostrarFiltros(deportes.capture(), canchas.capture());
        assertEquals(List.of(2L, 3L), deportes.getValue().stream().map(OpcionSeleccion::id).toList());
        assertEquals(List.of(10L), canchas.getValue().stream().map(OpcionSeleccion::id).toList());
        verify(pantalla).mostrarRangoCalendario(HOY, LocalDate.of(2026, 12, 4));
    }

    /**
     * Consultar sin deporte marca el campo y no llama a la fachada.
     *
     * <p>Casos de uso: CU-26
     */
    @Test
    void consultarExigeDeporte() {
        FiltroDisponibilidad filtro = new FiltroDisponibilidad();
        filtro.setFecha(LocalDate.now());

        presentador.alConsultar(filtro);

        verify(pantalla).marcarCampo(eq("idDeporte"), anyString());
        verify(agenda, never()).consultarDisponibilidad(any());
    }

    /**
     * La búsqueda de socios exige de 2 a 60 caracteres.
     *
     * <p>Casos de uso: CU-28
     */
    @Test
    void busquedaDeSocioValidaLargo() {
        CriterioBusquedaSocio corto = new CriterioBusquedaSocio();
        corto.setTexto(" a ");
        CriterioBusquedaSocio largo = new CriterioBusquedaSocio();
        largo.setTexto("x".repeat(61));

        presentador.alBuscarSocio(corto);
        presentador.alBuscarSocio(largo);

        verify(pantalla, org.mockito.Mockito.times(2)).marcarCampo(eq("texto"), anyString());
        verify(socios, never()).buscarSocios(any());
    }

    /**
     * La búsqueda de socios se limita a los de estado ACTIVA.
     *
     * <p>Casos de uso: CU-28
     */
    @Test
    void busquedaDeSocioSoloActivos() {
        CriterioBusquedaSocio criterio = new CriterioBusquedaSocio();
        criterio.setTexto(" Pérez ");
        when(socios.buscarSocios(any())).thenReturn(List.of());

        presentador.alBuscarSocio(criterio);

        ArgumentCaptor<CriterioBusquedaSocio> enviado = ArgumentCaptor.forClass(CriterioBusquedaSocio.class);
        verify(socios).buscarSocios(enviado.capture());
        assertEquals("Pérez", enviado.getValue().getTexto());
        assertEquals(EstadoCuenta.ACTIVA, enviado.getValue().getEstado());
    }

    /**
     * Al elegir un turno libre, P-20 recibe el socio como «apellido, nombre (DNI)».
     *
     * <p>Casos de uso: CU-28
     */
    @Test
    void turnoElegidoLlevaTextoDelSocio() {
        Socio socio = mock(Socio.class);
        when(socio.getId()).thenReturn(5L);
        when(socio.getDni()).thenReturn("30111222");
        when(socio.getApellido()).thenReturn("Pérez");
        when(socio.getNombre()).thenReturn("Ana");
        when(socio.getEstado()).thenReturn(EstadoCuenta.ACTIVA);
        FichaSocio ficha = mock(FichaSocio.class);
        when(ficha.getSocio()).thenReturn(socio);
        when(socios.consultarSocio(5L)).thenReturn(ficha);
        FilaTurno turno = new FilaTurno(10L, "Cancha 10", "Tenis", LocalDate.now(), LocalTime.of(18, 0),
                LocalTime.of(19, 0), "LIBRE", null);

        presentador.alElegirSocio(5L);
        presentador.alElegirTurno(turno);

        verify(pantalla).abrirConfirmacion(turno, 5L, "Pérez, Ana (30111222)");
    }

    /**
     * Arma una consulta de disponibilidad con un turno OCUPADO (18 a 19) y uno LIBRE (19 a 20) de la cancha 10 y una
     * reserva confirmada de Pérez, Ana en el turno ocupado.
     *
     * <p>Casos de uso: CU-26
     * @param fecha fecha consultada
     * @return filtro de la consulta
     */
    private FiltroDisponibilidad prepararTurnoOcupado(LocalDate fecha) {
        Deporte tenis = deporte(2L, true);
        Cancha c = cancha(10L, tenis);
        Turno ocupado = new Turno(fecha, LocalTime.of(18, 0), LocalTime.of(19, 0));
        Turno libre = new Turno(fecha, LocalTime.of(19, 0), LocalTime.of(20, 0));
        FiltroDisponibilidad filtro = new FiltroDisponibilidad();
        filtro.setFecha(fecha);
        filtro.setIdDeporte(2L);
        when(agenda.consultarDisponibilidad(filtro)).thenReturn(List.of(
                new TurnoDisponible(c, ocupado, EstadoTurno.OCUPADO), new TurnoDisponible(c, libre, EstadoTurno.LIBRE)));
        Socio socio = mock(Socio.class);
        when(socio.getApellido()).thenReturn("Pérez");
        when(socio.getNombre()).thenReturn("Ana");
        Reserva r = mock(Reserva.class);
        when(r.getCancha()).thenReturn(c);
        when(r.getTurno()).thenReturn(ocupado);
        when(r.getSocio()).thenReturn(socio);
        when(reservas.consultarReservasClub(any())).thenReturn(List.of(r));
        return filtro;
    }

    /**
     * Al administrador la grilla le muestra en «Ocupado por» el socio de la reserva confirmada que ocupa el turno,
     * con las reservas confirmadas de la fecha y el deporte consultados (CU-26 restricciones).
     *
     * <p>Casos de uso: CU-26, CU-28
     */
    @SuppressWarnings("unchecked")
    @Test
    void administradorVeQuienOcupaElTurno() {
        LocalDate fecha = LocalDate.now().plusDays(1);
        FiltroDisponibilidad filtro = prepararTurnoOcupado(fecha);
        when(controlAcceso.tienePermiso(any(), any())).thenReturn(true);

        presentador.alConsultar(filtro);

        ArgumentCaptor<List<FilaTurno>> filas = ArgumentCaptor.forClass(List.class);
        verify(pantalla).mostrarTurnos(filas.capture());
        assertEquals("Pérez, Ana", filas.getValue().get(0).ocupadoPor());
        assertNull(filas.getValue().get(1).ocupadoPor());
        ArgumentCaptor<FiltroReservas> criterio = ArgumentCaptor.forClass(FiltroReservas.class);
        verify(reservas).consultarReservasClub(criterio.capture());
        assertEquals(fecha, criterio.getValue().getDesde());
        assertEquals(fecha, criterio.getValue().getHasta());
        assertEquals(2L, criterio.getValue().getIdDeporte());
        assertEquals("CONFIRMADA", criterio.getValue().getEstado());
    }

    /**
     * Al socio la grilla no le muestra quién ocupa el turno y no se consultan las reservas del club (RN-20).
     *
     * <p>Casos de uso: CU-26, CU-27
     */
    @SuppressWarnings("unchecked")
    @Test
    void socioNoVeQuienOcupaElTurno() {
        FiltroDisponibilidad filtro = prepararTurnoOcupado(LocalDate.now().plusDays(1));
        when(controlAcceso.tienePermiso(any(), any())).thenReturn(false);

        presentador.alConsultar(filtro);

        ArgumentCaptor<List<FilaTurno>> filas = ArgumentCaptor.forClass(List.class);
        verify(pantalla).mostrarTurnos(filas.capture());
        assertNull(filas.getValue().get(0).ocupadoPor());
        assertEquals("OCUPADO", filas.getValue().get(0).estado());
        verify(reservas, never()).consultarReservasClub(any());
    }

    /**
     * Crea una cuota simulada con período, fecha de emisión y si está vencida.
     *
     * <p>Casos de uso: CU-28
     * @param periodo período AAAA-MM
     * @param emision fecha de emisión
     * @param vencida resultado de {@code estaVencida()}
     * @return cuota simulada
     */
    private static Cuota cuota(String periodo, LocalDate emision, boolean vencida) {
        Cuota c = mock(Cuota.class, org.mockito.Mockito.RETURNS_DEEP_STUBS);
        when(c.getPeriodo()).thenReturn(periodo);
        when(c.getFechaEmision()).thenReturn(emision);
        when(c.estaVencida()).thenReturn(vencida);
        return c;
    }

    /**
     * Elige el socio 5 con un grupo que tiene o no una cuota vencida y las cuotas indicadas, y devuelve la cuota
     * que recibe la pantalla.
     *
     * <p>Casos de uso: CU-28
     * @param conVencida resultado de {@code GrupoFamiliar.tieneCuotaVencida()}
     * @param cuotas estado de cuenta de la ficha
     * @return cuota mostrada ({@code null} si ninguna)
     */
    private FilaCuota cuotaMostrada(boolean conVencida, List<Cuota> cuotas) {
        Socio socio = mock(Socio.class);
        when(socio.getEstado()).thenReturn(EstadoCuenta.ACTIVA);
        GrupoFamiliar grupo = mock(GrupoFamiliar.class);
        when(grupo.tieneCuotaVencida()).thenReturn(conVencida);
        FichaSocio ficha = mock(FichaSocio.class);
        when(ficha.getSocio()).thenReturn(socio);
        when(ficha.getGrupo()).thenReturn(grupo);
        when(ficha.getEstadoCuenta()).thenReturn(cuotas);
        when(socios.consultarSocio(5L)).thenReturn(ficha);

        presentador.alElegirSocio(5L);

        ArgumentCaptor<FilaCuota> mostrada = ArgumentCaptor.forClass(FilaCuota.class);
        verify(pantalla).mostrarSocioElegido(any(), mostrada.capture());
        return mostrada.getValue();
    }

    /**
     * Con una cuota vencida en el grupo, P-19 muestra la cuota vencida aunque haya una emitida después (el mismo
     * criterio, «alguna vencida», con el que se rechaza la reserva).
     *
     * <p>Casos de uso: CU-28
     */
    @Test
    void socioElegidoMuestraLaCuotaVencida() {
        Cuota vencida = cuota("2026-09", LocalDate.of(2026, 9, 1), true);
        Cuota ultima = cuota("2026-10", LocalDate.of(2026, 10, 1), false);

        FilaCuota mostrada = cuotaMostrada(true, List.of(ultima, vencida));

        assertEquals("2026-09", mostrada.periodo());
    }

    /**
     * Con varias cuotas vencidas, P-19 muestra la más antigua (decisión del usuario, MODELO §12.3).
     *
     * <p>Casos de uso: CU-28
     */
    @Test
    void socioElegidoConVariasVencidasMuestraLaMasAntigua() {
        Cuota agosto = cuota("2026-08", LocalDate.of(2026, 8, 1), true);
        Cuota septiembre = cuota("2026-09", LocalDate.of(2026, 9, 1), true);
        Cuota octubre = cuota("2026-10", LocalDate.of(2026, 10, 1), false);

        FilaCuota mostrada = cuotaMostrada(true, List.of(septiembre, octubre, agosto));

        assertEquals("2026-08", mostrada.periodo());
    }

    /**
     * Sin cuotas vencidas, P-19 muestra la cuota más reciente.
     *
     * <p>Casos de uso: CU-28
     */
    @Test
    void socioElegidoSinVencidaMuestraLaUltima() {
        Cuota anterior = cuota("2026-09", LocalDate.of(2026, 9, 1), false);
        Cuota ultima = cuota("2026-10", LocalDate.of(2026, 10, 1), false);

        FilaCuota mostrada = cuotaMostrada(false, List.of(anterior, ultima));

        assertEquals("2026-10", mostrada.periodo());
    }

    /**
     * La columna «Estado» de P-19 muestra «Libre», «Ocupado» y «No disponible» en lugar de los nombres del enum.
     *
     * <p>Casos de uso: CU-26
     */
    @Test
    void estadoDelTurnoLegible() {
        FilaTurno libre = new FilaTurno(1L, "C", "D", LocalDate.now(), LocalTime.of(18, 0), LocalTime.of(19, 0),
                "LIBRE", null);
        FilaTurno ocupado = new FilaTurno(1L, "C", "D", LocalDate.now(), LocalTime.of(18, 0), LocalTime.of(19, 0),
                "OCUPADO", null);
        FilaTurno noDisponible = new FilaTurno(1L, "C", "D", LocalDate.now(), LocalTime.of(18, 0),
                LocalTime.of(19, 0), "NO_DISPONIBLE", null);

        assertEquals("Libre", libre.estadoTexto());
        assertEquals("Ocupado", ocupado.estadoTexto());
        assertEquals("No disponible", noDisponible.estadoTexto());
    }
}
