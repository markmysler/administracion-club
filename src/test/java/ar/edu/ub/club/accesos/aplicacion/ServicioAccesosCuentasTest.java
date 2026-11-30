package ar.edu.ub.club.accesos.aplicacion;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import ar.edu.ub.club.accesos.dominio.Administrador;
import ar.edu.ub.club.accesos.dominio.CodificadorClave;
import ar.edu.ub.club.accesos.dominio.EstadoCuenta;
import ar.edu.ub.club.accesos.dominio.ListaContrasenasProhibidas;
import ar.edu.ub.club.accesos.dominio.PoliticaContrasenas;
import ar.edu.ub.club.accesos.dominio.Usuario;
import ar.edu.ub.club.auditoria.aplicacion.ServicioAuditoria;
import ar.edu.ub.club.compartido.dominio.Reloj;
import ar.edu.ub.club.compartido.excepciones.ErrorNegocio;
import ar.edu.ub.club.compartido.persistencia.FachadaPersistencia;
import ar.edu.ub.club.compartido.seguridad.ControlAcceso;
import ar.edu.ub.club.notificaciones.integracion.ServicioCorreo;
import java.time.LocalDateTime;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Pruebas de los cambios 7.0 de {@code ServicioAccesos}: formato del nombre de usuario en el alta de administrador
 * (CU-14) y cierre de las sesiones al modificar los datos de acceso aunque no cambie la clave (CU-15).
 *
 * <p>Casos de uso: CU-14, CU-15
 */
class ServicioAccesosCuentasTest {

    /** Momento fijo de las pruebas. */
    private static final LocalDateTime AHORA = LocalDateTime.of(2026, 11, 29, 10, 0);

    /** Doble de la fachada de persistencia. */
    private FachadaPersistencia fachada;

    /** Doble del gestor de sesiones. */
    private GestorSesiones gestor;

    /** Fachada bajo prueba. */
    private ServicioAccesos servicio;

    /**
     * Arma la fachada con un administrador en la sesión.
     *
     * <p>Casos de uso: CU-14, CU-15
     */
    @BeforeEach
    void preparar() {
        fachada = mock(FachadaPersistencia.class);
        gestor = mock(GestorSesiones.class);
        CodificadorClave codificador = mock(CodificadorClave.class);
        when(codificador.codificar(any())).thenReturn("hash");
        Reloj reloj = mock(Reloj.class);
        when(reloj.ahora()).thenReturn(AHORA);
        Administrador actor = administrador(1L, "admin");
        UsuarioActual usuarioActual = mock(UsuarioActual.class);
        when(usuarioActual.obtener()).thenReturn(actor);
        servicio = new ServicioAccesos(fachada, codificador, mock(ServicioCorreo.class), new ControlAcceso(),
                usuarioActual, mock(ServicioAuditoria.class), gestor,
                new PoliticaContrasenas(new ListaContrasenasProhibidas(Set.of())), reloj, "http://localhost");
    }

    /**
     * Administrador activo de prueba.
     *
     * <p>Casos de uso: CU-14, CU-15
     * @param id identificador
     * @param username nombre de usuario
     * @return administrador
     */
    private static Administrador administrador(Long id, String username) {
        return Administrador.reconstituir(id, username, username + "@club.local", "hash", EstadoCuenta.ACTIVA, 0,
                null, AHORA.minusDays(10), "Admin", "Prueba");
    }

    /**
     * Un nombre de usuario con un carácter fuera de letras, dígitos, punto y guion se rechaza en el alta de
     * administrador y no se guarda nada (07A, P-14).
     *
     * <p>Casos de uso: CU-14
     */
    @Test
    void crearAdministradorRechazaUsernameConCaracterNoPermitido() {
        DatosAdministrador datos = new DatosAdministrador();
        datos.setNombre("Ana");
        datos.setApellido("Pérez");
        datos.setUsername("ana_perez");
        datos.setEmail("ana@club.local");
        datos.setClaveInicial("una clave larga y segura");
        ErrorNegocio error = assertThrows(ErrorNegocio.class, () -> servicio.crearAdministrador(datos));
        assertEquals("username", error.getCampo());
        verify(fachada, never()).put(any());
    }

    /**
     * Cambiar solo el correo cierra igual las sesiones abiertas de la cuenta (02D, CU-15).
     *
     * <p>Casos de uso: CU-15
     */
    @Test
    void modificarDatosAccesoSinCambiarClaveCierraLasSesiones() {
        Administrador cuenta = administrador(2L, "operador");
        when(fachada.get(eq(2L), eq(Usuario.class))).thenReturn(cuenta);
        DatosAcceso datos = new DatosAcceso();
        datos.setUsername("operador");
        datos.setEmail("nuevo.correo@club.local");
        servicio.modificarDatosAcceso(2L, datos);
        verify(gestor).revocarTokensDe(cuenta);
        verify(gestor).invalidarSesionesDe(cuenta);
    }

    /**
     * Al modificar, un nombre de usuario nuevo debe cumplir {@code Usuario.PATRON_USERNAME}: se rechaza con el
     * campo {@code username} y no se guarda nada (P-29).
     *
     * <p>Casos de uso: CU-15
     */
    @Test
    void modificarDatosAccesoRechazaUsernameNuevoConCaracterNoPermitido() {
        Administrador cuenta = administrador(2L, "operador");
        when(fachada.get(eq(2L), eq(Usuario.class))).thenReturn(cuenta);
        DatosAcceso datos = new DatosAcceso();
        datos.setUsername("operador_nuevo");
        datos.setEmail("operador@club.local");
        ErrorNegocio error = assertThrows(ErrorNegocio.class, () -> servicio.modificarDatosAcceso(2L, datos));
        assertEquals("username", error.getCampo());
        assertEquals(Usuario.MENSAJE_USERNAME, error.getMensaje());
        verify(fachada, never()).put(any());
    }

    /**
     * Una cuenta existente que conserva un nombre de usuario fuera de {@code Usuario.PATRON_USERNAME} puede
     * modificar sus otros datos: la regla se aplica solo si el usuario cambia (P-29).
     *
     * <p>Casos de uso: CU-15
     */
    @Test
    void modificarDatosAccesoNoRevalidaElUsernameQueNoCambia() {
        Administrador cuenta = administrador(2L, "operador_viejo");
        when(fachada.get(eq(2L), eq(Usuario.class))).thenReturn(cuenta);
        DatosAcceso datos = new DatosAcceso();
        datos.setUsername("operador_viejo");
        datos.setEmail("otro.correo@club.local");
        servicio.modificarDatosAcceso(2L, datos);
        verify(fachada).put(cuenta);
    }
}
