package ar.edu.ub.club.pagos.ui;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import ar.edu.ub.club.accesos.aplicacion.UsuarioActual;
import ar.edu.ub.club.accesos.dominio.Usuario;
import ar.edu.ub.club.compartido.dominio.Reloj;
import ar.edu.ub.club.compartido.seguridad.ControlAcceso;
import ar.edu.ub.club.compartido.seguridad.Permiso;
import ar.edu.ub.club.cuotas.aplicacion.ServicioCuotas;
import ar.edu.ub.club.grupos.aplicacion.ServicioGruposFamiliares;
import ar.edu.ub.club.pagos.aplicacion.FiltroPagos;
import ar.edu.ub.club.pagos.aplicacion.ServicioPagos;
import ar.edu.ub.club.socios.aplicacion.ServicioSocios;
import ar.edu.ub.club.socios.aplicacion.SocioActual;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Pruebas de los mensajes sin resultados de {@code PresentadorPagosComprobantes} (P-28): en la carga de la vista con
 * el rango por omisión se informa «No hay pagos registrados» (flujo Sin pagos) y al filtrar, «Ningún pago cumple el
 * filtro» (flujo Filtro inválido o sin resultados).
 *
 * <p>Casos de uso: CU-37
 */
class PresentadorPagosComprobantesTest {

    /** Pantalla simulada. */
    private PantallaPagosComprobantes pantalla;

    /** Presentador bajo prueba. */
    private PresentadorPagosComprobantes presentador;

    /**
     * Arma el presentador para un administrador sin pagos en su alcance.
     *
     * <p>Casos de uso: CU-37
     */
    @BeforeEach
    void preparar() {
        pantalla = mock(PantallaPagosComprobantes.class);
        ServicioPagos servicioPagos = mock(ServicioPagos.class);
        UsuarioActual usuarioActual = mock(UsuarioActual.class);
        Usuario usuario = mock(Usuario.class);
        when(usuarioActual.obtener()).thenReturn(usuario);
        ControlAcceso controlAcceso = mock(ControlAcceso.class);
        when(controlAcceso.tienePermiso(usuario, Permiso.CONSULTAR_PAGOS_PROPIOS)).thenReturn(false);
        when(servicioPagos.consultarPagos(any(), any())).thenReturn(List.of());
        presentador = new PresentadorPagosComprobantes(servicioPagos, mock(ServicioSocios.class),
                mock(ServicioCuotas.class), mock(ServicioGruposFamiliares.class), usuarioActual,
                mock(SocioActual.class), controlAcceso, mock(Reloj.class));
        presentador.vincular(pantalla);
    }

    /**
     * Filtro con solo el rango de fechas por omisión.
     *
     * <p>Casos de uso: CU-37
     * @return filtro
     */
    private static FiltroPagos rangoPorOmision() {
        FiltroPagos filtro = new FiltroPagos();
        LocalDate hoy = LocalDate.of(2026, 10, 15);
        filtro.setDesde(hoy.minusMonths(12));
        filtro.setHasta(hoy);
        return filtro;
    }

    /**
     * Carga inicial sin pagos: «No hay pagos registrados».
     *
     * <p>Casos de uso: CU-37
     */
    @Test
    void cargaInicialSinPagosInformaNoHayPagos() {
        presentador.cargarInicial(rangoPorOmision());
        verify(pantalla).mostrarMensaje("No hay pagos registrados");
    }

    /**
     * Carga inicial con el período recibido de P-25 y sin pagos: es un filtro.
     *
     * <p>Casos de uso: CU-37
     */
    @Test
    void cargaInicialConPeriodoInformaFiltroSinResultados() {
        FiltroPagos filtro = new FiltroPagos();
        filtro.setPeriodo("2026-10");
        presentador.cargarInicial(filtro);
        verify(pantalla).mostrarMensaje("Ningún pago cumple el filtro");
    }

    /**
     * Filtrar con el rango y sin resultados: «Ningún pago cumple el filtro».
     *
     * <p>Casos de uso: CU-37
     */
    @Test
    void filtrarSinResultadosInformaFiltro() {
        presentador.cargar(rangoPorOmision());
        verify(pantalla).mostrarMensaje("Ningún pago cumple el filtro");
    }
}
