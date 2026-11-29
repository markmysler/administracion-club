package ar.edu.ub.club.socios.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import ar.edu.ub.club.accesos.aplicacion.UsuarioActual;
import ar.edu.ub.club.accesos.dominio.EstadoCuenta;
import ar.edu.ub.club.accesos.dominio.Usuario;
import ar.edu.ub.club.compartido.dominio.Dinero;
import ar.edu.ub.club.compartido.ui.OpcionSeleccion;
import ar.edu.ub.club.grupos.dominio.GrupoFamiliar;
import ar.edu.ub.club.pagos.aplicacion.FiltroPagos;
import ar.edu.ub.club.pagos.aplicacion.ServicioPagos;
import ar.edu.ub.club.pagos.dominio.Pago;
import ar.edu.ub.club.socios.aplicacion.FichaSocio;
import ar.edu.ub.club.socios.aplicacion.ServicioSocios;
import ar.edu.ub.club.socios.dominio.CategoriaSocio;
import ar.edu.ub.club.socios.dominio.Socio;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

/**
 * Prueba del presentador de P-08 con una {@code PantallaFichaSocio} falsa y las fachadas como dobles de Mockito:
 * la ficha muestra los pagos del grupo (CU-04 paso 8, RF-04).
 *
 * <p>Casos de uso: CU-04
 */
class PresentadorFichaSocioTest {

    /**
     * Pantalla falsa que registra las fichas mostradas.
     *
     * <p>Casos de uso: CU-04
     */
    private static final class PantallaFalsa implements PantallaFichaSocio {

        /** Fichas mostradas. */
        private final List<DetalleSocio> fichas = new ArrayList<>();

        /**
         * Registra la ficha.
         *
         * <p>Casos de uso: CU-04
         * @param detalle ficha
         */
        @Override
        public void mostrarFicha(DetalleSocio detalle) {
            fichas.add(detalle);
        }

        /**
         * Ignora la apertura de P-09.
         *
         * <p>Casos de uso: CU-03
         * @param idSocio socio
         * @param nombre nombre
         * @param dni documento
         * @param candidatosTitular candidatos
         */
        @Override
        public void abrirDesactivacion(Long idSocio, String nombre, String dni, List<OpcionSeleccion> candidatosTitular) {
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
         * Ignora los errores.
         *
         * <p>Casos de uso: CU-04
         * @param mensaje mensaje
         */
        @Override
        public void mostrarError(String mensaje) {
        }

        /**
         * Ignora los mensajes.
         *
         * <p>Casos de uso: CU-04
         * @param mensaje mensaje
         */
        @Override
        public void mostrarMensaje(String mensaje) {
        }

        /**
         * Ignora los campos marcados.
         *
         * <p>Casos de uso: CU-04
         * @param campo campo
         * @param mensaje mensaje
         */
        @Override
        public void marcarCampo(String campo, String mensaje) {
        }

        /**
         * Ignora la navegación.
         *
         * <p>Casos de uso: CU-04
         * @param ruta ruta
         */
        @Override
        public void navegarA(String ruta) {
        }
    }

    /**
     * Ficha del socio 5, activo, del grupo 7 sin integrantes, cuotas ni reservas (dobles de Mockito).
     *
     * <p>Casos de uso: CU-04
     * @return ficha
     */
    private static FichaSocio ficha() {
        Socio socio = mock(Socio.class);
        CategoriaSocio categoria = mock(CategoriaSocio.class);
        when(categoria.getNombre()).thenReturn("Activo");
        when(socio.getId()).thenReturn(5L);
        when(socio.getCategoria()).thenReturn(categoria);
        when(socio.getEstado()).thenReturn(EstadoCuenta.ACTIVA);
        GrupoFamiliar grupo = mock(GrupoFamiliar.class);
        when(grupo.getId()).thenReturn(7L);
        when(grupo.getIntegrantes()).thenReturn(List.of());
        when(grupo.saldoAFavor()).thenReturn(Dinero.cero());
        return new FichaSocio(socio, grupo, List.of(), List.of());
    }

    /**
     * La carga pide a {@code ServicioPagos.consultarPagos} los pagos del grupo de la ficha (filtro solo por grupo)
     * con la cuenta de la sesión y los muestra en la ficha.
     *
     * <p>Casos de uso: CU-04
     */
    @Test
    void laFichaMuestraLosPagosDelGrupo() {
        ServicioSocios servicioSocios = mock(ServicioSocios.class);
        ServicioPagos servicioPagos = mock(ServicioPagos.class);
        UsuarioActual usuarioActual = mock(UsuarioActual.class);
        Usuario admin = mock(Usuario.class);
        when(usuarioActual.obtener()).thenReturn(admin);
        FichaSocio ficha = ficha();
        when(servicioSocios.consultarSocio(5L)).thenReturn(ficha);
        Pago pago = mock(Pago.class);
        when(pago.getId()).thenReturn(40L);
        when(pago.getFecha()).thenReturn(LocalDateTime.of(2026, 10, 5, 10, 30));
        when(pago.origen()).thenReturn("Manual");
        when(servicioPagos.consultarPagos(eq(admin), any())).thenReturn(List.of(pago));
        PresentadorFichaSocio presentador = new PresentadorFichaSocio(servicioSocios, servicioPagos, usuarioActual);
        PantallaFalsa pantalla = new PantallaFalsa();
        presentador.vincular(pantalla);

        presentador.cargar(5L);

        ArgumentCaptor<FiltroPagos> filtro = ArgumentCaptor.forClass(FiltroPagos.class);
        verify(servicioPagos).consultarPagos(eq(admin), filtro.capture());
        assertEquals(7L, filtro.getValue().getIdGrupo());
        assertNull(filtro.getValue().getDesde());
        assertNull(filtro.getValue().getEstado());
        DetalleSocio detalle = pantalla.fichas.get(0);
        assertEquals(1, detalle.pagos().size());
        assertEquals(40L, detalle.pagos().get(0).id());
        assertEquals("Manual", detalle.pagos().get(0).origen());
    }

    /**
     * Sin pagos del grupo la ficha llega con la lista vacía (la vista muestra «Sin registros», CU-04 FA3).
     *
     * <p>Casos de uso: CU-04
     */
    @Test
    void sinPagosLaListaQuedaVacia() {
        ServicioSocios servicioSocios = mock(ServicioSocios.class);
        ServicioPagos servicioPagos = mock(ServicioPagos.class);
        FichaSocio ficha = ficha();
        when(servicioSocios.consultarSocio(5L)).thenReturn(ficha);
        when(servicioPagos.consultarPagos(any(), any())).thenReturn(List.of());
        PresentadorFichaSocio presentador = new PresentadorFichaSocio(servicioSocios, servicioPagos,
                mock(UsuarioActual.class));
        PantallaFalsa pantalla = new PantallaFalsa();
        presentador.vincular(pantalla);

        presentador.cargar(5L);
        assertTrue(pantalla.fichas.get(0).pagos().isEmpty());
    }
}
