package ar.edu.ub.club.compartido.ui;

import static org.junit.jupiter.api.Assertions.assertTrue;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.html.Paragraph;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * Prueba de {@code DialogoBase} (P-39): la zona de mensajes {@code MensajeEstado} (región {@code aria-live}) forma
 * parte del diálogo y queda antes del contenido de la subclase.
 *
 * <p>Casos de uso: CU-03, CU-07, CU-27, CU-28
 */
class DialogoBaseTest {

    /**
     * Diálogo mínimo de prueba que agrega un párrafo, como hacen P-09, P-12 y P-20.
     *
     * <p>Casos de uso: CU-03, CU-07, CU-27, CU-28
     */
    private static final class DialogoDePrueba extends DialogoBase {

        /**
         * Agrega el contenido propio del diálogo.
         *
         * <p>Casos de uso: CU-03, CU-07, CU-27, CU-28
         */
        DialogoDePrueba() {
            getContent().add(new Paragraph("Contenido"));
        }

        /**
         * Hijos del {@code Dialog} de Vaadin.
         *
         * <p>Casos de uso: CU-03, CU-07, CU-27, CU-28
         * @return componentes del diálogo, en orden
         */
        List<Component> hijos() {
            return getContent().getChildren().toList();
        }
    }

    /**
     * El primer hijo del diálogo es su {@code MensajeEstado}.
     *
     * <p>Casos de uso: CU-03, CU-07, CU-27, CU-28
     */
    @Test
    void elMensajeEstadoEstaDentroDelDialogo() {
        List<Component> hijos = new DialogoDePrueba().hijos();
        assertTrue(hijos.get(0) instanceof MensajeEstado);
        assertTrue(hijos.get(1) instanceof Paragraph);
    }
}
