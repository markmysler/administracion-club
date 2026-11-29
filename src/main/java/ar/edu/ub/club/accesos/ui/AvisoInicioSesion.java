package ar.edu.ub.club.accesos.ui;

import java.util.Arrays;
import java.util.Optional;

/**
 * Avisos que P-01 muestra al llegar después de un cierre de sesión. Como el cierre invalida la sesión HTTP y la de
 * Vaadin, el aviso no puede quedar en la sesión: viaja como parámetro de consulta {@code aviso} de la ruta
 * {@code inicio-sesion} con un código fijo (nunca texto libre ni datos personales).
 *
 * <p>Agregado en la versión 7.0.
 *
 * <p>Casos de uso: CU-12, CU-15, CU-17
 */
public enum AvisoInicioSesion {

    /**
     * Cierre de sesión pedido por el usuario (CU-12 paso 5) o por la modificación de su propia cuenta (CU-15).
     *
     * <p>Casos de uso: CU-12, CU-15
     */
    SESION_CERRADA("sesion-cerrada", "Sesión cerrada"),

    /**
     * Desactivación de la propia cuenta (CU-17, flujo Desactivación de la propia cuenta).
     *
     * <p>Casos de uso: CU-17
     */
    CUENTA_DESACTIVADA("cuenta-desactivada", "Su cuenta fue desactivada");

    /** Nombre del parámetro de consulta de la ruta {@code inicio-sesion}. */
    public static final String PARAMETRO = "aviso";

    /** Código que viaja en la dirección. */
    private final String codigo;

    /** Texto que muestra P-01. */
    private final String texto;

    /**
     * Crea el aviso.
     *
     * <p>Casos de uso: CU-12, CU-15, CU-17
     * @param codigo código del parámetro de consulta
     * @param texto texto para el usuario
     */
    AvisoInicioSesion(String codigo, String texto) {
        this.codigo = codigo;
        this.texto = texto;
    }

    /**
     * Ruta de P-01 con el aviso como parámetro de consulta ({@code inicio-sesion?aviso=codigo}).
     *
     * <p>Casos de uso: CU-12, CU-15, CU-17
     * @return ruta relativa
     */
    public String ruta() {
        return "inicio-sesion?" + PARAMETRO + "=" + codigo;
    }

    /**
     * Texto que muestra P-01.
     *
     * <p>Casos de uso: CU-12, CU-15, CU-17
     * @return texto
     */
    public String texto() {
        return texto;
    }

    /**
     * Busca el aviso por su código; un código desconocido o ausente no muestra nada.
     *
     * <p>Casos de uso: CU-12, CU-15, CU-17
     * @param codigo código leído de la dirección (puede ser {@code null})
     * @return aviso o vacío
     */
    public static Optional<AvisoInicioSesion> desdeCodigo(String codigo) {
        return Arrays.stream(values()).filter(a -> a.codigo.equals(codigo)).findFirst();
    }
}
