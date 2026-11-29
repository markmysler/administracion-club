package ar.edu.ub.club.pagos.ui;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import ar.edu.ub.club.accesos.aplicacion.UsuarioActual;
import ar.edu.ub.club.cuotas.aplicacion.ServicioCuotas;
import ar.edu.ub.club.grupos.aplicacion.ServicioGruposFamiliares;
import ar.edu.ub.club.pagos.aplicacion.ServicioPagos;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * Pruebas de la validación del texto de búsqueda de {@code PresentadorPagoManual} (P-30): obligatorio, de 2 a 60
 * caracteres; fuera de rango se marca el campo y no se llama a la fachada.
 *
 * <p>Casos de uso: CU-36
 */
class PresentadorPagoManualTest {

    /** Pantalla simulada. */
    private PantallaPagoManual pantalla;

    /** Fachada de grupos simulada. */
    private ServicioGruposFamiliares servicioGrupos;

    /** Presentador bajo prueba. */
    private PresentadorPagoManual presentador;

    /**
     * Arma el presentador con fachadas simuladas.
     *
     * <p>Casos de uso: CU-36
     */
    @BeforeEach
    void preparar() {
        pantalla = mock(PantallaPagoManual.class);
        servicioGrupos = mock(ServicioGruposFamiliares.class);
        when(servicioGrupos.buscarGrupos(any())).thenReturn(List.of());
        presentador = new PresentadorPagoManual(mock(ServicioPagos.class), servicioGrupos, mock(ServicioCuotas.class),
                mock(UsuarioActual.class));
        presentador.vincular(pantalla);
    }

    /**
     * Texto vacío, de un carácter o de más de 60: marca el campo y no busca.
     *
     * <p>Casos de uso: CU-36
     * @param texto texto inválido
     */
    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", " ", "a", " b ",
        "1234567890123456789012345678901234567890123456789012345678901"})
    void textoFueraDeRangoMarcaElCampo(String texto) {
        presentador.alBuscarGrupo(texto);
        verify(pantalla).marcarCampo("texto", "Ingrese entre 2 y 60 caracteres");
        verify(servicioGrupos, never()).buscarGrupos(any());
    }

    /**
     * Texto de 2 caracteres: busca y, sin resultados, informa «No hay coincidencias».
     *
     * <p>Casos de uso: CU-36
     */
    @Test
    void textoValidoBusca() {
        presentador.alBuscarGrupo("ab");
        verify(servicioGrupos).buscarGrupos(any());
        verify(pantalla, never()).marcarCampo(any(), any());
        verify(pantalla).mostrarMensaje("No hay coincidencias");
    }
}
