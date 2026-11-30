package ar.edu.ub.club.compartido.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.vaadin.flow.router.Location;
import com.vaadin.flow.router.QueryParameters;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * Prueba de la navegación con parámetros de consulta (versión 7.0). {@code UI.navigate(String)} de Vaadin 24 arma
 * {@code new Location(ruta, QueryParameters.empty())}: la consulta queda dentro del camino y se pierde, así que
 * P-25 → P-28 ({@code pagos?periodo=…}) no filtraba. {@code VistaBase.destino} separa camino y consulta.
 *
 * <p>Casos de uso: CU-05, CU-37
 */
class NavegacionConConsultaTest {

    /**
     * Lo que hacía antes {@code UI.navigate(String)}: el camino incluye «?periodo=…» y no hay parámetros.
     *
     * <p>Casos de uso: CU-05, CU-37
     */
    @Test
    void vaadinNoInterpretaLaConsultaDentroDelCamino() {
        Location comoAntes = new Location("pagos?periodo=2026-10", QueryParameters.empty());
        assertTrue(comoAntes.getQueryParameters().getParameters().isEmpty());
        assertTrue(comoAntes.getPath().contains("periodo"));
    }

    /**
     * {@code destino} separa el camino {@code pagos} y el parámetro {@code periodo}.
     *
     * <p>Casos de uso: CU-05, CU-37
     */
    @Test
    void destinoSeparaCaminoYConsulta() {
        Location destino = VistaBase.destino("pagos?periodo=2026-10");
        assertEquals("pagos", destino.getPath());
        assertEquals(List.of("2026-10"), destino.getQueryParameters().getParameters().get("periodo"));
    }

    /**
     * Una ruta sin consulta queda igual y sin parámetros.
     *
     * <p>Casos de uso: todos
     */
    @Test
    void destinoSinConsulta() {
        Location destino = VistaBase.destino("socios/ficha/5");
        assertEquals("socios/ficha/5", destino.getPath());
        assertTrue(destino.getQueryParameters().getParameters().isEmpty());
    }
}
