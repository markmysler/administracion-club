package ar.edu.ub.club.accesos.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import ar.edu.ub.club.accesos.aplicacion.CriterioBusquedaCuenta;
import ar.edu.ub.club.accesos.aplicacion.ServicioAccesos;
import ar.edu.ub.club.accesos.aplicacion.SesionUsuario;
import ar.edu.ub.club.compartido.dominio.Reloj;
import ar.edu.ub.club.compartido.seguridad.Permiso;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Pruebas de {@code PresentadorCuentasAdministrador} con una pantalla falsa: desactivación de la propia cuenta
 * (cierra la sesión y va a P-01 sin recargar el listado), advertencia del diálogo y reglas de la búsqueda (versión
 * 7.0).
 *
 * <p>Casos de uso: CU-15, CU-17
 */
class PresentadorCuentasAdministradorTest {

    /** Pantalla falsa que registra lo que le pide el presentador. */
    static class PantallaFalsa implements PantallaCuentasAdministrador {

        /** Últimas filas mostradas. */
        List<FilaCuenta> filas;

        /** Veces que se mostraron filas. */
        int cargas;

        /** Mensajes informativos. */
        final List<String> mensajes = new ArrayList<>();

        /** Último error. */
        String error;

        /** Último valor de «propia» pedido al diálogo ({@code null} si no se pidió). */
        Boolean propia;

        /**
         * Registra las filas.
         *
         * <p>Casos de uso: CU-15, CU-17
         * @param filas filas
         */
        @Override
        public void mostrarCuentas(List<FilaCuenta> filas) {
            this.filas = filas;
            cargas++;
        }

        /**
         * Registra el pedido del diálogo.
         *
         * <p>Casos de uso: CU-17
         * @param fila fila
         * @param propia si es la propia cuenta
         */
        @Override
        public void pedirConfirmacionDesactivacion(FilaCuenta fila, boolean propia) {
            this.propia = propia;
        }

        /**
         * Registra el error.
         *
         * <p>Casos de uso: CU-15, CU-17
         * @param mensaje mensaje
         */
        @Override
        public void mostrarError(String mensaje) {
            error = mensaje;
        }

        /**
         * Registra el mensaje.
         *
         * <p>Casos de uso: CU-15, CU-17
         * @param mensaje mensaje
         */
        @Override
        public void mostrarMensaje(String mensaje) {
            mensajes.add(mensaje);
        }

        /**
         * Sin uso.
         *
         * <p>Casos de uso: CU-15
         * @param campo campo
         * @param mensaje mensaje
         */
        @Override
        public void marcarCampo(String campo, String mensaje) {
            error = mensaje;
        }

        /**
         * Sin uso.
         *
         * <p>Casos de uso: CU-15
         * @param ruta ruta
         */
        @Override
        public void navegarA(String ruta) {
            // sin efecto
        }
    }

    /** Doble de la fachada. */
    private ServicioAccesos servicio;

    /** Doble del registro de la sesión web. */
    private RegistroSesionWeb registro;

    /** Pantalla falsa. */
    private PantallaFalsa pantalla;

    /** Presentador bajo prueba. */
    private PresentadorCuentasAdministrador presentador;

    /**
     * Arma el presentador; la sesión actual es la de la cuenta 7.
     *
     * <p>Casos de uso: CU-17
     */
    @BeforeEach
    void preparar() {
        servicio = mock(ServicioAccesos.class);
        registro = mock(RegistroSesionWeb.class);
        Reloj reloj = mock(Reloj.class);
        when(reloj.ahora()).thenReturn(LocalDateTime.of(2026, 11, 29, 10, 0));
        when(servicio.consultarSesionActual())
                .thenReturn(new SesionUsuario(7L, "Pérez, Ana", Set.of(Permiso.GESTIONAR_CUENTAS)));
        when(servicio.listarAdministradores()).thenReturn(List.of());
        pantalla = new PantallaFalsa();
        presentador = new PresentadorCuentasAdministrador(servicio, reloj, registro);
        presentador.vincular(pantalla);
    }

    /**
     * Fila de un administrador activo.
     *
     * <p>Casos de uso: CU-17
     * @param id identificador
     * @return fila
     */
    private static FilaCuenta fila(Long id) {
        return new FilaCuenta(id, "admin" + id, "Admin " + id, "a" + id + "@club.test", "Administrador", "Activa",
                false);
    }

    /**
     * Al desactivar la propia cuenta cierra la sesión web con «Su cuenta fue desactivada» y no recarga el listado
     * (antes la recarga terminaba en un recuadro de error técnico).
     *
     * <p>Casos de uso: CU-17
     */
    @Test
    void desactivarLaPropiaCuentaCierraLaSesionYVaAInicioSesion() {
        presentador.alDesactivar(7L);
        verify(servicio).desactivarCuenta(7L);
        verify(registro).cerrar(AvisoInicioSesion.CUENTA_DESACTIVADA);
        verify(servicio, never()).listarAdministradores();
        assertEquals(0, pantalla.cargas);
    }

    /**
     * Al desactivar otra cuenta no cierra la sesión: informa y recarga el listado.
     *
     * <p>Casos de uso: CU-17
     */
    @Test
    void desactivarOtraCuentaRecargaElListado() {
        presentador.alDesactivar(8L);
        verify(registro, never()).cerrar(any());
        assertTrue(pantalla.mensajes.contains("La cuenta quedó desactivada."));
        assertEquals(1, pantalla.cargas);
    }

    /**
     * El diálogo recibe la marca de cuenta propia solo para la cuenta de la sesión.
     *
     * <p>Casos de uso: CU-17
     */
    @Test
    void elDialogoAdviertesSoloEnLaPropiaCuenta() {
        presentador.alElegirDesactivar(fila(7L));
        assertTrue(pantalla.propia);
        presentador.alElegirDesactivar(fila(8L));
        assertFalse(pantalla.propia);
    }

    /**
     * Las filas ofrecen «Desactivar» solo en administradores activos y «Modificar acceso» solo en cuentas activas.
     *
     * <p>Casos de uso: CU-15, CU-17
     */
    @Test
    void reglasDeLasAccionesPorFila() {
        assertTrue(fila(1L).esAdministradorActivo());
        FilaCuenta socio = new FilaCuenta(2L, "socio", "Socio", "s@club.test", "Socio", "Activa", false);
        FilaCuenta inactiva = new FilaCuenta(3L, "baja", "Baja", "b@club.test", "Administrador", "Inactiva", false);
        assertFalse(socio.esAdministradorActivo());
        assertTrue(socio.activa());
        assertFalse(inactiva.esAdministradorActivo());
        assertFalse(inactiva.activa());
    }

    /**
     * Un texto de búsqueda de un carácter se rechaza sin llamar a la fachada; sin texto vuelve al listado de
     * administradores.
     *
     * <p>Casos de uso: CU-15
     */
    @Test
    void laBusquedaExigeDeDosASesentaCaracteres() {
        presentador.alBuscar("a");
        assertEquals("Ingrese de 2 a 60 caracteres para buscar.", pantalla.error);
        verify(servicio, never()).buscarCuentas(any(CriterioBusquedaCuenta.class));
        presentador.alBuscar("  ");
        verify(servicio).listarAdministradores();
        assertNull(pantalla.filas == null ? null : (pantalla.filas.isEmpty() ? null : pantalla.filas));
    }

    /**
     * Una búsqueda sin resultados muestra «No hay coincidencias» (CU-15 flujo Sin coincidencias).
     *
     * <p>Casos de uso: CU-15
     */
    @Test
    void busquedaSinResultadosInforma() {
        when(servicio.buscarCuentas(any(CriterioBusquedaCuenta.class))).thenReturn(List.of());
        presentador.alBuscar("zz");
        assertTrue(pantalla.mensajes.contains("No hay coincidencias"));
    }

    /**
     * P-01 muestra el aviso que llega en la dirección y no muestra nada con un código desconocido.
     *
     * <p>Casos de uso: CU-12, CU-17
     */
    @Test
    void avisosDeInicioSesion() {
        assertEquals("inicio-sesion?aviso=cuenta-desactivada", AvisoInicioSesion.CUENTA_DESACTIVADA.ruta());
        assertEquals(AvisoInicioSesion.SESION_CERRADA, AvisoInicioSesion.desdeCodigo("sesion-cerrada").orElseThrow());
        assertTrue(AvisoInicioSesion.desdeCodigo("otro").isEmpty());
        assertTrue(AvisoInicioSesion.desdeCodigo(null).isEmpty());
    }
}
