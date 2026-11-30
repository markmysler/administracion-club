package ar.edu.ub.club.reservas.ui;

import ar.edu.ub.club.compartido.ui.OpcionSeleccion;
import ar.edu.ub.club.compartido.ui.PantallaBase;
import ar.edu.ub.club.cuotas.ui.FilaCuota;
import ar.edu.ub.club.socios.ui.FilaSocio;
import java.time.LocalDate;
import java.util.List;

/**
 * Interfaz pasiva de la pantalla P-19 (MVP, Vista Pasiva): grilla de turnos por cancha y horario para una fecha,
 * con filtros por deporte y cancha y, para el administrador, la elección del socio de una reserva manual.
 *
 * <p>Casos de uso: CU-26, CU-27, CU-28
 */
public interface PantallaDisponibilidadCanchas extends PantallaBase {

    /**
     * Muestra los filtros de deporte y cancha, con el primer deporte elegido por omisión.
     *
     * <p>Casos de uso: CU-26
     * @param deportes deportes activos (el primero queda elegido)
     * @param canchas canchas disponibles del primer deporte
     */
    void mostrarFiltros(List<OpcionSeleccion> deportes, List<OpcionSeleccion> canchas);

    /**
     * Sin deportes activos: deshabilita los filtros y «Consultar» y reemplaza la grilla por el mensaje (flujo Sin
     * deportes activos).
     *
     * <p>Casos de uso: CU-26
     * @param mensaje «No hay canchas disponibles para reservar.»
     */
    void mostrarSinDeportes(String mensaje);

    /**
     * Reemplaza las opciones del filtro de cancha (al cambiar el deporte).
     *
     * <p>Casos de uso: CU-26
     * @param opciones canchas del deporte
     */
    void mostrarCanchas(List<OpcionSeleccion> opciones);

    /**
     * Acota el calendario a las fechas consultables (de hoy a hoy + anticipación máxima, RN-13) y propone la
     * primera.
     *
     * <p>Casos de uso: CU-26
     * @param desde primera fecha (hoy, también valor inicial)
     * @param hasta última fecha
     */
    void mostrarRangoCalendario(LocalDate desde, LocalDate hasta);

    /**
     * Muestra u oculta la elección del socio (solo con GESTIONAR_RESERVAS_CLUB).
     *
     * <p>Casos de uso: CU-26, CU-28
     * @param visible true para el administrador
     */
    void mostrarEleccionSocio(boolean visible);

    /**
     * Muestra los socios que coinciden con la búsqueda.
     *
     * <p>Casos de uso: CU-28
     * @param filas socios encontrados
     */
    void mostrarSocios(List<FilaSocio> filas);

    /**
     * Muestra el socio elegido y el estado de la cuota de su grupo.
     *
     * <p>Casos de uso: CU-28
     * @param fila socio elegido
     * @param cuotaGrupo cuota vencida más reciente del grupo si tiene alguna (el criterio que rechaza la reserva,
     *                   RN-11) o, si no, la cuota más reciente; {@code null} si no hay cuotas
     */
    void mostrarSocioElegido(FilaSocio fila, FilaCuota cuotaGrupo);

    /**
     * Muestra la grilla de turnos.
     *
     * <p>Casos de uso: CU-26, CU-27, CU-28
     * @param filas turnos libres, ocupados y no disponibles
     */
    void mostrarTurnos(List<FilaTurno> filas);

    /**
     * Abre el diálogo de confirmación P-20.
     *
     * <p>Casos de uso: CU-27, CU-28
     * @param turno turno elegido
     * @param idSocio socio elegido por el administrador o {@code null}
     * @param socio texto del socio elegido, «apellido, nombre (DNI)», o {@code null}
     */
    void abrirConfirmacion(FilaTurno turno, Long idSocio, String socio);
}
