package ar.edu.ub.club.compartido.ui;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.Composite;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.Location;
import com.vaadin.flow.router.QueryParameters;
import java.util.Optional;

/**
 * Base abstracta de las vistas Vaadin (MVP, Vista Pasiva): implementa las operaciones comunes de
 * {@code PantallaBase} sobre los componentes. Es la base directa de las vistas públicas ({@code @AnonymousAllowed}):
 * {@code VistaInicioSesion}, {@code VistaRecuperarClave}, {@code VistaRestablecerClave},
 * {@code VistaSimuladorPasarela} y {@code VistaAccesoDenegado}; las demás extienden {@code VistaProtegida}.
 *
 * <p>Casos de uso: todos
 */
public abstract class VistaBase extends Composite<VerticalLayout> implements PantallaBase {

    /** Zona de mensajes propia, para las vistas que no están dentro de {@code DisposicionPrincipal}. */
    private final MensajeEstado mensajesPropios = new MensajeEstado();

    /**
     * Zona de mensajes de {@code DisposicionPrincipal} si la vista está dentro de ella; si no, la propia.
     *
     * <p>Casos de uso: todos
     * @return zona de mensajes
     */
    protected MensajeEstado mensajes() {
        Optional<Component> ancestro = getParent();
        while (ancestro.isPresent()) {
            if (ancestro.get() instanceof DisposicionPrincipal disposicion) {
                return disposicion.mensajes();
            }
            ancestro = ancestro.get().getParent();
        }
        return mensajesPropios;
    }

    /**
     * Muestra un error con {@code MensajeEstado.anunciarError}.
     *
     * <p>Casos de uso: todos
     * @param mensaje texto del error
     */
    @Override
    public void mostrarError(String mensaje) {
        mensajes().anunciarError(mensaje);
    }

    /**
     * Muestra un mensaje con {@code MensajeEstado.anunciar}.
     *
     * <p>Casos de uso: todos
     * @param mensaje texto
     */
    @Override
    public void mostrarMensaje(String mensaje) {
        mensajes().anunciar(mensaje);
    }

    /**
     * Marca el campo en el formulario de la vista ({@code formulario().marcarError}); si la vista no tiene
     * formulario, muestra el mensaje como error general.
     *
     * <p>Casos de uso: todos
     * @param campo propiedad del objeto de comando
     * @param mensaje texto del error
     */
    @Override
    public void marcarCampo(String campo, String mensaje) {
        FormularioEntidad<?> formulario = formulario();
        if (formulario != null && formulario.tieneCampo(campo)) {
            formulario.marcarError(campo, mensaje);
        } else {
            mostrarError(mensaje);
        }
    }

    /**
     * Navega a la ruta con {@code navegar(ruta)}: admite parámetros de consulta ({@code pagos?periodo=2026-10}).
     *
     * <p>Casos de uso: todos
     * @param ruta ruta destino, con o sin parámetros de consulta
     */
    @Override
    public void navegarA(String ruta) {
        navegar(ruta);
    }

    /**
     * Navega con {@code UI.getCurrent().navigate(ubicacion.getPath(), ubicacion.getQueryParameters())}, donde
     * {@code ubicacion = destino(ruta)}. Lo usan {@code VistaBase} y {@code DialogoBase}.
     *
     * <p>Cambio 7.0: antes se llamaba a {@code UI.navigate(String)}, que en Vaadin 24 toma toda la cadena como camino
     * y descarta la consulta; por eso P-25 → P-28 ({@code pagos?periodo=…}, CU-05 y CU-37) no filtraba por período.
     *
     * <p>Casos de uso: todos
     * @param ruta ruta destino, con o sin parámetros de consulta
     */
    static void navegar(String ruta) {
        Location ubicacion = destino(ruta);
        UI.getCurrent().navigate(ubicacion.getPath(), ubicacion.getQueryParameters());
    }

    /**
     * Separa la ruta del texto de consulta: {@code "pagos?periodo=2026-10"} → camino {@code pagos} y parámetro
     * {@code periodo=2026-10}.
     *
     * <p>Agregado en la versión 7.0.
     *
     * <p>Casos de uso: todos
     * @param ruta ruta destino, con o sin parámetros de consulta
     * @return ubicación con camino y parámetros
     */
    static Location destino(String ruta) {
        int consulta = ruta.indexOf('?');
        if (consulta < 0) {
            return new Location(ruta, QueryParameters.empty());
        }
        return new Location(ruta.substring(0, consulta), QueryParameters.fromString(ruta.substring(consulta + 1)));
    }

    /**
     * Gancho: formulario principal de la vista, para {@code marcarCampo}. Por omisión ninguno.
     *
     * <p>Casos de uso: todos
     * @return formulario o {@code null}
     */
    protected FormularioEntidad<?> formulario() {
        return null;
    }
}
