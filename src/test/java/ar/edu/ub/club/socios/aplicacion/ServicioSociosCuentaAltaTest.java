package ar.edu.ub.club.socios.aplicacion;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import ar.edu.ub.club.accesos.aplicacion.GestorSesiones;
import ar.edu.ub.club.accesos.aplicacion.UsuarioActual;
import ar.edu.ub.club.accesos.dominio.CodificadorClave;
import ar.edu.ub.club.accesos.dominio.PoliticaContrasenas;
import ar.edu.ub.club.accesos.dominio.Usuario;
import ar.edu.ub.club.accesos.persistencia.UsuarioPorEmail;
import ar.edu.ub.club.auditoria.aplicacion.ServicioAuditoria;
import ar.edu.ub.club.compartido.dominio.ConsultaReservasFuturas;
import ar.edu.ub.club.compartido.dominio.Dinero;
import ar.edu.ub.club.compartido.dominio.Reloj;
import ar.edu.ub.club.compartido.excepciones.ErrorNegocio;
import ar.edu.ub.club.compartido.persistencia.FachadaPersistencia;
import ar.edu.ub.club.compartido.seguridad.ControlAcceso;
import ar.edu.ub.club.compartido.seguridad.Permiso;
import ar.edu.ub.club.grupos.aplicacion.ServicioGruposFamiliares;
import ar.edu.ub.club.socios.dominio.CategoriaSocio;
import ar.edu.ub.club.socios.dominio.DatosSocio;
import ar.edu.ub.club.socios.dominio.Socio;
import java.time.LocalDate;
import java.util.EnumSet;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.context.ApplicationEventPublisher;

/**
 * Pruebas de las validaciones de la cuenta en el alta del socio que agregó la versión 7.0 (07A, P-07): nombre de
 * usuario de 4 a 50 letras, dígitos, puntos o guiones y correo de hasta 120 caracteres que se guarda en minúsculas.
 *
 * <p>Casos de uso: CU-01, CU-16
 */
class ServicioSociosCuentaAltaTest {

    /** Doble de la fachada de persistencia. */
    private FachadaPersistencia fachada;

    /** Doble de la fachada de grupos (recibe el socio creado). */
    private ServicioGruposFamiliares servicioGrupos;

    /** Fachada bajo prueba. */
    private ServicioSocios servicio;

    /**
     * Arma la fachada con dobles de sus colaboradores y una categoría activa con id 1.
     *
     * <p>Casos de uso: CU-01
     */
    @BeforeEach
    void preparar() {
        fachada = mock(FachadaPersistencia.class);
        servicioGrupos = mock(ServicioGruposFamiliares.class);
        Usuario administrador = mock(Usuario.class);
        when(administrador.obtenerPermisos()).thenReturn(EnumSet.allOf(Permiso.class));
        UsuarioActual usuarioActual = mock(UsuarioActual.class);
        when(usuarioActual.obtener()).thenReturn(administrador);
        CodificadorClave codificador = mock(CodificadorClave.class);
        when(codificador.codificar(anyString())).thenReturn("hash");
        when(fachada.get(eq(1L), eq(CategoriaSocio.class)))
                .thenReturn(CategoriaSocio.reconstituir(1L, "Activo", Dinero.de("10000"), true));
        servicio = new ServicioSocios(fachada, servicioGrupos, mock(ConsultaReservasFuturas.class),
                mock(ApplicationEventPublisher.class), codificador, mock(PoliticaContrasenas.class),
                new ControlAcceso(), usuarioActual, mock(ServicioAuditoria.class), mock(GestorSesiones.class),
                mock(Reloj.class));
    }

    /**
     * Datos válidos de un alta.
     *
     * <p>Casos de uso: CU-01
     * @return datos
     */
    private static DatosSocio datos() {
        DatosSocio datos = new DatosSocio();
        datos.setDni("30111222");
        datos.setNombre("Lucía");
        datos.setApellido("Gómez");
        datos.setFechaNacimiento(LocalDate.of(1995, 3, 4));
        datos.setIdCategoria(1L);
        datos.setEmail("Lucia.Gomez@Club.test");
        datos.setUsername("lucia.gomez");
        datos.setClaveInicial("una clave larga y segura");
        return datos;
    }

    /**
     * Un nombre de usuario de menos de 4 caracteres se rechaza y marca el campo {@code username}.
     *
     * <p>Casos de uso: CU-01
     */
    @Test
    void rechazaUsernameCorto() {
        DatosSocio datos = datos();
        datos.setUsername("abc");
        ErrorNegocio error = assertThrows(ErrorNegocio.class, () -> servicio.registrarSocio(datos));
        assertEquals("username", error.getCampo());
    }

    /**
     * Un nombre de usuario con un carácter fuera de letras, dígitos, punto y guion se rechaza.
     *
     * <p>Casos de uso: CU-01
     */
    @Test
    void rechazaUsernameConCaracterNoPermitido() {
        DatosSocio datos = datos();
        datos.setUsername("lucia_gomez");
        ErrorNegocio error = assertThrows(ErrorNegocio.class, () -> servicio.registrarSocio(datos));
        assertEquals("username", error.getCampo());
    }

    /**
     * Un correo de más de 120 caracteres se rechaza y marca el campo {@code email}.
     *
     * <p>Casos de uso: CU-01
     */
    @Test
    void rechazaCorreoDemasiadoLargo() {
        DatosSocio datos = datos();
        datos.setEmail("a".repeat(115) + "@club.test");
        ErrorNegocio error = assertThrows(ErrorNegocio.class, () -> servicio.registrarSocio(datos));
        assertEquals("email", error.getCampo());
    }

    /**
     * Con datos válidos el socio se crea con el correo en minúsculas («Se guarda en minúsculas», 07A).
     *
     * <p>Casos de uso: CU-01, CU-16
     */
    @Test
    void guardaElCorreoEnMinusculas() {
        servicio.registrarSocio(datos());
        ArgumentCaptor<Socio> creado = ArgumentCaptor.forClass(Socio.class);
        verify(servicioGrupos).crearGrupoUnipersonal(creado.capture());
        assertEquals("lucia.gomez@club.test", creado.getValue().getEmail());
        assertEquals("lucia.gomez", creado.getValue().getUsername());
        verify(fachada).contar(any(UsuarioPorEmail.class));
    }
}
