package ar.edu.ub.club.reservas.ui;

import ar.edu.ub.club.agenda.dominio.EstadoTurno;
import ar.edu.ub.club.agenda.dominio.Turno;
import ar.edu.ub.club.agenda.dominio.TurnoDisponible;
import ar.edu.ub.club.recursos.dominio.Cancha;
import ar.edu.ub.club.reservas.dominio.Reserva;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Objects;

/**
 * Turno de la grilla de disponibilidad (P-19, P-20, P-23): cancha, deporte, fecha, horario, estado (LIBRE, OCUPADO o
 * NO_DISPONIBLE) y, solo para el administrador, el socio que lo ocupa (RN-20).
 *
 * <p>Modelo de vista inmutable (record) que construye el presentador; la vista solo lo muestra.
 *
 * <p>Casos de uso: CU-26, CU-27, CU-28, CU-32
 * @param idCancha cancha
 * @param cancha nombre de la cancha
 * @param deporte nombre del deporte
 * @param fecha fecha del turno
 * @param horaInicio hora de inicio
 * @param horaFin hora de fin
 * @param estado LIBRE, OCUPADO o NO_DISPONIBLE
 * @param ocupadoPor socio que ocupa el turno ({@code null} si no corresponde mostrarlo)
 */
public record FilaTurno(Long idCancha, String cancha, String deporte, LocalDate fecha, LocalTime horaInicio, LocalTime horaFin, String estado, String ocupadoPor) {

    /**
     * Construye la fila desde el turno que devuelve {@code ServicioAgenda.consultarDisponibilidad}; con {@code
     * verOcupante = false} deja {@code ocupadoPor} en null (RN-20).
     *
     * <p>Casos de uso: CU-26, CU-27, CU-28, CU-32
     * @param turno turno disponible de la agenda
     * @param verOcupante true si la cuenta es administrativa
     * @return la fila
     */
    public static FilaTurno desde(TurnoDisponible turno, boolean verOcupante) {
        Cancha c = turno.getCancha();
        String deporte = c.getDeporte() == null ? "" : c.getDeporte().getNombre();
        Turno t = turno.getTurno();
        return new FilaTurno(c.getId(), c.getNombre(), deporte, t.getFecha(), t.getHoraInicio(), t.getHoraFin(),
                turno.getEstado() == null ? null : turno.getEstado().name(),
                verOcupante ? turno.getOcupadoPor() : null);
    }

    /**
     * Construye las filas de la grilla para el administrador (CU-26 restricciones, CU-28, CU-32): a cada turno
     * OCUPADO le asigna en {@code ocupadoPor} el «Apellido, Nombre» del socio de la reserva confirmada de la misma
     * cancha cuyo horario se superpone con el del turno; los demás turnos quedan sin ocupante. El módulo agenda no
     * conoce las reservas ({@code ConsultaTurnosOcupados} devuelve solo {@code Turno}), por eso el presentador
     * obtiene las reservas de la fecha con {@code ServicioReservas.consultarReservasClub} y las cruza acá.
     *
     * <p>Casos de uso: CU-26, CU-28, CU-32
     * @param turnos turnos que devuelve {@code ServicioAgenda.consultarDisponibilidad}
     * @param reservas reservas confirmadas de la fecha consultada ({@code null} o vacía: sin ocupantes)
     * @return las filas, en el orden de {@code turnos}
     */
    public static List<FilaTurno> conOcupantes(List<TurnoDisponible> turnos, List<Reserva> reservas) {
        List<Reserva> candidatas = reservas == null ? List.of() : reservas;
        return turnos.stream().map(t -> {
            FilaTurno fila = desde(t, false);
            if (t.getEstado() != EstadoTurno.OCUPADO) {
                return fila;
            }
            String ocupante = candidatas.stream().filter(r -> ocupa(r, fila)).findFirst()
                    .map(r -> FilaReserva.nombreSocio(r.getSocio())).orElse(null);
            return new FilaTurno(fila.idCancha(), fila.cancha(), fila.deporte(), fila.fecha(), fila.horaInicio(),
                    fila.horaFin(), fila.estado(), ocupante);
        }).toList();
    }

    /**
     * Indica si la reserva ocupa el turno de la fila: misma cancha, misma fecha y horarios superpuestos.
     *
     * <p>Casos de uso: CU-26, CU-28, CU-32
     * @param r reserva confirmada
     * @param fila turno de la grilla
     * @return true si la reserva ocupa ese turno
     */
    private static boolean ocupa(Reserva r, FilaTurno fila) {
        Turno t = r.getTurno();
        return r.getCancha() != null && Objects.equals(r.getCancha().getId(), fila.idCancha()) && t != null
                && Objects.equals(t.getFecha(), fila.fecha()) && t.getHoraInicio() != null && t.getHoraFin() != null
                && t.getHoraInicio().isBefore(fila.horaFin()) && fila.horaInicio().isBefore(t.getHoraFin());
    }

    /**
     * Texto legible del estado para la columna «Estado» de P-19 (RNF-16): «Libre», «Ocupado» o «No disponible»;
     * {@code estado} conserva el código (LIBRE, OCUPADO o NO_DISPONIBLE) que usan el presentador y la acción
     * «Reservar».
     *
     * <p>Casos de uso: CU-26
     * @return texto del estado (vacío si no hay estado)
     */
    public String estadoTexto() {
        if (estado == null) {
            return "";
        }
        return switch (estado) {
            case "LIBRE" -> "Libre";
            case "OCUPADO" -> "Ocupado";
            case "NO_DISPONIBLE" -> "No disponible";
            default -> estado;
        };
    }

    /**
     * Convierte la fila en el {@code Turno} que reciben las fachadas.
     *
     * <p>Casos de uso: CU-27, CU-28, CU-32
     * @return turno con la fecha y el horario de la fila
     */
    public Turno aTurno() {
        return new Turno(fecha, horaInicio, horaFin);
    }
}
