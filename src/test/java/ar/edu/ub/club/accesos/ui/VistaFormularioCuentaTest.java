package ar.edu.ub.club.accesos.ui;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.vaadin.flow.data.binder.Validator;
import org.junit.jupiter.api.Test;

/**
 * Prueba del validador del nombre de usuario de P-14 en modo modificación (P-29): el usuario precargado no se
 * vuelve a revisar y uno nuevo debe cumplir el formato del alta.
 *
 * <p>Casos de uso: CU-15
 */
class VistaFormularioCuentaTest {

    /**
     * El usuario que no cambia se acepta aunque no cumpla el formato; uno nuevo con un carácter no permitido se
     * rechaza y uno nuevo válido se acepta.
     *
     * <p>Casos de uso: CU-15
     */
    @Test
    void elFormatoSeExigeSoloSiCambiaElUsuario() {
        Validator<String> validador = VistaFormularioCuenta.formatoSiCambia("cuenta_vieja");
        assertFalse(validador.apply("cuenta_vieja", null).isError());
        assertTrue(validador.apply("cuenta_nueva", null).isError());
        assertFalse(validador.apply("cuenta.nueva", null).isError());
    }
}
