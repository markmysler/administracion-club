package ar.edu.ub.club.grupos.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import ar.edu.ub.club.compartido.excepciones.ErrorNegocio;
import ar.edu.ub.club.grupos.aplicacion.DetalleGrupo;
import ar.edu.ub.club.grupos.aplicacion.ResumenGrupo;
import ar.edu.ub.club.grupos.aplicacion.ServicioGruposFamiliares;
import ar.edu.ub.club.grupos.dominio.GrupoFamiliar;
import ar.edu.ub.club.socios.aplicacion.ServicioSocios;
import ar.edu.ub.club.socios.ui.FilaSocio;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * Prueba de P-11 y P-12 sin Vaadin: reglas de acciones por fila de {@code FichaGrupo}, presentador de P-11
 * (búsqueda con un único resultado y recarga tras un error) y validación del texto de búsqueda de P-12.
 *
 * <p>Casos de uso: CU-07, CU-08, CU-09, CU-10
 */
class PresentadorGrupoFamiliarTest {

    /**
     * Pantalla falsa de P-11 que registra los grupos mostrados.
     *
     * <p>Casos de uso: CU-08, CU-09, CU-10
     */
    private static final class PantallaFalsa implements PantallaGrupoFamiliar {

        /** Detalles mostrados. */
        private final List<FichaGrupo> fichas = new ArrayList<>();

        /** Errores mostrados. */
        private final List<String> errores = new ArrayList<>();

        /** Rutas de navegación pedidas. */
        private final List<String> rutas = new ArrayList<>();

        /**
         * Ignora la lista de grupos.
         *
         * <p>Casos de uso: CU-10
         * @param filas filas
         */
        @Override
        public void mostrarGrupos(List<FilaGrupo> filas) {
        }

        /**
         * Registra el detalle.
         *
         * <p>Casos de uso: CU-08, CU-09, CU-10
         * @param ficha detalle
         */
        @Override
        public void mostrarGrupo(FichaGrupo ficha) {
            fichas.add(ficha);
        }

        /**
         * Ignora los socios.
         *
         * <p>Casos de uso: CU-07
         * @param filas filas
         */
        @Override
        public void mostrarSocios(List<FilaSocio> filas) {
        }

        /**
         * Ignora la apertura de P-12.
         *
         * <p>Casos de uso: CU-07
         * @param idSocio socio
         * @param nombre nombre
         * @param dni documento
         * @param idGrupoActual grupo actual
         * @param grupoActual texto del grupo actual
         * @param idGrupoDestino destino
         */
        @Override
        public void abrirAsociacion(Long idSocio, String nombre, String dni, Long idGrupoActual, String grupoActual,
                Long idGrupoDestino) {
        }

        /**
         * Registra un error.
         *
         * <p>Casos de uso: CU-08, CU-09
         * @param mensaje mensaje
         */
        @Override
        public void mostrarError(String mensaje) {
            errores.add(mensaje);
        }

        /**
         * Ignora los mensajes.
         *
         * <p>Casos de uso: CU-10
         * @param mensaje mensaje
         */
        @Override
        public void mostrarMensaje(String mensaje) {
        }

        /**
         * Registra un error de campo como error.
         *
         * <p>Casos de uso: CU-08, CU-09
         * @param campo campo
         * @param mensaje mensaje
         */
        @Override
        public void marcarCampo(String campo, String mensaje) {
            errores.add(mensaje);
        }

        /**
         * Registra la ruta de navegación.
         *
         * <p>Casos de uso: CU-10
         * @param ruta ruta
         */
        @Override
        public void navegarA(String ruta) {
            rutas.add(ruta);
        }
    }

    /**
     * Pantalla falsa de P-12 que registra los campos marcados.
     *
     * <p>Casos de uso: CU-07
     */
    private static final class PantallaAsociarFalsa implements PantallaAsociarSocio {

        /** Campos marcados. */
        private final List<String> campos = new ArrayList<>();

        /**
         * Ignora el socio.
         *
         * <p>Casos de uso: CU-07
         * @param nombre nombre
         * @param dni documento
         * @param grupoActual grupo actual
         */
        @Override
        public void mostrarSocio(String nombre, String dni, String grupoActual) {
        }

        /**
         * Ignora los grupos.
         *
         * <p>Casos de uso: CU-07
         * @param filas filas
         */
        @Override
        public void mostrarGrupos(List<FilaGrupo> filas) {
        }

        /**
         * Ignora la preselección.
         *
         * <p>Casos de uso: CU-07
         * @param idGrupoDestino destino
         */
        @Override
        public void preseleccionar(Long idGrupoDestino) {
        }

        /**
         * Ignora el cierre.
         *
         * <p>Casos de uso: CU-07
         */
        @Override
        public void cerrarConExito() {
        }

        /**
         * Ignora los errores.
         *
         * <p>Casos de uso: CU-07
         * @param mensaje mensaje
         */
        @Override
        public void mostrarError(String mensaje) {
        }

        /**
         * Ignora los mensajes.
         *
         * <p>Casos de uso: CU-07
         * @param mensaje mensaje
         */
        @Override
        public void mostrarMensaje(String mensaje) {
        }

        /**
         * Registra el campo marcado.
         *
         * <p>Casos de uso: CU-07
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
         * <p>Casos de uso: CU-07
         * @param ruta ruta
         */
        @Override
        public void navegarA(String ruta) {
        }
    }

    /**
     * Crea un integrante de la grilla.
     *
     * <p>Casos de uso: CU-08, CU-09
     * @param id socio
     * @param estado estado de la cuenta
     * @param titular si es el titular
     * @return fila
     */
    private static FilaIntegrante integrante(Long id, String estado, boolean titular) {
        return new FilaIntegrante(id, "3000000" + id, "Gómez", "Socio " + id, "Activo", null, estado, titular);
    }

    /**
     * Detalle del grupo 7 vigente y sin integrantes (doble de Mockito del grupo).
     *
     * <p>Casos de uso: CU-10
     * @return detalle
     */
    private static DetalleGrupo detalleVacio() {
        GrupoFamiliar grupo = mock(GrupoFamiliar.class);
        when(grupo.getId()).thenReturn(7L);
        when(grupo.getVigente()).thenReturn(true);
        when(grupo.getIntegrantes()).thenReturn(List.of());
        return new DetalleGrupo(grupo, null);
    }

    /**
     * «Designar titular» solo en integrantes activos no titulares y «Quitar» solo en no titulares de un grupo con
     * más de un integrante; un grupo no vigente no ofrece acciones (07A P-11).
     *
     * <p>Casos de uso: CU-08, CU-09, CU-10
     */
    @Test
    void reglasDeAccionesPorFila() {
        FilaIntegrante titular = integrante(1L, "ACTIVA", true);
        FilaIntegrante activo = integrante(2L, "ACTIVA", false);
        FilaIntegrante inactivo = integrante(3L, "INACTIVA", false);
        FichaGrupo vigente = new FichaGrupo(7L, LocalDate.of(2026, 1, 1), true, "Gómez, Socio 1", null,
                List.of(titular, activo, inactivo));
        assertFalse(vigente.admiteDesignarTitular(titular));
        assertTrue(vigente.admiteDesignarTitular(activo));
        assertFalse(vigente.admiteDesignarTitular(inactivo));
        assertFalse(vigente.admiteQuitar(titular));
        assertTrue(vigente.admiteQuitar(activo));

        FichaGrupo unipersonal = new FichaGrupo(8L, LocalDate.of(2026, 1, 1), true, "Gómez, Socio 2", null,
                List.of(integrante(2L, "ACTIVA", false)));
        assertFalse(unipersonal.admiteQuitar(unipersonal.integrantes().get(0)));

        FichaGrupo noVigente = new FichaGrupo(9L, LocalDate.of(2026, 1, 1), false, "Gómez, Socio 1", null,
                List.of(titular, activo));
        assertFalse(noVigente.admiteDesignarTitular(activo));
        assertFalse(noVigente.admiteQuitar(activo));
    }

    /**
     * Con un único resultado la búsqueda abre su detalle.
     *
     * <p>Casos de uso: CU-10
     */
    @Test
    void unResultadoAbreElDetalle() {
        ServicioGruposFamiliares servicio = mock(ServicioGruposFamiliares.class);
        when(servicio.buscarGrupos(any())).thenReturn(List.of(new ResumenGrupo(7L, "Gómez, Ana", "30111222", 2, true)));
        DetalleGrupo detalle = detalleVacio();
        when(servicio.consultarGrupo(7L)).thenReturn(detalle);
        PresentadorGrupoFamiliar presentador = new PresentadorGrupoFamiliar(servicio, mock(ServicioSocios.class));
        PantallaFalsa pantalla = new PantallaFalsa();
        presentador.vincular(pantalla);

        presentador.alBuscarGrupo("Gómez");
        verify(servicio).consultarGrupo(7L);
        assertEquals(7L, pantalla.fichas.get(0).id());
    }

    /**
     * La búsqueda de grupos exige de 2 a 60 caracteres y no llama a la fachada si no se cumple (MODELO §12.4,
     * punto 2).
     *
     * <p>Casos de uso: CU-10
     */
    @Test
    void busquedaDeGruposExigeDeDosASesentaCaracteres() {
        ServicioGruposFamiliares servicio = mock(ServicioGruposFamiliares.class);
        PresentadorGrupoFamiliar presentador = new PresentadorGrupoFamiliar(servicio, mock(ServicioSocios.class));
        PantallaFalsa pantalla = new PantallaFalsa();
        presentador.vincular(pantalla);

        presentador.alBuscarGrupo(" G ");
        presentador.alBuscarGrupo("x".repeat(61));

        verify(servicio, never()).buscarGrupos(any());
        assertEquals(List.of(PresentadorAsociarSocio.MENSAJE_TEXTO, PresentadorAsociarSocio.MENSAJE_TEXTO),
                pantalla.errores);
    }

    /**
     * «Ver ficha» de un integrante navega a su ficha P-08 sin llamar a las fachadas (CU-10 pasos 7 y 8).
     *
     * <p>Casos de uso: CU-04, CU-10
     */
    @Test
    void verFichaNavegaALaFichaDelIntegrante() {
        ServicioGruposFamiliares servicio = mock(ServicioGruposFamiliares.class);
        PresentadorGrupoFamiliar presentador = new PresentadorGrupoFamiliar(servicio, mock(ServicioSocios.class));
        PantallaFalsa pantalla = new PantallaFalsa();
        presentador.vincular(pantalla);

        presentador.alVerFicha(12L);
        assertEquals(List.of("socios/ficha/12"), pantalla.rutas);
        verify(servicio, never()).consultarGrupo(any());
    }

    /**
     * Con varios resultados no abre ningún detalle.
     *
     * <p>Casos de uso: CU-10
     */
    @Test
    void variosResultadosSoloSeListan() {
        ServicioGruposFamiliares servicio = mock(ServicioGruposFamiliares.class);
        when(servicio.buscarGrupos(any())).thenReturn(List.of(new ResumenGrupo(7L, "Gómez, Ana", "30111222", 2, true),
                new ResumenGrupo(8L, "Gómez, Beto", "30111333", 1, true)));
        PresentadorGrupoFamiliar presentador = new PresentadorGrupoFamiliar(servicio, mock(ServicioSocios.class));
        presentador.vincular(new PantallaFalsa());

        presentador.alBuscarGrupo("Gómez");
        verify(servicio, never()).consultarGrupo(any());
    }

    /**
     * Si la fachada rechaza quitar o cambiar el titular, muestra el motivo y recarga el grupo.
     *
     * <p>Casos de uso: CU-08, CU-09
     */
    @Test
    void errorAlQuitarOCambiarTitularRecargaElGrupo() {
        ServicioGruposFamiliares servicio = mock(ServicioGruposFamiliares.class);
        DetalleGrupo detalle = detalleVacio();
        when(servicio.consultarGrupo(7L)).thenReturn(detalle);
        when(servicio.quitarSocio(7L, 2L)).thenThrow(new ErrorNegocio("El socio no pertenece a este grupo familiar."));
        when(servicio.cambiarTitular(7L, 3L)).thenThrow(new ErrorNegocio("El integrante elegido no puede ser titular."));
        PresentadorGrupoFamiliar presentador = new PresentadorGrupoFamiliar(servicio, mock(ServicioSocios.class));
        PantallaFalsa pantalla = new PantallaFalsa();
        presentador.vincular(pantalla);
        presentador.cargar(7L);

        presentador.alQuitar(2L);
        presentador.alCambiarTitular(3L);
        verify(servicio, times(3)).consultarGrupo(7L);
        assertEquals(2, pantalla.errores.size());
        assertEquals(3, pantalla.fichas.size());
    }

    /**
     * El texto de búsqueda de P-12 debe tener de 2 a 60 caracteres; si no, marca el campo sin llamar a la fachada.
     *
     * <p>Casos de uso: CU-07
     */
    @Test
    void textoDeBusquedaDeDosASesentaCaracteres() {
        ServicioGruposFamiliares servicio = mock(ServicioGruposFamiliares.class);
        when(servicio.buscarGrupos(any())).thenReturn(List.of());
        PresentadorAsociarSocio presentador = new PresentadorAsociarSocio(servicio);
        PantallaAsociarFalsa pantalla = new PantallaAsociarFalsa();
        presentador.vincular(pantalla);

        presentador.alBuscar(" a ");
        presentador.alBuscar(null);
        presentador.alBuscar("x".repeat(61));
        verify(servicio, never()).buscarGrupos(any());
        assertEquals(List.of("texto", "texto", "texto"), pantalla.campos);

        presentador.alBuscar("Gó");
        verify(servicio).buscarGrupos(any());
    }
}
