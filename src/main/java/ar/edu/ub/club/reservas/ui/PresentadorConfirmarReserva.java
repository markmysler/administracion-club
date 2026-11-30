package ar.edu.ub.club.reservas.ui;

import ar.edu.ub.club.accesos.aplicacion.UsuarioActual;
import ar.edu.ub.club.compartido.ui.FormatoUI;
import ar.edu.ub.club.compartido.ui.PresentadorBase;
import ar.edu.ub.club.reservas.aplicacion.ServicioReservas;
import ar.edu.ub.club.reservas.dominio.Reserva;
import ar.edu.ub.club.socios.aplicacion.SocioActual;
import com.vaadin.flow.spring.annotation.SpringComponent;
import com.vaadin.flow.spring.annotation.UIScope;
import java.util.Optional;

/**
 * Presentador de la pantalla P-20 (MVP, Vista Pasiva): diálogo que muestra cancha, fecha y horario elegidos y
 * confirma la reserva. La identidad de quien reserva la obtiene con {@code SocioActual} o {@code UsuarioActual}
 * (RN-20): la vista nunca la envía (sec_cu27_p1, sec_cu28_p2).
 *
 * <p>Casos de uso: CU-27, CU-28
 */
@SpringComponent
@UIScope
public class PresentadorConfirmarReserva extends PresentadorBase<PantallaConfirmarReserva> {

    /** Fachada de reservas. */
    private final ServicioReservas servicioReservas;

    /** Socio de la sesión (reserva online). */
    private final SocioActual socioActual;

    /** Administrador de la sesión (reserva manual). */
    private final UsuarioActual usuarioActual;

    /** Turno elegido. */
    private FilaTurno turno;

    /** Socio elegido por el administrador ({@code null}: reserva online). */
    private Long idSocio;

    /**
     * Crea el presentador (bean de Spring de alcance de UI).
     *
     * <p>Casos de uso: CU-27, CU-28
     * @param servicioReservas fachada de reservas
     * @param socioActual socio de la sesión
     * @param usuarioActual cuenta de la sesión
     */
    public PresentadorConfirmarReserva(ServicioReservas servicioReservas, SocioActual socioActual,
                                       UsuarioActual usuarioActual) {
        this.servicioReservas = servicioReservas;
        this.socioActual = socioActual;
        this.usuarioActual = usuarioActual;
    }

    /**
     * Guarda el turno y el socio y le pide al diálogo que los muestre (paso 2 de CU-27, paso 8 de CU-28); el socio
     * se muestra como «apellido, nombre (DNI)», el texto que armó P-19 al elegirlo.
     *
     * <p>Casos de uso: CU-27, CU-28
     * @param turno turno elegido
     * @param idSocio socio elegido por el administrador o {@code null}
     * @param socio texto del socio elegido, «apellido, nombre (DNI)», o {@code null}
     */
    public void alAbrir(FilaTurno turno, Long idSocio, String socio) {
        this.turno = turno;
        this.idSocio = idSocio;
        pantalla.mostrarTurno(turno, idSocio == null ? null : socio);
    }

    /**
     * Sin socio elegido: {@code ServicioReservas.reservarOnline(socioActual.obtener(), turno.idCancha,
     * turno.aTurno()): Reserva}; con socio: {@code
     * ServicioReservas.registrarReservaManual(usuarioActual.obtenerAdministrador(), idSocio, turno.idCancha,
     * turno.aTurno()): Reserva}; si se registró, {@code cerrarConExito(confirmacion)} dispara {@code
     * DialogoResueltoEvento} con la confirmación que arma {@code confirmacion(reserva)} (CU-27 paso 14, CU-28 paso
     * 20); si
     * el turno se ocupó entretanto ({@code ErrorNegocio}) {@code consultar} muestra el aviso y, al cerrar el
     * diálogo, la vista anfitriona recarga la grilla. «Confirmar» queda deshabilitado mientras se procesa y se
     * vuelve a habilitar si la operación falla.
     *
     * <p>Casos de uso: CU-27, CU-28
     */
    public void alConfirmar() {
        pantalla.habilitarConfirmacion(false);
        Optional<Reserva> registrada = consultar(() -> idSocio == null
                ? servicioReservas.reservarOnline(socioActual.obtener(), turno.idCancha(), turno.aTurno())
                : servicioReservas.registrarReservaManual(usuarioActual.obtenerAdministrador(), idSocio,
                        turno.idCancha(), turno.aTurno()));
        if (registrada.isPresent()) {
            pantalla.cerrarConExito(confirmacion(registrada.get()));
        } else {
            pantalla.habilitarConfirmacion(true);
        }
    }

    /**
     * Arma la confirmación con los datos de la reserva registrada, con los textos de 07A: en la reserva online,
     * «Reserva confirmada para el 27/10/2026 de 18:00 a 19:00 en Pádel 1» (fecha, horario y cancha del turno
     * confirmado, CU-27 paso 14); en la reserva manual, «Reserva registrada para Ruiz, Pedro el 27/10/2026 de 18:00 a
     * 19:00 en Pádel 1» (apellido y nombre del socio y datos de la reserva, CU-28 paso 20; P-32 completado en 7.0).
     *
     * <p>Casos de uso: CU-27, CU-28
     * @param reserva reserva que devolvió la fachada
     * @return texto de la confirmación
     */
    private String confirmacion(Reserva reserva) {
        if (idSocio == null) {
            return "Reserva confirmada para el " + FormatoUI.fecha(turno.fecha()) + " de "
                    + FormatoUI.hora(turno.horaInicio()) + " a " + FormatoUI.hora(turno.horaFin()) + " en "
                    + turno.cancha();
        }
        return "Reserva registrada para " + FilaReserva.nombreSocio(reserva == null ? null : reserva.getSocio())
                + " el " + FormatoUI.fecha(turno.fecha()) + " de " + FormatoUI.hora(turno.horaInicio()) + " a "
                + FormatoUI.hora(turno.horaFin()) + " en " + turno.cancha();
    }
}
