package ar.edu.ub.club.accesos.ui;

import ar.edu.ub.club.accesos.aplicacion.SesionUsuario;

/**
 * Interfaz de {@code accesos.ui} que oculta al presentador los detalles del Servlet y de Vaadin al iniciar y
 * cerrar la sesión del servidor (Protected Variations). La implementa {@code RegistroSesionVaadin}; en las pruebas
 * se reemplaza por un doble.
 *
 * <p>Casos de uso: CU-11, CU-12, CU-15, CU-17
 */
public interface RegistroSesionWeb {

    /**
     * Cambia el identificador de la sesión (prevención de fijación de sesión), guarda el {@code SecurityContext} en
     * la sesión HTTP, registra la sesión en el {@code SessionRegistry} y, si {@code sesion.tokenPersistente} existe
     * («Mantener la sesión iniciada», solo cuentas de socio), escribe la cookie remember-me de 30 días.
     *
     * <p>Casos de uso: CU-11
     * @param sesion Resultado de {@code ServicioAccesos.iniciarSesion}.
     */
    void iniciar(SesionUsuario sesion);

    /**
     * Lleva el navegador a P-01 con el aviso indicado ({@code aviso.ruta()}), ejecuta
     * {@code SecurityContextLogoutHandler}, invalida la sesión HTTP y la {@code VaadinSession} y borra la cookie
     * remember-me.
     *
     * <p>Cambio 7.0: recibe el aviso que muestra P-01 («Sesión cerrada» en CU-12 y CU-15, «Su cuenta fue
     * desactivada» en CU-17).
     *
     * <p>Casos de uso: CU-12, CU-15, CU-17
     * @param aviso aviso que muestra P-01 al llegar
     */
    void cerrar(AvisoInicioSesion aviso);
}
