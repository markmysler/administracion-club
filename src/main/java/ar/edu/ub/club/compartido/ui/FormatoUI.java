package ar.edu.ub.club.compartido.ui;

import ar.edu.ub.club.compartido.dominio.Dinero;
import ar.edu.ub.club.compartido.dominio.Formato;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Locale;

/**
 * Clase utilitaria final con métodos estáticos que formatean los tipos del dominio para mostrarlos en es-AR. Los
 * modelos de vista conservan los tipos del dominio; las vistas los formatean con esta clase. Delega en
 * {@code compartido.dominio.Formato}, que usan también las capas de aplicación y de dominio para sus mensajes (la
 * dependencia va de {@code ui} hacia {@code dominio}, nunca al revés).
 *
 * <p>Casos de uso: todos
 */
public final class FormatoUI {

    /** Configuración regional del club ({@code Formato.ES_AR}). */
    public static final Locale ES_AR = Formato.ES_AR;

    /**
     * No se instancia.
     *
     * <p>Casos de uso: todos
     */
    private FormatoUI() {
    }

    /**
     * Formato dd/mm/aaaa ({@code Formato.fecha}).
     *
     * <p>Casos de uso: todos
     * @param valor fecha (puede ser {@code null})
     * @return texto o vacío
     */
    public static String fecha(LocalDate valor) {
        return Formato.fecha(valor);
    }

    /**
     * Formato hh:mm ({@code Formato.hora}).
     *
     * <p>Casos de uso: todos
     * @param valor hora (puede ser {@code null})
     * @return texto o vacío
     */
    public static String hora(LocalTime valor) {
        return Formato.hora(valor);
    }

    /**
     * Formato dd/mm/aaaa hh:mm ({@code Formato.fechaHora}).
     *
     * <p>Casos de uso: todos
     * @param valor fecha y hora (puede ser {@code null})
     * @return texto o vacío
     */
    public static String fechaHora(LocalDateTime valor) {
        return Formato.fechaHora(valor);
    }

    /**
     * Formato «$ 1.234,50» (es-AR, {@code Formato.dinero}).
     *
     * <p>Casos de uso: todos
     * @param valor importe (puede ser {@code null})
     * @return texto o vacío
     */
    public static String dinero(Dinero valor) {
        return Formato.dinero(valor);
    }
}
