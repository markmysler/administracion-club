package ar.edu.ub.club.socios.ui;

import ar.edu.ub.club.compartido.ui.PantallaBase;
import ar.edu.ub.club.socios.aplicacion.CriterioBusquedaSocio;
import java.util.List;

/**
 * Interfaz pasiva de la pantalla P-06: Listado y búsqueda de socios con acceso a la ficha y al alta.
 *
 * <p>Interfaz pasiva del patrón MVP (Vista Pasiva): la implementa la vista y la usa el presentador.
 *
 * <p>Casos de uso: CU-01, CU-02, CU-04
 */
public interface PantallaListadoSocios extends PantallaBase {

    /**
     * Muestra los socios encontrados.
     *
     * <p>Casos de uso: CU-04
     * @param filas valor de {@code filas}
     */
    void mostrarSocios(List<FilaSocio> filas);

    /**
     * Restablece los campos de búsqueda (texto y estado) con el criterio indicado: el inicial (estado «Activos»)
     * o el último usado, al volver desde la ficha (07A, P-06).
     *
     * <p>Casos de uso: CU-02, CU-04
     * @param criterio criterio que se muestra en los campos
     */
    void mostrarCriterio(CriterioBusquedaSocio criterio);
}
