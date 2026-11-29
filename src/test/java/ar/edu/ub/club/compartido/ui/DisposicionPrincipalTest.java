package ar.edu.ub.club.compartido.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;

import ar.edu.ub.club.compartido.seguridad.Permiso;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * Prueba de la elección del título de la barra de {@code DisposicionPrincipal}: la coincidencia exacta de la ruta
 * gana; si no hay, el prefijo más largo (07A, disposición común; P-30 y P-31).
 *
 * <p>Casos de uso: todos
 */
class DisposicionPrincipalTest {

    /** Opciones del administrador en el orden del menú («Pagos y comprobantes» antes que sus subrutas). */
    private static final List<OpcionMenu> OPCIONES = List.of(
            new OpcionMenu("Socios", "socios", Permiso.GESTIONAR_SOCIOS, "Socios", 10),
            new OpcionMenu("Pagos y comprobantes", "pagos", Permiso.CONSULTAR_PAGOS_CLUB, "Pagos", 80),
            new OpcionMenu("Pago manual", "pagos/manual", Permiso.REGISTRAR_PAGO_MANUAL, "Pagos", 81),
            new OpcionMenu("Medios de pago y pasarela", "pagos/configuracion", Permiso.CONFIGURAR_PAGOS, "Pagos", 82));

    /**
     * La ruta exacta de una subopción muestra su propia etiqueta y no la de la opción prefijo.
     *
     * <p>Casos de uso: CU-34, CU-36, CU-37
     */
    @Test
    void laCoincidenciaExactaGanaAlPrefijo() {
        assertEquals("Pago manual", DisposicionPrincipal.tituloPara("pagos/manual", OPCIONES));
        assertEquals("Medios de pago y pasarela", DisposicionPrincipal.tituloPara("pagos/configuracion", OPCIONES));
        assertEquals("Pagos y comprobantes", DisposicionPrincipal.tituloPara("pagos", OPCIONES));
    }

    /**
     * Sin coincidencia exacta se toma el prefijo más largo; sin ninguna coincidencia, el texto vacío.
     *
     * <p>Casos de uso: CU-04, CU-37
     */
    @Test
    void sinCoincidenciaExactaTomaElPrefijoMasLargo() {
        assertEquals("Socios", DisposicionPrincipal.tituloPara("socios/ficha/5", OPCIONES));
        assertEquals("Pagos y comprobantes", DisposicionPrincipal.tituloPara("pagos/comprobante/3", OPCIONES));
        assertEquals("Pago manual", DisposicionPrincipal.tituloPara("pagos/manual/2", OPCIONES));
        assertEquals("", DisposicionPrincipal.tituloPara("reportes", OPCIONES));
        assertEquals("", DisposicionPrincipal.tituloPara("sociosx", OPCIONES));
    }
}
