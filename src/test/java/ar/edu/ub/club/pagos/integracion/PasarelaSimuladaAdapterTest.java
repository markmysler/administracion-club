package ar.edu.ub.club.pagos.integracion;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import ar.edu.ub.club.compartido.dominio.Dinero;
import ar.edu.ub.club.compartido.dominio.Reloj;
import ar.edu.ub.club.compartido.excepciones.ErrorNegocio;
import ar.edu.ub.club.pagos.aplicacion.ServicioPagos;
import java.time.LocalDateTime;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;

/**
 * Pruebas de {@code PasarelaSimuladaAdapter} (P-27): una intención vencida se trata igual que una inexistente
 * ({@code obtenerIntencion} devuelve null y {@code resolverPago} no la resuelve ni notifica).
 *
 * <p>Casos de uso: CU-35
 */
class PasarelaSimuladaAdapterTest {

    /** Hora actual fija del reloj simulado. */
    private static final LocalDateTime AHORA = LocalDateTime.of(2026, 10, 15, 12, 0);

    /** Fachada de pagos simulada. */
    private ServicioPagos servicioPagos;

    /** Adaptador bajo prueba. */
    private PasarelaSimuladaAdapter adaptador;

    /**
     * Crea el adaptador con un reloj fijo.
     *
     * <p>Casos de uso: CU-35
     */
    @BeforeEach
    @SuppressWarnings("unchecked")
    void preparar() {
        Reloj reloj = mock(Reloj.class);
        when(reloj.ahora()).thenReturn(AHORA);
        servicioPagos = mock(ServicioPagos.class);
        ObjectProvider<ServicioPagos> proveedor = mock(ObjectProvider.class);
        when(proveedor.getObject()).thenReturn(servicioPagos);
        adaptador = new PasarelaSimuladaAdapter("http://localhost:8080/", proveedor, reloj);
    }

    /**
     * Crea una intención con el vencimiento indicado y devuelve su idPreferencia.
     *
     * <p>Casos de uso: CU-35
     * @param vencimiento vencimiento de la intención
     * @return idPreferencia
     */
    private String crear(LocalDateTime vencimiento) {
        IntencionPago intencion = adaptador.crearIntencionPago(new SolicitudPagoOnline(UUID.randomUUID(),
                "Cuota 2026-10", Dinero.de("1000"), "http://localhost:8080/pagos/retorno", null, vencimiento));
        return intencion.getIdPreferencia();
    }

    /**
     * Una intención vigente se devuelve y se puede resolver.
     *
     * <p>Casos de uso: CU-35
     */
    @Test
    void intencionVigenteSeOfrece() {
        String id = crear(AHORA.plusHours(1));
        assertNotNull(adaptador.obtenerIntencion(id));
        assertEquals("http://localhost:8080/pagos/retorno", adaptador.resolverPago(id, true));
    }

    /**
     * Una intención vencida no se ofrece y no se puede resolver.
     *
     * <p>Casos de uso: CU-35
     */
    @Test
    void intencionVencidaSeTrataComoInexistente() {
        String id = crear(AHORA.minusMinutes(1));
        assertNull(adaptador.obtenerIntencion(id));
        ErrorNegocio error = assertThrows(ErrorNegocio.class, () -> adaptador.resolverPago(id, true));
        assertEquals("La intención de pago no existe o venció", error.getMensaje());
        verifyNoInteractions(servicioPagos);
    }

    /**
     * Una intención desconocida devuelve null.
     *
     * <p>Casos de uso: CU-35
     */
    @Test
    void intencionInexistenteDevuelveNulo() {
        assertNull(adaptador.obtenerIntencion("PREF-SIM-desconocida"));
        assertNull(adaptador.obtenerIntencion(null));
    }
}
