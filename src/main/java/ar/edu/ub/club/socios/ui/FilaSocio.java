package ar.edu.ub.club.socios.ui;

import ar.edu.ub.club.socios.dominio.Socio;

/**
 * Fila del listado de socios (P-06) y de la búsqueda de socios de P-11: datos básicos, categoría, estado, grupo
 * vigente y si es titular.
 *
 * <p>Modelo de vista inmutable (record) que construye el presentador con {@code desde(socio)}.
 *
 * <p>Casos de uso: CU-04, CU-07, CU-10
 *
 * @param id socio
 * @param dni documento
 * @param apellido apellido
 * @param nombre nombre
 * @param categoria nombre de la categoría
 * @param estado estado de la cuenta
 * @param idGrupo grupo vigente
 * @param esTitular si es el titular de su grupo
 */
public record FilaSocio(Long id, String dni, String apellido, String nombre, String categoria, String estado, Long idGrupo, boolean esTitular) {

    /**
     * Construye la fila sin la marca de titular (las búsquedas de P-11 y P-19 no la muestran); el grupo vigente se
     * toma de {@code socio.getIdGrupoFamiliar()}.
     *
     * <p>Casos de uso: CU-07, CU-10, CU-28
     * @param socio socio
     * @return fila
     */
    public static FilaSocio desde(Socio socio) {
        return desde(socio, false);
    }

    /**
     * Construye la fila con la marca de titular que calculó la fachada ({@code ServicioSocios.titularesEntre}).
     * Cambio 7.0 (opción A, S1): la titularidad ya no se navega desde el socio.
     *
     * <p>Casos de uso: CU-02, CU-04
     * @param socio socio
     * @param esTitular si es el titular de su grupo
     * @return fila
     */
    public static FilaSocio desde(Socio socio, boolean esTitular) {
        return new FilaSocio(socio.getId(), socio.getDni(), socio.getApellido(), socio.getNombre(),
                socio.getCategoria() == null ? "" : socio.getCategoria().getNombre(), socio.getEstado().name(),
                socio.getIdGrupoFamiliar(), esTitular);
    }
}
