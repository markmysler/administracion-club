package ar.edu.ub.club.compartido.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.FormatStyle;
import org.junit.jupiter.api.Test;

/**
 * Prueba de {@code SelectorHora}: el selector usa una configuración regional con reloj de 24 horas, de modo que
 * 22:00 se muestra y se guarda como 22:00 (CU-24, versión 7.0).
 *
 * <p>Casos de uso: CU-24
 */
class SelectorHoraTest {

    /**
     * El selector fija la configuración regional de 24 horas aunque la sesión use es-AR, conserva su rótulo y su
     * valor de la tarde.
     *
     * <p>Casos de uso: CU-24
     */
    @Test
    void usaConfiguracionRegionalDeVeinticuatroHoras() {
        SelectorHora cierre = new SelectorHora("Cierre");
        cierre.setValue(LocalTime.of(22, 0));
        assertEquals(SelectorHora.CONFIGURACION_24_HORAS, cierre.getLocale());
        assertEquals("Cierre", cierre.getLabel());
        assertEquals(LocalTime.of(22, 0), cierre.getValue());
    }

    /**
     * La configuración regional elegida formatea las horas en 24 horas, sin «a. m.»/«p. m.».
     *
     * <p>Casos de uso: CU-24
     */
    @Test
    void laConfiguracionElegidaNoUsaAmPm() {
        String texto = DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT)
                .withLocale(SelectorHora.CONFIGURACION_24_HORAS).format(LocalTime.of(22, 0));
        assertEquals("22:00", texto);
    }
}
