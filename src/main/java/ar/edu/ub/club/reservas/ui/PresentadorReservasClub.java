package ar.edu.ub.club.reservas.ui;

import ar.edu.ub.club.accesos.aplicacion.UsuarioActual;
import ar.edu.ub.club.agenda.aplicacion.ServicioAgenda;
import ar.edu.ub.club.compartido.dominio.Reloj;
import ar.edu.ub.club.compartido.excepciones.ConcurrenciaException;
import ar.edu.ub.club.compartido.ui.OpcionSeleccion;
import ar.edu.ub.club.compartido.ui.PresentadorBase;
import ar.edu.ub.club.notificaciones.aplicacion.ServicioNotificaciones;
import ar.edu.ub.club.recursos.aplicacion.ServicioRecursos;
import ar.edu.ub.club.recursos.dominio.Cancha;
import ar.edu.ub.club.reservas.aplicacion.FiltroReservas;
import ar.edu.ub.club.reservas.aplicacion.ServicioReservas;
import ar.edu.ub.club.reservas.dominio.Reserva;
import com.vaadin.flow.spring.annotation.SpringComponent;
import com.vaadin.flow.spring.annotation.UIScope;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Presentador de la pantalla P-22 (MVP, Vista Pasiva): reservas del club con filtros, acceso a modificar y
 * cancelación administrativa con motivo (sec_cu31_p1 a p3, sec_cu32_p1, sec_cu33_p1). Con el reloj del club marca en
 * el modelo de vista si el turno todavía no comenzó, para que la vista ofrezca «Cancelar» solo en ese caso (guarda de
 * la máquina de estados de {@code Reserva}); al volver de P-23 muestra el detalle de la reserva modificada (CU-32
 * paso 16).
 *
 * <p>Casos de uso: CU-31, CU-32, CU-33
 */
@SpringComponent
@UIScope
public class PresentadorReservasClub extends PresentadorBase<PantallaReservasClub> {

    /** Fachada de recursos (filtros de deporte y cancha). */
    private final ServicioRecursos servicioRecursos;

    /** Fachada de reservas. */
    private final ServicioReservas servicioReservas;

    /** Fachada de notificaciones (estado de los avisos del detalle). */
    private final ServicioNotificaciones servicioNotificaciones;

    /** Fachada de agenda (plazos de la regla de reserva). */
    private final ServicioAgenda servicioAgenda;

    /** Cuenta de la sesión. */
    private final UsuarioActual usuarioActual;

    /** Fecha y hora actual del club (si el turno ya comenzó). */
    private final Reloj reloj;

    /** Último filtro usado ({@code null} hasta la primera carga, que además muestra los filtros). */
    private FiltroReservas ultimoFiltro;

    /** Reserva que se está cancelando (para volver a mostrar su detalle ante un conflicto); null fuera de esa llamada. */
    private Long idReservaEnCurso;

    /**
     * Crea el presentador (bean de Spring de alcance de UI).
     *
     * <p>Casos de uso: CU-31, CU-32, CU-33
     * @param servicioRecursos fachada de recursos
     * @param servicioReservas fachada de reservas
     * @param servicioNotificaciones fachada de notificaciones
     * @param servicioAgenda fachada de agenda
     * @param usuarioActual cuenta de la sesión
     * @param reloj fecha y hora actual del club
     */
    public PresentadorReservasClub(ServicioRecursos servicioRecursos, ServicioReservas servicioReservas,
                                   ServicioNotificaciones servicioNotificaciones, ServicioAgenda servicioAgenda,
                                   UsuarioActual usuarioActual, Reloj reloj) {
        this.servicioRecursos = servicioRecursos;
        this.servicioReservas = servicioReservas;
        this.servicioNotificaciones = servicioNotificaciones;
        this.servicioAgenda = servicioAgenda;
        this.usuarioActual = usuarioActual;
        this.reloj = reloj;
    }

    /**
     * Fecha actual del club ({@code Reloj.hoy()}), que la vista usa para la fecha inicial del filtro (reservas del día); así la vista no depende del
     * reloj del sistema ni guarda servicios.
     *
     * <p>Agregado en la versión 7.0 (MODELO §12.4, punto 10).
     *
     * <p>Casos de uso: CU-31
     * @return fecha de hoy en la zona del club
     */
    public LocalDate hoy() {
        return reloj.hoy();
    }

    /**
     * Vincula una vista nueva de P-22 y olvida el último filtro, para que la primera carga de esa vista vuelva a
     * llenar los combos de deporte y cancha. El presentador es de alcance de UI y Vaadin crea una vista nueva en
     * cada visita (por ejemplo, al volver de P-23); antes, desde la segunda visita los combos quedaban vacíos.
     *
     * <p>Agregado en la versión 7.0.
     *
     * <p>Casos de uso: CU-31, CU-32, CU-33
     * @param pantalla vista de P-22
     */
    @Override
    public void vincular(PantallaReservasClub pantalla) {
        super.vincular(pantalla);
        ultimoFiltro = null;
    }

    /**
     * {@code ServicioRecursos.listarDeportes()} y {@code listarCanchas(null)} (filtros de deporte y cancha, primera
     * vez) y {@code ServicioReservas.consultarReservasClub(filtro): List<Reserva>} → {@code FilaReserva.desde(r,
     * reloj.ahora())}; sin
     * coincidencias lo informa (CU-31 FA2).
     *
     * <p>Casos de uso: CU-31, CU-33
     * @param filtro rango, deporte, cancha, socio y estado
     */
    public void cargar(FiltroReservas filtro) {
        if (ultimoFiltro == null) {
            consultar(servicioRecursos::listarDeportes).ifPresent(deportes -> pantalla.mostrarFiltros(
                    deportes.stream().map(d -> new OpcionSeleccion(d.getId(), d.getNombre())).toList()));
            alCambiarDeporte(null);
        }
        ultimoFiltro = filtro == null ? new FiltroReservas() : filtro;
        LocalDateTime ahora = reloj.ahora();
        consultar(() -> servicioReservas.consultarReservasClub(ultimoFiltro)).ifPresent(reservas -> {
            pantalla.mostrarReservas(reservas.stream().map(r -> FilaReserva.desde(r, ahora)).toList());
            if (reservas.isEmpty()) {
                pantalla.mostrarMensaje("No hay reservas que coincidan con el filtro.");
            }
        });
    }

    /**
     * {@code ServicioRecursos.listarCanchas(idDeporte)} → {@code pantalla.mostrarCanchas(opciones)}: las canchas del
     * deporte elegido o, sin deporte, todas las canchas (filtro «Cancha» de CU-31 paso 3).
     *
     * <p>Casos de uso: CU-31
     * @param idDeporte deporte elegido ({@code null}: todos)
     */
    public void alCambiarDeporte(Long idDeporte) {
        consultar(() -> servicioRecursos.listarCanchas(idDeporte)).ifPresent(canchas -> pantalla.mostrarCanchas(
                opcionesCancha(canchas)));
    }

    /**
     * Convierte las canchas en opciones del filtro.
     *
     * <p>Casos de uso: CU-31
     * @param canchas canchas de recursos ({@code null}: ninguna)
     * @return opciones de selección
     */
    private static List<OpcionSeleccion> opcionesCancha(List<Cancha> canchas) {
        return canchas == null ? List.of()
                : canchas.stream().map(c -> new OpcionSeleccion(c.getId(), c.getNombre())).toList();
    }

    /**
     * {@code ServicioReservas.consultarReserva(idReserva)} y {@code
     * ServicioNotificaciones.consultarPorReserva(usuarioActual.obtener(), idReserva)} y {@code
     * ServicioAgenda.consultarReglas()} → {@code DetalleReserva.desde(r, notificaciones, regla, reloj.ahora())}.
     *
     * <p>Casos de uso: CU-31, CU-32, CU-33
     * @param idReserva reserva elegida
     */
    public void alSeleccionar(Long idReserva) {
        consultar(() -> {
            Reserva r = servicioReservas.consultarReserva(idReserva);
            return DetalleReserva.desde(r, servicioNotificaciones.consultarPorReserva(usuarioActual.obtener(), idReserva),
                    servicioAgenda.consultarReglas(), reloj.ahora());
        }).ifPresent(pantalla::mostrarDetalle);
    }

    /**
     * {@code ServicioReservas.cancelarReservaAdministrativa(usuarioActual.obtenerAdministrador(), idReserva,
     * version, motivo)}, con la versión de la reserva que el administrador vio (control optimista); si termina bien muestra «La reserva fue cancelada.», recarga la grilla y vuelve a mostrar el detalle (con
     * quién canceló y el motivo, pasos 6 a 8); {@code alConflicto} → aviso de reserva cambiada, recarga y vuelve a
     * mostrar el detalle con su estado actual (flujo Reserva modificada por otro usuario: la fachada lanza {@code
     * ConcurrenciaException} si la versión cambió, CU-33 FA4). El largo del motivo (3 a 200 caracteres) lo valida
     * la fachada.
     *
     * <p>Casos de uso: CU-33
     * @param idReserva reserva a cancelar
     * @param version versión de la reserva mostrada
     * @param motivo motivo obligatorio
     */
    public void alCancelar(Long idReserva, Integer version, String motivo) {
        idReservaEnCurso = idReserva;
        boolean cancelada;
        try {
            cancelada = ejecutar(() -> servicioReservas.cancelarReservaAdministrativa(
                    usuarioActual.obtenerAdministrador(), idReserva, version, motivo));
        } finally {
            idReservaEnCurso = null;
        }
        if (cancelada) {
            pantalla.mostrarMensaje("La reserva fue cancelada.");
            recargarConDetalle(idReserva);
        }
    }

    /**
     * Carga la grilla con el filtro inicial de la vista y muestra el detalle de la reserva recién modificada: es la
     * entrada a P-22 al volver de P-23 ({@code reservas-club?reserva=id}, CU-32 paso 16 «muestra la reserva
     * modificada»). Es la misma recarga con detalle que se usa después de cancelar ({@code recargarConDetalle}),
     * con el filtro que arma la vista al entrar.
     *
     * <p>Casos de uso: CU-31, CU-32, CU-33
     * @param filtro filtro de la grilla
     * @param idReserva reserva cuyo detalle se muestra
     */
    public void cargarConDetalle(FiltroReservas filtro, Long idReserva) {
        cargar(filtro);
        alSeleccionar(idReserva);
    }

    /**
     * Recarga la grilla con el último filtro y vuelve a mostrar el detalle de la reserva (la recarga lo limpia).
     *
     * <p>Casos de uso: CU-33
     * @param idReserva reserva cuyo detalle se muestra
     */
    private void recargarConDetalle(Long idReserva) {
        cargarConDetalle(ultimoFiltro, idReserva);
    }

    /**
     * {@code navegarA("reservas-club/modificar/" + idReserva)} (P-23).
     *
     * <p>Casos de uso: CU-32
     * @param idReserva reserva a modificar
     */
    public void alModificar(Long idReserva) {
        pantalla.navegarA("reservas-club/modificar/" + idReserva);
    }

    /**
     * Gancho de {@code PresentadorBase} para la {@code ConcurrenciaException} del control optimista: informa que
     * que la reserva cambió, recarga la grilla y, si el conflicto ocurrió al cancelar, vuelve a mostrar el detalle de
     * esa reserva con su estado actual (CU-33 FA4).
     *
     * <p>Casos de uso: CU-33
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
}
