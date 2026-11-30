package ar.edu.ub.club.accesos.ui;

import ar.edu.ub.club.accesos.aplicacion.CriterioBusquedaCuenta;
import ar.edu.ub.club.accesos.aplicacion.ServicioAccesos;
import ar.edu.ub.club.compartido.dominio.Reloj;
import ar.edu.ub.club.compartido.ui.PresentadorBase;
import com.vaadin.flow.spring.annotation.SpringComponent;
import com.vaadin.flow.spring.annotation.UIScope;
import java.time.LocalDateTime;

/**
 * Presentador de la pantalla P-13: Listado de cuentas de administrador con alta y desactivación, y búsqueda de
 * cuentas de cualquier tipo (columna Tipo de cuenta) para modificar sus datos de acceso (CU-15). MVP (Vista
 * Pasiva): convierte entidades y resúmenes en {@code FilaCuenta}.
 *
 * <p>Casos de uso: CU-14, CU-15, CU-17
 */
@SpringComponent
@UIScope
public class PresentadorCuentasAdministrador extends PresentadorBase<PantallaCuentasAdministrador> {

    /** Largo mínimo del texto de búsqueda (07A, P-13). */
    private static final int LARGO_MINIMO_BUSQUEDA = 2;

    /** Largo máximo del texto de búsqueda (07A, P-13). */
    private static final int LARGO_MAXIMO_BUSQUEDA = 60;

    /** Fachada del módulo accesos. */
    private final ServicioAccesos servicioAccesos;

    /** Momento actual (para mostrar el bloqueo temporal). */
    private final Reloj reloj;

    /** Cierre de la sesión web cuando el administrador desactiva su propia cuenta (CU-17, versión 7.0). */
    private final RegistroSesionWeb registroSesion;

    /**
     * Crea el presentador.
     *
     * <p>Casos de uso: CU-14, CU-15, CU-17
     * @param servicioAccesos fachada de accesos
     * @param reloj reloj del sistema
     * @param registroSesion registro de la sesión web (cierre al desactivar la propia cuenta)
     */
    public PresentadorCuentasAdministrador(ServicioAccesos servicioAccesos, Reloj reloj,
                                           RegistroSesionWeb registroSesion) {
        this.servicioAccesos = servicioAccesos;
        this.reloj = reloj;
        this.registroSesion = registroSesion;
    }

    /**
     * {@code ServicioAccesos.listarAdministradores(): List&lt;Administrador&gt;} → {@code FilaCuenta.desde(admin,
     * reloj.ahora())}
     *
     * <p>Casos de uso: CU-14, CU-15, CU-17
     */
    public void cargar() {
        LocalDateTime ahora = reloj.ahora();
        consultar(servicioAccesos::listarAdministradores)
                .map(lista -> lista.stream().map(a -> FilaCuenta.desde(a, ahora)).toList())
                .ifPresent(pantalla::mostrarCuentas);
    }

    /**
     * {@code ServicioAccesos.buscarCuentas(new CriterioBusquedaCuenta(texto)): List&lt;ResumenCuenta&gt;} → {@code
     * FilaCuenta.desde(resumen)}. Cambio 7.0 (07A, P-13): sin texto vuelve al listado de administradores; el texto
     * debe tener de 2 a 60 caracteres; sin resultados muestra «No hay coincidencias» (CU-15 flujo Sin
     * coincidencias).
     *
     * <p>Casos de uso: CU-15, CU-17
     * @param texto texto de búsqueda
     */
    public void alBuscar(String texto) {
        String buscado = texto == null ? "" : texto.strip();
        if (buscado.isEmpty()) {
            cargar();
            return;
        }
        if (buscado.length() < LARGO_MINIMO_BUSQUEDA || buscado.length() > LARGO_MAXIMO_BUSQUEDA) {
            pantalla.mostrarError("Ingrese de 2 a 60 caracteres para buscar.");
            return;
        }
        consultar(() -> servicioAccesos.buscarCuentas(new CriterioBusquedaCuenta(buscado)))
                .map(lista -> lista.stream().map(FilaCuenta::desde).toList())
                .ifPresent(filas -> {
                    pantalla.mostrarCuentas(filas);
                    if (filas.isEmpty()) {
                        pantalla.mostrarMensaje("No hay coincidencias");
                    }
                });
    }

    /**
     * {@code navegarA("cuentas/formulario")} (CU-14 paso 1).
     *
     * <p>Casos de uso: CU-14
     */
    public void alNueva() {
        pantalla.navegarA("cuentas/formulario");
    }

    /**
     * {@code navegarA("cuentas/formulario/" + idUsuario)} (CU-15 paso 3).
     *
     * <p>Casos de uso: CU-15
     * @param idUsuario cuenta elegida
     */
    public void alModificarAcceso(Long idUsuario) {
        pantalla.navegarA("cuentas/formulario/" + idUsuario);
    }

    /**
     * El administrador eligió «Desactivar» en una fila: compara la cuenta con la de la sesión
     * ({@code ServicioAccesos.consultarSesionActual()}) y pide a la pantalla el diálogo de confirmación, con la
     * advertencia de cierre de sesión si es la propia (CU-17 paso 5 y Observaciones del 07A).
     *
     * <p>Agregado en la versión 7.0.
     *
     * <p>Casos de uso: CU-17
     * @param fila cuenta elegida
     */
    public void alElegirDesactivar(FilaCuenta fila) {
        pantalla.pedirConfirmacionDesactivacion(fila, esCuentaDeLaSesion(fila.id()));
    }

    /**
     * {@code ServicioAccesos.desactivarCuenta(idUsuario)}; luego {@code cargar()} (CU-17; la confirmación la pide
     * la vista con {@code DialogoConfirmacion}). Si la cuenta desactivada es la de la sesión, el servidor ya
     * invalidó su sesión: en lugar de recargar el listado (que terminaba en un recuadro de error técnico) cierra la
     * sesión web y lleva a P-01 con «Su cuenta fue desactivada» (flujo Desactivación de la propia cuenta, cambio
     * 7.0).
     *
     * <p>Casos de uso: CU-17
     * @param idUsuario cuenta a desactivar
     */
    public void alDesactivar(Long idUsuario) {
        boolean propia = esCuentaDeLaSesion(idUsuario);
        if (ejecutar(() -> servicioAccesos.desactivarCuenta(idUsuario))) {
            if (propia) {
                registroSesion.cerrar(AvisoInicioSesion.CUENTA_DESACTIVADA);
                return;
            }
            pantalla.mostrarMensaje("La cuenta quedó desactivada.");
            cargar();
        }
    }

    /**
     * Indica si la cuenta es la de la sesión actual ({@code ServicioAccesos.consultarSesionActual().getIdUsuario()}).
     *
     * <p>Agregado en la versión 7.0.
     *
     * <p>Casos de uso: CU-17
     * @param idUsuario cuenta a comparar
     * @return true si es la cuenta de la sesión
     */
    private boolean esCuentaDeLaSesion(Long idUsuario) {
        return consultar(servicioAccesos::consultarSesionActual)
                .map(sesion -> idUsuario != null && idUsuario.equals(sesion.getIdUsuario()))
                .orElse(false);
    }
}
