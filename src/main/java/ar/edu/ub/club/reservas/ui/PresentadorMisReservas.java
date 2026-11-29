package ar.edu.ub.club.reservas.ui;

import ar.edu.ub.club.accesos.aplicacion.UsuarioActual;
import ar.edu.ub.club.agenda.aplicacion.ServicioAgenda;
import ar.edu.ub.club.compartido.dominio.Reloj;
import ar.edu.ub.club.compartido.dominio.RelojSistema;
import ar.edu.ub.club.compartido.excepciones.ConcurrenciaException;
import ar.edu.ub.club.compartido.ui.PresentadorBase;
import ar.edu.ub.club.notificaciones.aplicacion.ServicioNotificaciones;
import ar.edu.ub.club.reservas.aplicacion.FiltroReservas;
import ar.edu.ub.club.reservas.aplicacion.ServicioReservas;
import ar.edu.ub.club.reservas.dominio.Reserva;
import ar.edu.ub.club.socios.aplicacion.SocioActual;
import com.vaadin.flow.spring.annotation.SpringComponent;
import com.vaadin.flow.spring.annotation.UIScope;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Presentador de la pantalla P-21 (MVP, Vista Pasiva): reservas propias vigentes e históricas con acción de
 * cancelar dentro del plazo; con el reloj del club marca en el modelo de vista si el turno todavía no comenzó, para
 * que la vista ofrezca «Cancelar» solo en ese caso (guarda de la máquina de estados de {@code Reserva}). Compone el detalle con dos fachadas (reservas y notificaciones), porque reservas no
 * depende de notificaciones (sec_cu29, sec_cu30_p1).
 *
 * <p>Casos de uso: CU-29, CU-30
 */
@SpringComponent
@UIScope
public class PresentadorMisReservas extends PresentadorBase<PantallaMisReservas> {

    /** Fachada de reservas. */
    private final ServicioReservas servicioReservas;

    /** Fachada de notificaciones (estado de los avisos del detalle). */
    private final ServicioNotificaciones servicioNotificaciones;

    /** Fachada de agenda (plazos de la regla de reserva). */
    private final ServicioAgenda servicioAgenda;

    /** Socio de la sesión. */
    private final SocioActual socioActual;

    /** Cuenta de la sesión. */
    private final UsuarioActual usuarioActual;

    /** Fecha y hora actual del club (si el turno ya comenzó). */
    private final Reloj reloj;

    /** Último filtro usado, para recargar después de cancelar o de un conflicto. */
    private FiltroReservas ultimoFiltro;

    /** Reserva que se está cancelando (para volver a mostrar su detalle ante un conflicto); null fuera de esa llamada. */
    private Long idReservaEnCurso;

    /** Estado del filtro inicial «Vigentes» (CU-29). */
    static final String ESTADO_VIGENTES = "CONFIRMADA";

    /** Días que abarca el filtro inicial desde hoy (CU-29). */
    static final int DIAS_FILTRO_INICIAL = 30;

    /**
     * Crea el presentador (bean de Spring de alcance de UI).
     *
     * <p>Casos de uso: CU-29, CU-30
     * @param servicioReservas fachada de reservas
     * @param servicioNotificaciones fachada de notificaciones
     * @param servicioAgenda fachada de agenda
     * @param socioActual socio de la sesión
     * @param usuarioActual cuenta de la sesión
     * @param reloj fecha y hora actual del club
     */
    public PresentadorMisReservas(ServicioReservas servicioReservas, ServicioNotificaciones servicioNotificaciones,
                                  ServicioAgenda servicioAgenda, SocioActual socioActual, UsuarioActual usuarioActual,
                                  Reloj reloj) {
        this.servicioReservas = servicioReservas;
        this.servicioNotificaciones = servicioNotificaciones;
        this.servicioAgenda = servicioAgenda;
        this.socioActual = socioActual;
        this.usuarioActual = usuarioActual;
        this.reloj = reloj;
    }

    /**
     * Carga inicial de P-21: arma el filtro con estado «Vigentes» (CONFIRMADA) y fechas de hoy a hoy + 30 días (zona
     * del club), lo muestra con {@code pantalla.mostrarFiltro(desde, hasta, estado)} y llama a {@code
     * cargar(filtro)}.
     *
     * <p>Casos de uso: CU-29
     */
    public void cargarInicial() {
        LocalDate hoy = LocalDate.now(RelojSistema.ZONA_CLUB);
        FiltroReservas inicial = new FiltroReservas();
        inicial.setDesde(hoy);
        inicial.setHasta(hoy.plusDays(DIAS_FILTRO_INICIAL));
        inicial.setEstado(ESTADO_VIGENTES);
        pantalla.mostrarFiltro(inicial.getDesde(), inicial.getHasta(), inicial.getEstado());
        cargar(inicial);
    }

    /**
     * {@code ServicioReservas.consultarReservasPropias(socioActual.obtener(), filtro): List<Reserva>} → {@code
     * FilaReserva.desde(r, reloj.ahora())}; sin reservas lo informa y sugiere reservar (CU-29 FA1). Un rango de más de 366 días lo
     * rechaza la fachada ({@code FiltroReservas.validar}) y {@code consultar} marca el campo «Hasta».
     *
     * <p>Casos de uso: CU-29, CU-30
     * @param filtro rango de fechas y estado ({@code null}: todas)
     */
    public void cargar(FiltroReservas filtro) {
        ultimoFiltro = filtro == null ? new FiltroReservas() : filtro;
        LocalDateTime ahora = reloj.ahora();
        consultar(() -> servicioReservas.consultarReservasPropias(socioActual.obtener(), ultimoFiltro))
                .ifPresent(reservas -> {
                    pantalla.mostrarReservas(reservas.stream().map(r -> FilaReserva.desde(r, ahora)).toList());
                    if (reservas.isEmpty()) {
                        pantalla.mostrarMensaje("No tiene reservas en el período. Puede reservar desde «Turnos disponibles».");
                    }
                });
    }

    /**
     * {@code ServicioReservas.consultarReserva(idReserva)} y {@code
     * ServicioNotificaciones.consultarPorReserva(usuarioActual.obtener(), idReserva)} y {@code
     * ServicioAgenda.consultarReglas()} → {@code DetalleReserva.desde(r, notificaciones, regla, reloj.ahora())}.
     *
     * <p>Casos de uso: CU-29, CU-30
     * @param idReserva reserva elegida
     */
    public void alVerDetalle(Long idReserva) {
        consultar(() -> {
            Reserva r = servicioReservas.consultarReserva(idReserva);
            return DetalleReserva.desde(r, servicioNotificaciones.consultarPorReserva(usuarioActual.obtener(), idReserva),
                    servicioAgenda.consultarReglas(), reloj.ahora());
        }).ifPresent(pantalla::mostrarDetalle);
    }

    /**
     * {@code ServicioReservas.cancelarReservaPropia(socioActual.obtener(), idReserva, version)}, con la versión de
     * la reserva que el socio vio en el detalle (control optimista); si termina bien muestra
     * «La reserva fue cancelada.», recarga con {@code cargar(filtro)} y vuelve a mostrar el detalle (estado «Cancelada»,
     * pasos 7 a 9); {@code alConflicto} → el aviso de reserva cambiada, recarga y vuelve a mostrar el detalle con su estado
     * actual (flujo Reserva modificada por otro usuario: la fachada lanza {@code ConcurrenciaException} si la versión
     * cambió, CU-30 FA5).
     *
     * <p>Casos de uso: CU-30
     * @param idReserva reserva a cancelar
     * @param version versión de la reserva mostrada en el detalle
     */
    public void alCancelar(Long idReserva, Integer version) {
        idReservaEnCurso = idReserva;
        boolean cancelada;
        try {
            cancelada = ejecutar(() -> servicioReservas.cancelarReservaPropia(socioActual.obtener(), idReserva,
                    version));
        } finally {
            idReservaEnCurso = null;
        }
        if (cancelada) {
            pantalla.mostrarMensaje("La reserva fue cancelada.");
            recargarConDetalle(idReserva);
        }
    }

    /**
     * Gancho de {@code PresentadorBase} para la {@code ConcurrenciaException} del control optimista: informa que la
     * reserva cambió, vuelve a cargar y, si ocurrió al cancelar, vuelve a mostrar el detalle de esa reserva con
     * su estado actual (CU-30 FA5).
     *
     * <p>Casos de uso: CU-30
     * @param ex excepción de concurrencia
     */
    @Override
    protected void alConflicto(ConcurrenciaException ex) {
        pantalla.mostrarError("La reserva cambió mientras la editaba; se muestran los datos actuales.");
        Long idReserva = idReservaEnCurso;
        idReservaEnCurso = null;
        if (idReserva == null) {
            cargar(ultimoFiltro);
        } else {
            recargarConDetalle(idReserva);
        }
    }

    /**
     * Recarga la grilla con el último filtro y vuelve a mostrar el detalle de la reserva (la recarga lo limpia).
     *
     * <p>Casos de uso: CU-30
     * @param idReserva reserva cuyo detalle se muestra
     */
    private void recargarConDetalle(Long idReserva) {
        cargar(ultimoFiltro);
        alVerDetalle(idReserva);
    }
}
