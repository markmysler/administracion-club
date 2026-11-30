package ar.edu.ub.club.grupos.aplicacion;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import ar.edu.ub.club.accesos.aplicacion.UsuarioActual;
import ar.edu.ub.club.accesos.dominio.EstadoCuenta;
import ar.edu.ub.club.auditoria.aplicacion.ServicioAuditoria;
import ar.edu.ub.club.compartido.dominio.Dinero;
import ar.edu.ub.club.compartido.dominio.Reloj;
import ar.edu.ub.club.compartido.persistencia.FachadaPersistencia;
import ar.edu.ub.club.compartido.seguridad.ControlAcceso;
import ar.edu.ub.club.grupos.dominio.GrupoFamiliar;
import ar.edu.ub.club.socios.dominio.CategoriaSocio;
import ar.edu.ub.club.socios.dominio.Socio;
import java.time.LocalDate;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;

/**
 * Pruebas de {@code ServicioGruposFamiliares} sin base de datos: la fachada de persistencia y el reloj son dobles
 * de Mockito.
 *
 * <p>Casos de uso: CU-01, CU-09
 */
class ServicioGruposFamiliaresTest {

    /**
     * El grupo unipersonal toma su fecha de creación de {@code Reloj.hoy()} (P-47), tiene al socio como único
     * integrante y titular, y se guarda.
     *
     * <p>Casos de uso: CU-01, CU-09
     */
    @Test
    void crearGrupoUnipersonalUsaLaFechaDelReloj() {
        FachadaPersistencia fachada = mock(FachadaPersistencia.class);
        Reloj reloj = mock(Reloj.class);
        LocalDate hoy = LocalDate.of(2026, 11, 10);
        when(reloj.hoy()).thenReturn(hoy);
        ServicioGruposFamiliares servicio = new ServicioGruposFamiliares(fachada, new ControlAcceso(),
                mock(UsuarioActual.class), mock(ServicioAuditoria.class), reloj);
        Socio socio = Socio.reconstituir(10L, "u10", "u10@club.test", "hash", EstadoCuenta.ACTIVA, 0, null,
                LocalDateTime.of(2026, 1, 1, 9, 0), "20000010", "N10", "A10", LocalDate.of(1990, 1, 1),
                null, null, LocalDate.of(2026, 1, 1));
        socio.restaurarAsociaciones(CategoriaSocio.reconstituir(1L, "Activo", Dinero.de("10000"), true), null);
        GrupoFamiliar grupo = servicio.crearGrupoUnipersonal(socio);
        assertEquals(hoy, grupo.getFechaCreacion());
        assertTrue(grupo.esTitular(socio));
        assertEquals(1, grupo.integrantesActivos().size());
        verify(fachada).put(grupo);
    }
}
