package ar.edu.ub.club.reservas.ui;

import ar.edu.ub.club.accesos.aplicacion.UsuarioActual;
import ar.edu.ub.club.accesos.dominio.EstadoCuenta;
import ar.edu.ub.club.agenda.aplicacion.FiltroDisponibilidad;
import ar.edu.ub.club.agenda.aplicacion.ServicioAgenda;
import ar.edu.ub.club.agenda.dominio.ReglaReserva;
import ar.edu.ub.club.agenda.dominio.TurnoDisponible;
import ar.edu.ub.club.compartido.dominio.Reloj;
import ar.edu.ub.club.compartido.seguridad.ControlAcceso;
import ar.edu.ub.club.compartido.seguridad.Permiso;
import ar.edu.ub.club.compartido.ui.OpcionSeleccion;
import ar.edu.ub.club.compartido.ui.PresentadorBase;
import ar.edu.ub.club.cuotas.dominio.Cuota;
import ar.edu.ub.club.cuotas.ui.FilaCuota;
import ar.edu.ub.club.recursos.aplicacion.ServicioRecursos;
import ar.edu.ub.club.recursos.dominio.Cancha;
import ar.edu.ub.club.recursos.dominio.Deporte;
import ar.edu.ub.club.reservas.aplicacion.FiltroReservas;
import ar.edu.ub.club.reservas.aplicacion.ServicioReservas;
import ar.edu.ub.club.reservas.dominio.Reserva;
import ar.edu.ub.club.socios.aplicacion.CriterioBusquedaSocio;
import ar.edu.ub.club.socios.aplicacion.FichaSocio;
import ar.edu.ub.club.socios.aplicacion.ServicioSocios;
import ar.edu.ub.club.socios.ui.FilaSocio;
import com.vaadin.flow.spring.annotation.SpringComponent;
import com.vaadin.flow.spring.annotation.UIScope;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/**
 * Presentador de la pantalla P-19 (MVP, Vista Pasiva): grilla de turnos por cancha y horario para una fecha, con
 * filtros por deporte y cancha; para el administrador, quién ocupa cada turno y la elección del socio de una
 * reserva manual. No usa tipos de Vaadin; cada llamada a una fachada va dentro de {@code ejecutar}/{@code
 * consultar} de {@code PresentadorBase} (sec_cu26_p1, sec_cu27_p1, sec_cu28_p1, sec_cu28_p2).
 *
 * <p>Casos de uso: CU-26, CU-27, CU-28
 */
@SpringComponent
@UIScope
public class PresentadorDisponibilidadCanchas extends PresentadorBase<PantallaDisponibilidadCanchas> {

    /** Fachada de recursos (deportes y canchas de los filtros). */
    private final ServicioRecursos servicioRecursos;

    /** Fachada de agenda (reglas y disponibilidad). */
    private final ServicioAgenda servicioAgenda;

    /** Fachada de socios (búsqueda y ficha del socio de una reserva manual). */
    private final ServicioSocios servicioSocios;

    /** Fachada de reservas (reservas confirmadas de la fecha, para mostrar al administrador quién ocupa cada turno). */
    private final ServicioReservas servicioReservas;

    /** Cuenta de la sesión. */
    private final UsuarioActual usuarioActual;

    /** Verificación polimórfica de permisos (¿es administrativo?). */
    private final ControlAcceso controlAcceso;

    /** Reloj del club: fecha de hoy para el rango consultable del calendario (MODELO §12.4, punto 10). */
    private final Reloj reloj;

    /** Mensaje que reemplaza la grilla cuando no hay deportes activos (CU-26 flujo Sin deportes activos). */
    static final String SIN_DEPORTES = "No hay canchas disponibles para reservar.";

    /** Estado de las reservas que ocupan un turno (filtro de {@code reservasDelDia}). */
    private static final String ESTADO_CONFIRMADA = "CONFIRMADA";

    /** Largo mínimo del texto de búsqueda de socio (CU-28 paso 3). */
    private static final int MINIMO_BUSQUEDA = 2;

    /** Largo máximo del texto de búsqueda de socio (CU-28 paso 3). */
    private static final int MAXIMO_BUSQUEDA = 60;

    /** Socio elegido por el administrador para la reserva manual ({@code null}: reserva online del socio). */
    private Long idSocioElegido;

    /** Texto del socio elegido, «apellido, nombre (DNI)», que P-20 muestra en la reserva manual. */
    private String socioElegido;

    /**
     * Crea el presentador (bean de Spring de alcance de UI).
     *
     * <p>Casos de uso: CU-26, CU-27, CU-28
     * @param servicioRecursos fachada de recursos
     * @param servicioAgenda fachada de agenda
     * @param servicioSocios fachada de socios
     * @param servicioReservas fachada de reservas
     * @param usuarioActual cuenta de la sesión
     * @param controlAcceso verificación de permisos
     * @param reloj fecha actual del club ({@code Reloj.hoy()}); agregado en la versión 7.0 (MODELO §12.4, punto 10)
     */
    public PresentadorDisponibilidadCanchas(ServicioRecursos servicioRecursos, ServicioAgenda servicioAgenda,
                                            ServicioSocios servicioSocios, ServicioReservas servicioReservas,
                                            UsuarioActual usuarioActual, ControlAcceso controlAcceso, Reloj reloj) {
        this.servicioRecursos = servicioRecursos;
        this.servicioAgenda = servicioAgenda;
        this.servicioSocios = servicioSocios;
        this.servicioReservas = servicioReservas;
        this.usuarioActual = usuarioActual;
        this.controlAcceso = controlAcceso;
        this.reloj = reloj;
    }

    /**
     * {@code ServicioRecursos.listarDeportes()} y {@code listarCanchas(null)} (filtros: deportes activos, con el
     * primero elegido por omisión, y las canchas de ese deporte); sin deportes activos, {@code
     * pantalla.mostrarSinDeportes("No hay canchas disponibles para reservar.")} deshabilita los filtros (flujo Sin
     * deportes activos); {@code ServicioAgenda.consultarReglas(): ReglaReserva} para acotar el calendario de fechas
     * entre hoy y hoy + {@code anticipacionMaximaDias} (RN-13) → {@code pantalla.mostrarRangoCalendario(desde,
     * hasta)}; {@code pantalla.mostrarEleccionSocio(controlAcceso.tienePermiso(usuarioActual.obtener(),
     * GESTIONAR_RESERVAS_CLUB))}.
     *
     * <p>Casos de uso: CU-26, CU-28
     */
    public void cargar() {
        idSocioElegido = null;
        socioElegido = null;
        Optional<List<Deporte>> deportes = consultar(servicioRecursos::listarDeportes);
        if (deportes.isEmpty()) {
            return;
        }
        List<OpcionSeleccion> opcionesDeporte = deportes.get().stream().filter(Deporte::estaActivo)
                .map(d -> new OpcionSeleccion(d.getId(), d.getNombre())).toList();
        if (opcionesDeporte.isEmpty()) {
            pantalla.mostrarSinDeportes(SIN_DEPORTES);
            return;
        }
        Long idPrimerDeporte = opcionesDeporte.get(0).id();
        List<OpcionSeleccion> opcionesCancha = consultar(() -> servicioRecursos.listarCanchas(null))
                .map(canchas -> opcionesCancha(canchas.stream()
                        .filter(c -> c.getDeporte() != null && idPrimerDeporte.equals(c.getDeporte().getId()))
                        .toList()))
                .orElse(List.of());
        pantalla.mostrarFiltros(opcionesDeporte, opcionesCancha);
        consultar(servicioAgenda::consultarReglas).ifPresent(this::mostrarRango);
        pantalla.mostrarEleccionSocio(esAdministrativo());
    }

    /**
     * {@code ServicioRecursos.listarCanchas(idDeporte)} → {@code pantalla.mostrarCanchas(opciones)}.
     *
     * <p>Casos de uso: CU-26
     * @param idDeporte deporte elegido ({@code null}: sin deporte, el combo de canchas queda vacío)
     */
    public void alCambiarDeporte(Long idDeporte) {
        if (idDeporte == null) {
            pantalla.mostrarCanchas(List.of());
            return;
        }
        consultar(() -> servicioRecursos.listarCanchas(idDeporte))
                .ifPresent(canchas -> pantalla.mostrarCanchas(opcionesCancha(canchas)));
    }

    /**
     * {@code ServicioAgenda.consultarDisponibilidad(filtro): List<TurnoDisponible>} → {@code FilaTurno}. Al socio
     * se le muestran las filas sin ocupante ({@code FilaTurno.desde(t, false)}, RN-20); al administrador ({@code
     * controlAcceso.tienePermiso(usuarioActual.obtener(), GESTIONAR_RESERVAS_CLUB)}) se le muestra en «Ocupado por»
     * quién ocupa cada turno: el presentador pide las reservas confirmadas de la fecha, deporte y cancha con {@code
     * ServicioReservas.consultarReservasClub} y arma las filas con {@code FilaTurno.conOcupantes} (CU-26
     * restricciones). Los errores de la fecha (FA2 a FA4) los muestra {@code consultar}. El deporte y la fecha son
     * obligatorios.
     *
     * <p>Casos de uso: CU-26, CU-27, CU-28
     * @param filtro fecha, deporte y cancha
     */
    public void alConsultar(FiltroDisponibilidad filtro) {
        if (filtro == null || filtro.getFecha() == null) {
            pantalla.mostrarError("Elija la fecha a consultar.");
            return;
        }
        if (filtro.getIdDeporte() == null) {
            pantalla.marcarCampo("idDeporte", "Elija el deporte.");
            return;
        }
        boolean esAdministrador = esAdministrativo();
        consultar(() -> servicioAgenda.consultarDisponibilidad(filtro)).ifPresent(turnos -> {
            List<FilaTurno> filas = esAdministrador
                    ? FilaTurno.conOcupantes(turnos, reservasDelDia(filtro))
                    : turnos.stream().map((TurnoDisponible t) -> FilaTurno.desde(t, false)).toList();
            pantalla.mostrarTurnos(filas);
            if (filas.stream().noneMatch(f -> "LIBRE".equals(f.estado()))) {
                pantalla.mostrarMensaje("No hay turnos libres para la fecha elegida.");
            }
        });
    }

    /**
     * Valida que el texto tenga de 2 a 60 caracteres (si no, {@code pantalla.marcarCampo("texto", ...)}) y llama a
     * {@code ServicioSocios.buscarSocios(criterio)} con ese texto y el estado ACTIVA → {@code FilaSocio}; sin
     * coincidencias lo informa (CU-28 FA1).
     *
     * <p>Casos de uso: CU-28
     * @param criterio texto de búsqueda (DNI o apellido)
     */
    public void alBuscarSocio(CriterioBusquedaSocio criterio) {
        String texto = criterio == null || criterio.getTexto() == null ? "" : criterio.getTexto().trim();
        if (texto.length() < MINIMO_BUSQUEDA || texto.length() > MAXIMO_BUSQUEDA) {
            pantalla.marcarCampo("texto", "Ingrese entre " + MINIMO_BUSQUEDA + " y " + MAXIMO_BUSQUEDA + " caracteres.");
            return;
        }
        CriterioBusquedaSocio activos = new CriterioBusquedaSocio();
        activos.setTexto(texto);
        activos.setEstado(EstadoCuenta.ACTIVA);
        consultar(() -> servicioSocios.buscarSocios(activos)).ifPresent(socios -> {
            pantalla.mostrarSocios(socios.stream().map(FilaSocio::desde).toList());
            if (socios.isEmpty()) {
                pantalla.mostrarMensaje("No hay socios que coincidan con la búsqueda.");
            }
        });
    }

    /**
     * {@code ServicioSocios.consultarSocio(idSocio): FichaSocio} → {@code
     * pantalla.mostrarSocioElegido(FilaSocio.desde(ficha.socio), FilaCuota.desde(cuota, false))} («Cuota del
     * grupo») con el mismo criterio con el que la cadena de validadores rechaza la reserva ({@code
     * ValidadorSocioHabilitado}, RN-11): si {@code ficha.grupo.tieneCuotaVencida()}, la cuota vencida más antigua
     * de {@code ficha.estadoCuenta} (decisión del usuario, MODELO §12.3); si no, la cuota más reciente (null si no
     * hay). Así el aviso no muestra una
     * cuota al día cuando la reserva se va a rechazar. Guarda el socio elegido y su texto «apellido, nombre (DNI)»
     * para la confirmación (P-20).
     *
     * <p>Casos de uso: CU-28
     * @param idSocio socio elegido
     */
    public void alElegirSocio(Long idSocio) {
        consultar(() -> servicioSocios.consultarSocio(idSocio)).ifPresent((FichaSocio ficha) -> {
            idSocioElegido = idSocio;
            FilaSocio fila = FilaSocio.desde(ficha.getSocio());
            socioElegido = fila.apellido() + ", " + fila.nombre() + " (" + fila.dni() + ")";
            boolean conCuotaVencida = ficha.getGrupo() != null && ficha.getGrupo().tieneCuotaVencida();
            Cuota cuota = ficha.getEstadoCuenta() == null ? null : ficha.getEstadoCuenta().stream()
                    .filter(c -> c.getFechaEmision() != null)
                    .filter(c -> !conCuotaVencida || c.estaVencida())
                    .reduce((a, b) -> conCuotaVencida
                            ? (a.getFechaEmision().isAfter(b.getFechaEmision()) ? b : a)
                            : (a.getFechaEmision().isBefore(b.getFechaEmision()) ? b : a))
                    .orElse(null);
            pantalla.mostrarSocioElegido(fila,
                    cuota == null ? null : FilaCuota.desde(cuota, false));
        });
    }

    /**
     * {@code pantalla.abrirConfirmacion(turno, idSocioElegido, socioElegido)} (P-20). Solo un turno LIBRE puede reservarse; el
     * administrador debe elegir antes el socio.
     *
     * <p>Casos de uso: CU-27, CU-28
     * @param turno turno elegido en la grilla
     */
    public void alElegirTurno(FilaTurno turno) {
        if (turno == null || !"LIBRE".equals(turno.estado())) {
            pantalla.mostrarError("Elija un turno libre.");
            return;
        }
        if (idSocioElegido == null && esAdministrativo()) {
            pantalla.mostrarError("Elija primero el socio de la reserva.");
            return;
        }
        pantalla.abrirConfirmacion(turno, idSocioElegido, socioElegido);
    }

    /**
     * Indica si la cuenta de la sesión tiene GESTIONAR_RESERVAS_CLUB (ve el ocupante y registra reservas
     * manuales).
     *
     * <p>Casos de uso: CU-26, CU-28
     * @return true si es administrativa
     */
    private boolean esAdministrativo() {
        return controlAcceso.tienePermiso(usuarioActual.obtener(), Permiso.GESTIONAR_RESERVAS_CLUB);
    }

    /**
     * Reservas confirmadas de la fecha, el deporte y la cancha del filtro ({@code
     * ServicioReservas.consultarReservasClub}), con las que se completa «Ocupado por» para el administrador; si la
     * consulta falla, {@code consultar} muestra el error y la grilla queda sin ocupantes.
     *
     * <p>Casos de uso: CU-26, CU-28
     * @param filtro filtro de disponibilidad consultado
     * @return reservas confirmadas (vacía si la consulta falló)
     */
    private List<Reserva> reservasDelDia(FiltroDisponibilidad filtro) {
        FiltroReservas criterio = new FiltroReservas();
        criterio.setDesde(filtro.getFecha());
        criterio.setHasta(filtro.getFecha());
        criterio.setIdDeporte(filtro.getIdDeporte());
        criterio.setIdCancha(filtro.getIdCancha());
        criterio.setEstado(ESTADO_CONFIRMADA);
        return consultar(() -> servicioReservas.consultarReservasClub(criterio)).orElse(List.of());
    }

    /**
     * Opciones del filtro de cancha: solo las que admiten reservas.
     *
     * <p>Casos de uso: CU-26
     * @param canchas canchas de recursos
     * @return opciones de selección
     */
    private List<OpcionSeleccion> opcionesCancha(List<Cancha> canchas) {
        return canchas.stream().filter(Cancha::estaDisponibleParaReservar)
                .map(c -> new OpcionSeleccion(c.getId(), c.getNombre())).toList();
    }

    /**
     * Calcula el rango de fechas consultables (de hoy a hoy + {@code anticipacionMaximaDias}, RN-13) según el reloj
     * del club ({@code Reloj.hoy()}) y lo entrega a la pantalla.
     *
     * <p>Casos de uso: CU-26
     * @param regla reglas de reserva
     */
    private void mostrarRango(ReglaReserva regla) {
        LocalDate hoy = reloj.hoy();
        pantalla.mostrarRangoCalendario(hoy, hoy.plusDays(regla.getAnticipacionMaximaDias()));
    }
}
