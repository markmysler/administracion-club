package ar.edu.ub.club.compartido.ui;

import com.vaadin.flow.component.timepicker.TimePicker;
import java.util.Locale;

/**
 * Componente común: selector de hora en formato de 24 horas HH:MM. Todas las pantallas que piden una hora usan
 * este selector en lugar de {@code TimePicker}.
 *
 * <p>El {@code TimePicker} de Vaadin formatea e interpreta la hora en el navegador según la configuración regional
 * del componente. Con es-AR el navegador usa 12 horas con «a. m.»/«p. m.», que el selector no interpreta (22:00 se
 * mostraba como 10:00 y se guardaba así). Este selector fija una configuración regional en español con reloj de 24
 * horas ({@link #CONFIGURACION_24_HORAS}) y no depende de la de la sesión.
 *
 * <p>Casos de uso: CU-24
 */
public class SelectorHora extends TimePicker {

    /** Configuración regional en español con reloj de 24 horas (HH:MM) que usa el selector en el navegador. */
    public static final Locale CONFIGURACION_24_HORAS = Locale.forLanguageTag("es-ES");

    /**
     * Crea el selector con su rótulo y la configuración regional de 24 horas.
     *
     * <p>Casos de uso: CU-24
     * @param rotulo rótulo del campo
     */
    public SelectorHora(String rotulo) {
        super(rotulo);
        setLocale(CONFIGURACION_24_HORAS);
    }
}
