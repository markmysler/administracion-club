package ar.edu.ub.club.reservas.ui;

import ar.edu.ub.club.accesos.aplicacion.UsuarioActual;
import ar.edu.ub.club.agenda.aplicacion.ServicioAgenda;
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
import java.util.List;

/**
 * Presentador de la pantalla P-22 (MVP, Vista Pasiva): reservas del club con filtros, acceso a modificar y
 * cancelación administrativa con motivo (sec_cu31_p1 a p3, sec_cu32_p1, sec_cu33_p1).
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
     */
    public PresentadorReservasClub(ServicioRecursos servicioRecursos, ServicioReservas servicioReservas,
                                   ServicioNotificaciones servicioNotificaciones, ServicioAgenda servicioAgenda,
                                   UsuarioActual usuarioActual) {
        this.servicioRecursos = servicioRecursos;
        this.servicioReservas = servicioReservas;
        this.servicioNotificaciones = servicioNotificaciones;
        this.servicioAgenda = servicioAgenda;
        this.usuarioActual = usuarioActual;
    }

    /**
     * {@code ServicioRecursos.listarDeportes()} y {@code listarCanchas(null)} (filtros de deporte y cancha, primera
     * vez) y {@code ServicioReservas.consultarReservasClub(filtro): List<Reserva>} → {@code FilaReserva}; sin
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
        consultar(() -> servicioReservas.consultarReservasClub(ultimoFiltro)).ifPresent(reservas -> {
            pantalla.mostrarReservas(reservas.stream().map(FilaReserva::desde).toList());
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
     * ServicioAgenda.consultarReglas()} → {@code DetalleReserva.desde(r, notificaciones, regla)}.
     *
     * <p>Casos de uso: CU-31
     * @param idReserva reserva elegida
     */
    public void alSeleccionar(Long idReserva) {
        consultar(() -> {
            Reserva r = servicioReservas.consultarReserva(idReserva);
            return DetalleReserva.desde(r, servicioNotificaciones.consultarPorReserva(usuarioActual.obtener(), idReserva),
                    servicioAgenda.consultarReglas());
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
     * Recarga la grilla con el último filtro y vuelve a mostrar el detalle de la reserva (la recarga lo limpia).
     *
     * <p>Casos de uso: CU-33
     * @param idReserva reserva cuyo detalle se muestra
     */
    private void recargarConDetalle(Long idReserva) {
        cargar(ultimoFiltro);
        alSeleccionar(idReserva);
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
