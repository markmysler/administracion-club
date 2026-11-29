package ar.edu.ub.club.reservas.ui;

import ar.edu.ub.club.reservas.dominio.Reserva;
import ar.edu.ub.club.socios.dominio.Socio;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

/**
 * Fila de las tablas de reservas de P-21 y P-22: fecha, horario, cancha, deporte, socio, DNI, estado, versión y si
 * se ofrece «Cancelar» (confirmada y con el turno sin comenzar según el reloj del club, que evalúa el presentador).
 *
 * <p>Modelo de vista inmutable (record) que construye el presentador; la vista solo lo muestra.
 *
 * <p>Casos de uso: CU-29, CU-30, CU-31, CU-32, CU-33
 * @param id reserva
 * @param fecha fecha del turno
 * @param horaInicio hora de inicio
 * @param horaFin hora de fin
 * @param cancha nombre de la cancha
 * @param deporte nombre del deporte
 * @param socio «Apellido, Nombre» del titular
 * @param dniSocio DNI del titular
 * @param estado CONFIRMADA, CANCELADA o FINALIZADA
 * @param version versión del control optimista
 * @param cancelable true si está confirmada y el turno no comenzó ({@code Reserva.esVigente(ahora)}): solo entonces
 *                   se ofrece «Cancelar»
 */
public record FilaReserva(Long id, LocalDate fecha, LocalTime horaInicio, LocalTime horaFin, String cancha, String deporte, String socio, String dniSocio, String estado, Integer version, boolean cancelable) {

    /**
     * Construye la fila desde la reserva; {@code cancelable} es {@code reserva.esVigente(ahora)} (la guarda «el
     * turno no comenzó» de la máquina de estados de {@code Reserva}).
     *
     * <p>Casos de uso: CU-29, CU-30, CU-31, CU-33
     * @param reserva reserva
     * @param ahora fecha y hora actual del club ({@code Reloj.ahora()})
     * @return la fila
     */
    public static FilaReserva desde(Reserva reserva, LocalDateTime ahora) {
        Socio s = reserva.getSocio();
        String cancha = reserva.getCancha() == null ? "" : reserva.getCancha().getNombre();
        String deporte = reserva.getCancha() == null || reserva.getCancha().getDeporte() == null
                ? "" : reserva.getCancha().getDeporte().getNombre();
        return new FilaReserva(reserva.getId(), reserva.getTurno().getFecha(), reserva.getTurno().getHoraInicio(),
                reserva.getTurno().getHoraFin(), cancha, deporte, nombreSocio(s), s == null ? "" : s.getDni(),
                reserva.getEstado().codigo(), reserva.getVersion(), reserva.esVigente(ahora));
    }

    /**
     * Nombre visible del socio («Apellido, Nombre»).
     *
     * <p>Casos de uso: CU-29, CU-31
     * @param s socio
     * @return nombre o cadena vacía
     */
    static String nombreSocio(Socio s) {
        return s == null ? "" : s.getApellido() + ", " + s.getNombre();
    }
}
