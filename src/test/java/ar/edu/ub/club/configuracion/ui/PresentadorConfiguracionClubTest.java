package ar.edu.ub.club.configuracion.ui;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import ar.edu.ub.club.compartido.excepciones.ErrorNegocio;
import ar.edu.ub.club.configuracion.aplicacion.DatosConfiguracionClub;
import ar.edu.ub.club.configuracion.aplicacion.ServicioConfiguracionClub;
import ar.edu.ub.club.configuracion.dominio.ConfiguracionClub;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Pruebas de {@code PresentadorConfiguracionClub} (P-34): al guardar bien informa «Datos del club actualizados» y
 * pide actualizar el nombre del encabezado; si la fachada rechaza, no lo actualiza.
 *
 * <p>Casos de uso: CU-41
 */
class PresentadorConfiguracionClubTest {

    /** Pantalla simulada. */
    private PantallaConfiguracionClub pantalla;

    /** Fachada simulada. */
    private ServicioConfiguracionClub servicio;

    /** Presentador bajo prueba. */
    private PresentadorConfiguracionClub presentador;

    /**
     * Arma el presentador.
     *
     * <p>Casos de uso: CU-41
     */
    @BeforeEach
    void preparar() {
        pantalla = mock(PantallaConfiguracionClub.class);
        servicio = mock(ServicioConfiguracionClub.class);
        presentador = new PresentadorConfiguracionClub(servicio);
        presentador.vincular(pantalla);
    }

    /**
     * Guardado correcto: mensaje y actualización del encabezado.
     *
     * <p>Casos de uso: CU-41
     */
    @Test
    void guardarActualizaElNombreDelEncabezado() {
        ConfiguracionClub configuracion = mock(ConfiguracionClub.class);
        when(configuracion.getNombre()).thenReturn("Club Nuevo");
        when(servicio.modificar(any())).thenReturn(configuracion);
        presentador.alGuardar(new DatosConfiguracionClub());
        verify(pantalla).mostrarMensaje("Datos del club actualizados");
        verify(pantalla).actualizarNombreClub();
    }

    /**
     * Guardado rechazado: no se actualiza el encabezado.
     *
     * <p>Casos de uso: CU-41
     */
    @Test
    void guardarRechazadoNoActualizaElEncabezado() {
        when(servicio.modificar(any())).thenThrow(new ErrorNegocio("nombre", "El nombre del club es obligatorio"));
        presentador.alGuardar(new DatosConfiguracionClub());
        verify(pantalla).marcarCampo("nombre", "El nombre del club es obligatorio");
        verify(pantalla, never()).actualizarNombreClub();
    }
}
