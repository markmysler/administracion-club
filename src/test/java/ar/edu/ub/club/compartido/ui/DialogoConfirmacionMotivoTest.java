package ar.edu.ub.club.compartido.ui;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * Prueba del largo del motivo obligatorio de {@code DialogoConfirmacion} (MODELO §12.4, punto 11): de 3 a 200
 * caracteres sin contar los espacios de los extremos.
 *
 * <p>Casos de uso: CU-33
 */
class DialogoConfirmacionMotivoTest {

    /**
     * Rechaza motivos de menos de 3 o más de 200 caracteres y acepta los límites.
     *
     * <p>Casos de uso: CU-33
     */
    @Test
    void largoDelMotivo() {
        assertFalse(DialogoConfirmacion.largoValido(null));
        assertFalse(DialogoConfirmacion.largoValido("  ab  "));
        assertTrue(DialogoConfirmacion.largoValido(" abc "));
        assertTrue(DialogoConfirmacion.largoValido("x".repeat(200)));
        assertFalse(DialogoConfirmacion.largoValido("x".repeat(201)));
    }
}
