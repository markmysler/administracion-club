package ar.edu.ub.club.recursos.aplicacion;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import ar.edu.ub.club.accesos.aplicacion.UsuarioActual;
import ar.edu.ub.club.auditoria.aplicacion.ServicioAuditoria;
import ar.edu.ub.club.compartido.dominio.ConsultaReservasFuturas;
import ar.edu.ub.club.compartido.dominio.Reloj;
import ar.edu.ub.club.compartido.excepciones.ErrorNegocio;
import ar.edu.ub.club.compartido.persistencia.FachadaPersistencia;
import ar.edu.ub.club.compartido.seguridad.ControlAcceso;
import ar.edu.ub.club.recursos.dominio.Deporte;
import ar.edu.ub.club.recursos.dominio.DeporteDesactivadoEvento;
import java.time.LocalDateTime;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.context.ApplicationEventPublisher;

/**
 * Pruebas de {@code ServicioRecursos} con colaboradores dobles de Mockito: la fachada valida el nombre y la
 * descripción del deporte antes de buscar nombres repetidos (CU-18, CU-19) y fecha las bajas con el {@code Reloj}
 * inyectado (CU-20).
 *
 * <p>Casos de uso: CU-18, CU-19, CU-20
 */
class ServicioRecursosTest {

    /** Momento actual del club en las pruebas. */
    private static final LocalDateTime AHORA = LocalDateTime.of(2026, 11, 20, 18, 30);

    /** Persistencia simulada. */
    private FachadaPersistencia persistencia;

    /** Publicador de eventos simulado. */
    private ApplicationEventPublisher publicador;

    /** Fachada bajo prueba. */
    private ServicioRecursos servicio;

    /**
     * Arma la fachada con colaboradores simulados y un reloj fijo.
     *
     * <p>Casos de uso: CU-18, CU-19, CU-20
     */
    @BeforeEach
    void preparar() {
        persistencia = mock(FachadaPersistencia.class);
        publicador = mock(ApplicationEventPublisher.class);
        Reloj reloj = mock(Reloj.class);
        when(reloj.ahora()).thenReturn(AHORA);
        servicio = new ServicioRecursos(persistencia, mock(ConsultaReservasFuturas.class), publicador,
                mock(ServicioAuditoria.class), mock(ControlAcceso.class), mock(UsuarioActual.class), reloj);
    }

    /**
     * Arma los datos de un deporte.
     *
     * <p>Casos de uso: CU-18, CU-19
     * @param nombre nombre
     * @param descripcion descripción
     * @return datos
     */
    private static DatosDeporte datos(String nombre, String descripcion) {
        DatosDeporte datos = new DatosDeporte();
        datos.setNombre(nombre);
        datos.setDescripcion(descripcion);
        return datos;
    }

    /**
     * El alta rechaza el nombre vacío o de más de 40 caracteres y la descripción de más de 200 con el campo
     * correspondiente, sin consultar la persistencia.
     *
     * <p>Casos de uso: CU-18
     */
    @Test
    void registrarDeporteValidaNombreYDescripcion() {
        ErrorNegocio sinNombre = assertThrows(ErrorNegocio.class,
                () -> servicio.registrarDeporte(datos("  ", null)));
        ErrorNegocio largo = assertThrows(ErrorNegocio.class,
                () -> servicio.registrarDeporte(datos("x".repeat(41), null)));
        ErrorNegocio descripcion = assertThrows(ErrorNegocio.class,
                () -> servicio.registrarDeporte(datos("Tenis", "x".repeat(201))));

        assertEquals("nombre", sinNombre.getCampo());
        assertEquals("Ingrese un nombre de hasta 40 caracteres.", sinNombre.getMensaje());
        assertEquals("nombre", largo.getCampo());
        assertEquals("descripcion", descripcion.getCampo());
        assertEquals("La descripción admite hasta 200 caracteres.", descripcion.getMensaje());
        verify(persistencia, never()).contar(any());
    }

    /**
     * La modificación aplica la misma validación antes de buscar nombres repetidos.
     *
     * <p>Casos de uso: CU-19
     */
    @Test
    void modificarDeporteValidaNombre() {
        ErrorNegocio error = assertThrows(ErrorNegocio.class,
                () -> servicio.modificarDeporte(3L, datos(null, null)));

        assertEquals("nombre", error.getCampo());
        verify(persistencia, never()).contar(any());
    }

    /**
     * La baja confirmada publica el evento con el momento del {@code Reloj} inyectado.
     *
     * <p>Casos de uso: CU-20
     */
    @Test
    void bajaDeDeporteUsaElReloj() {
        when(persistencia.get(eq(3L), eq(Deporte.class))).thenReturn(new Deporte("Tenis", null));

        servicio.desactivarDeporte(3L, true);

        ArgumentCaptor<DeporteDesactivadoEvento> evento = ArgumentCaptor.forClass(DeporteDesactivadoEvento.class);
        verify(publicador).publishEvent(evento.capture());
        assertEquals(AHORA, evento.getValue().getFechaHora());
    }
}
