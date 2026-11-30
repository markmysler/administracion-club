package ar.edu.ub.club.reportes.aplicacion;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import ar.edu.ub.club.accesos.aplicacion.UsuarioActual;
import ar.edu.ub.club.compartido.seguridad.ControlAcceso;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * Pruebas de {@code ServicioReportes} (P-49): la fachada recibe todas las subclases de {@code Reporte} y todas las
 * estrategias {@code ExportadorReporte} y arma sus mapas con {@code tipo()} y {@code formato()}, sin conocer las
 * clases concretas.
 *
 * <p>Casos de uso: CU-38, CU-39
 */
class ServicioReportesTest {

    /** Filtro de noviembre de 2026. */
    private final FiltroReporte filtro = new FiltroReporte(LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 30));

    /**
     * Reporte simulado de un tipo.
     *
     * <p>Casos de uso: CU-38, CU-39
     * @param tipo tipo que declara
     * @return el reporte simulado
     */
    private static Reporte reporte(TipoReporte tipo) {
        Reporte r = mock(Reporte.class);
        when(r.tipo()).thenReturn(tipo);
        return r;
    }

    /**
     * Estrategia simulada de un formato.
     *
     * <p>Casos de uso: CU-38, CU-39
     * @param formato formato que declara
     * @return la estrategia simulada
     */
    private static ExportadorReporte exportador(FormatoExportacion formato) {
        ExportadorReporte e = mock(ExportadorReporte.class);
        when(e.formato()).thenReturn(formato);
        return e;
    }

    /**
     * Cada tipo y cada formato se resuelven con el bean que los declara, sin importar el orden de las listas.
     *
     * <p>Casos de uso: CU-38, CU-39
     */
    @Test
    void eligeReporteYExportadorPorTipoYFormato() {
        Reporte uso = reporte(TipoReporte.USO_CANCHAS);
        Reporte cuotas = reporte(TipoReporte.CUOTAS_DEUDORES);
        ExportadorReporte excel = exportador(FormatoExportacion.EXCEL);
        ExportadorReporte pdf = exportador(FormatoExportacion.PDF);
        ResultadoReporte resultado = mock(ResultadoReporte.class);
        ArchivoExportado archivo = new ArchivoExportado("r.pdf", "application/pdf", new byte[0]);
        when(cuotas.generar(filtro)).thenReturn(resultado);
        when(uso.generar(filtro)).thenReturn(mock(ResultadoReporte.class));
        when(pdf.exportar(resultado)).thenReturn(archivo);
        ServicioReportes servicio = new ServicioReportes(List.of(cuotas, uso), List.of(pdf, excel),
                mock(ControlAcceso.class), mock(UsuarioActual.class));
        assertSame(resultado, servicio.generarReporte(TipoReporte.CUOTAS_DEUDORES, filtro));
        assertSame(archivo, servicio.exportarReporte(TipoReporte.CUOTAS_DEUDORES, filtro, FormatoExportacion.PDF));
    }

    /**
     * Dos beans que declaran el mismo tipo son un error de configuración.
     *
     * <p>Casos de uso: CU-38, CU-39
     */
    @Test
    void tipoRepetidoEsErrorDeConfiguracion() {
        assertThrows(IllegalStateException.class, () -> new ServicioReportes(
                List.of(reporte(TipoReporte.USO_CANCHAS), reporte(TipoReporte.USO_CANCHAS)),
                List.of(exportador(FormatoExportacion.PDF)), mock(ControlAcceso.class), mock(UsuarioActual.class)));
    }
}
