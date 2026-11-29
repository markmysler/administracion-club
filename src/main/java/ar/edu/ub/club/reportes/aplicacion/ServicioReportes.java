package ar.edu.ub.club.reportes.aplicacion;

import ar.edu.ub.club.accesos.aplicacion.UsuarioActual;
import ar.edu.ub.club.compartido.seguridad.ControlAcceso;
import ar.edu.ub.club.compartido.seguridad.Permiso;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Fachada de reportes (patrón Facade, GRASP Controlador de los casos de uso de reportes). Elige la subclase de {@code
 * Reporte} (Template Method) según el tipo y el {@code ExportadorReporte} (Strategy) según el formato, sin
 * condicionales sobre el tipo. Cada método público es una transacción de solo lectura y su primera instrucción es
 * {@code controlAcceso.verificar(usuario, GENERAR_REPORTES)} (RNF-04).
 *
 * <p>Casos de uso: CU-38, CU-39
 */
@Service
@Transactional(readOnly = true)
public class ServicioReportes {

    /** Reportes disponibles, uno por tipo ({@code Reporte.tipo()}). */
    private final Map<TipoReporte, Reporte> reportes;

    /** Estrategias de exportación, una por formato ({@code ExportadorReporte.formato()}). */
    private final Map<FormatoExportacion, ExportadorReporte> exportadores;

    /** Verifica permisos. */
    private final ControlAcceso controlAcceso;

    /** Cuenta de la sesión vigente. */
    private final UsuarioActual usuarioActual;

    /**
     * Crea la fachada y arma los mapas {@code reportes} (por {@code Reporte.tipo()}) y {@code exportadores} (por
     * {@code ExportadorReporte.formato()}) con todos los beans de cada abstracción que inyecta Spring: un reporte o
     * un formato nuevos se agregan con una subclase o una estrategia, sin cambiar la fachada (Template Method y
     * Strategy, pat_reportes).
     *
     * <p>Casos de uso: CU-38, CU-39
     * @param reportes subclases de {@code Reporte} (una por tipo)
     * @param exportadores estrategias {@code ExportadorReporte} (una por formato)
     * @param controlAcceso control de acceso
     * @param usuarioActual cuenta de la sesión
     * @throws IllegalStateException si dos beans declaran el mismo tipo o el mismo formato
     */
    public ServicioReportes(List<Reporte> reportes, List<ExportadorReporte> exportadores,
                            ControlAcceso controlAcceso, UsuarioActual usuarioActual) {
        this.reportes = new EnumMap<>(TipoReporte.class);
        for (Reporte r : reportes) {
            if (this.reportes.putIfAbsent(r.tipo(), r) != null) {
                throw new IllegalStateException("Hay más de un reporte de tipo " + r.tipo());
            }
        }
        this.exportadores = new EnumMap<>(FormatoExportacion.class);
        for (ExportadorReporte e : exportadores) {
            if (this.exportadores.putIfAbsent(e.formato(), e) != null) {
                throw new IllegalStateException("Hay más de un exportador de formato " + e.formato());
            }
        }
        this.controlAcceso = controlAcceso;
        this.usuarioActual = usuarioActual;
    }

    /**
     * Invoca {@code reportes.get(tipo).generar(filtro)}: validar filtro, obtener datos, calcular totales y armar
     * resultado (sec_cu38_p3, sec_cu39_p2).
     *
     * <p>Permiso: GENERAR_REPORTES · Transacción: solo lectura.
     *
     * <p>Casos de uso: CU-38, CU-39
     * @param tipo tipo de reporte
     * @param filtro período y filtros
     * @return el resultado del reporte
     * @throws ar.edu.ub.club.compartido.excepciones.AccesoDenegadoException sin el permiso
     * @throws ar.edu.ub.club.compartido.excepciones.ErrorNegocio si el filtro es inválido (FA1)
     */
    public ResultadoReporte generarReporte(TipoReporte tipo, FiltroReporte filtro) {
        controlAcceso.verificar(usuarioActual.obtener(), Permiso.GENERAR_REPORTES);
        Reporte r = reportes.get(tipo);
        return r.generar(filtro);
    }

    /**
     * Genera el reporte y lo pasa a {@code exportadores.get(formato).exportar(resultado)} (sec_cu38_p4).
     *
     * <p>Permiso: GENERAR_REPORTES · Transacción: solo lectura.
     *
     * <p>Casos de uso: CU-38, CU-39
     * @param tipo tipo de reporte
     * @param filtro filtro (el último con que se generó en pantalla)
     * @param formato EXCEL o PDF
     * @return archivo con nombre, tipo MIME y bytes
     * @throws ar.edu.ub.club.compartido.excepciones.AccesoDenegadoException sin el permiso
     * @throws ar.edu.ub.club.compartido.excepciones.ErrorNegocio si el filtro es inválido o falla la exportación
     *     (FA3)
     */
    public ArchivoExportado exportarReporte(TipoReporte tipo, FiltroReporte filtro, FormatoExportacion formato) {
        controlAcceso.verificar(usuarioActual.obtener(), Permiso.GENERAR_REPORTES);
        ResultadoReporte resultado = reportes.get(tipo).generar(filtro);
        ExportadorReporte e = exportadores.get(formato);
        return e.exportar(resultado);
    }
}
