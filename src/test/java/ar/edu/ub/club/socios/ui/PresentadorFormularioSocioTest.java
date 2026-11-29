package ar.edu.ub.club.socios.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import ar.edu.ub.club.compartido.excepciones.ErrorNegocio;
import ar.edu.ub.club.compartido.ui.OpcionSeleccion;
import ar.edu.ub.club.socios.aplicacion.DatosSocio;
import ar.edu.ub.club.socios.aplicacion.ServicioSocios;
import ar.edu.ub.club.socios.dominio.CategoriaSocio;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * Prueba del presentador de P-07 con una {@code PantallaFormularioSocio} falsa y la fachada como doble de Mockito:
 * recarga de las categorías activas cuando la elegida fue desactivada (CU-02 FA5).
 *
 * <p>Casos de uso: CU-01, CU-02
 */
class PresentadorFormularioSocioTest {

    /**
     * Pantalla falsa que registra las opciones de categoría y los campos marcados.
     *
     * <p>Casos de uso: CU-01, CU-02
     */
    private static final class PantallaFalsa implements PantallaFormularioSocio {

        /** Listas de opciones recibidas, en orden. */
        private final List<List<OpcionSeleccion>> opciones = new ArrayList<>();

        /** Campos marcados. */
        private final List<String> campos = new ArrayList<>();

        /**
         * Registra las opciones.
         *
         * <p>Casos de uso: CU-01, CU-02
         * @param opciones opciones
         */
        @Override
        public void mostrarCategorias(List<OpcionSeleccion> opciones) {
            this.opciones.add(opciones);
        }

        /**
         * Ignora el formulario.
         *
         * <p>Casos de uso: CU-01, CU-02
         * @param datos datos
         * @param esAlta modo
         */
        @Override
        public void mostrarFormulario(DatosSocio datos, boolean esAlta) {
        }

        /**
         * Ignora los errores.
         *
         * <p>Casos de uso: CU-01, CU-02
         * @param mensaje mensaje
         */
        @Override
        public void mostrarError(String mensaje) {
        }

        /**
         * Ignora los mensajes.
         *
         * <p>Casos de uso: CU-01, CU-02
         * @param mensaje mensaje
         */
        @Override
        public void mostrarMensaje(String mensaje) {
        }

        /**
         * Registra el campo marcado.
         *
         * <p>Casos de uso: CU-01, CU-02
         * @param campo campo
         * @param mensaje mensaje
         */
        @Override
        public void marcarCampo(String campo, String mensaje) {
            campos.add(campo);
        }

        /**
         * Ignora la navegación.
         *
         * <p>Casos de uso: CU-01, CU-02
         * @param ruta ruta
         */
        @Override
        public void navegarA(String ruta) {
        }
    }

    /**
     * Crea una categoría falsa.
     *
     * <p>Casos de uso: CU-01, CU-02
     * @param id identificador
     * @param nombre nombre
     * @return categoría (doble de Mockito)
     */
    private static CategoriaSocio categoria(Long id, String nombre) {
        CategoriaSocio c = mock(CategoriaSocio.class);
        when(c.getId()).thenReturn(id);
        when(c.getNombre()).thenReturn(nombre);
        return c;
    }

    /**
     * Si la categoría elegida ya no está disponible, marca el campo y vuelve a cargar las categorías activas.
     *
     * <p>Casos de uso: CU-01, CU-02
     */
    @Test
    void categoriaNoDisponibleRecargaLasActivas() {
        ServicioSocios servicio = mock(ServicioSocios.class);
        CategoriaSocio activo = categoria(1L, "Activo");
        CategoriaSocio cadete = categoria(2L, "Cadete");
        when(servicio.listarCategoriasActivas()).thenReturn(List.of(activo, cadete), List.of(activo));
        when(servicio.registrarSocio(any()))
                .thenThrow(new ErrorNegocio("idCategoria", "La categoría no está disponible."));
        PresentadorFormularioSocio presentador = new PresentadorFormularioSocio(servicio);
        PantallaFalsa pantalla = new PantallaFalsa();
        presentador.vincular(pantalla);
        presentador.cargar(null);

        presentador.alGuardar(new DatosSocio());
        assertEquals(List.of("idCategoria"), pantalla.campos);
        verify(servicio, times(2)).listarCategoriasActivas();
        assertEquals(List.of(new OpcionSeleccion(1L, "Activo")), pantalla.opciones.get(1));
    }

    /**
     * Un error en otro campo no recarga las categorías.
     *
     * <p>Casos de uso: CU-01
     */
    @Test
    void otroErrorNoRecargaLasCategorias() {
        ServicioSocios servicio = mock(ServicioSocios.class);
        CategoriaSocio activo = categoria(1L, "Activo");
        when(servicio.listarCategoriasActivas()).thenReturn(List.of(activo));
        when(servicio.registrarSocio(any())).thenThrow(new ErrorNegocio("dni", "El DNI ya pertenece a un socio."));
        PresentadorFormularioSocio presentador = new PresentadorFormularioSocio(servicio);
        PantallaFalsa pantalla = new PantallaFalsa();
        presentador.vincular(pantalla);
        presentador.cargar(null);

        presentador.alGuardar(new DatosSocio());
        verify(servicio, times(1)).listarCategoriasActivas();
    }
}
