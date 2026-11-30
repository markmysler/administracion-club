package ar.edu.ub.club.reservas.ui;

import ar.edu.ub.club.compartido.ui.PantallaBase;
import java.time.LocalDate;
import java.util.List;

/**
 * Interfaz pasiva de la pantalla P-21 (MVP, Vista Pasiva): reservas propias vigentes e históricas con acción de
 * cancelar dentro del plazo.
 *
 * <p>Casos de uso: CU-29, CU-30
 */
public interface PantallaMisReservas extends PantallaBase {

    /**
     * Muestra las reservas del socio.
     *
     * <p>Casos de uso: CU-29, CU-30
     * @param filas reservas (vigentes primero)
     */
    void mostrarReservas(List<FilaReserva> filas);

    /**
     * Muestra el detalle de una reserva con sus notificaciones.
     *
     * <p>Casos de uso: CU-29
     * @param detalle detalle de la reserva
     */
    void mostrarDetalle(DetalleReserva detalle);

    /**
     * Precarga los filtros con los valores iniciales (estado «Vigentes» y fechas de hoy a hoy + 30 días).
     *
     * <p>Casos de uso: CU-29
     * @param desde fecha inicial
     * @param hasta fecha final
     * @param estado estado de la reserva ({@code CONFIRMADA} = «Vigentes»; {@code null}: todas)
     */
    void mostrarFiltro(LocalDate desde, LocalDate hasta, String estado);
}
