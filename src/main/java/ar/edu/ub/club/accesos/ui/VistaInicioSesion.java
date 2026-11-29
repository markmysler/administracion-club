package ar.edu.ub.club.accesos.ui;

import ar.edu.ub.club.compartido.ui.VistaBase;
import com.vaadin.flow.component.checkbox.Checkbox;
import com.vaadin.flow.component.login.LoginForm;
import com.vaadin.flow.component.login.LoginI18n;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.server.auth.AnonymousAllowed;
import java.util.List;

/**
 * Vista de la pantalla P-01: Formulario de usuario y contraseña, casilla «Mantener la sesión iniciada» y enlace
 * «Olvidé mi contraseña» (punto de extensión hacia CU-13). Usa el {@code LoginForm} de Vaadin; es la vista de
 * ingreso que fija {@code ConfiguracionSeguridad}. Vista pública (MVP, Vista Pasiva): los oyentes solo llaman al
 * presentador.
 *
 * <p>Ruta: {@code inicio-sesion}.
 *
 * <p>Casos de uso: CU-11, CU-12, CU-13, CU-15, CU-17
 */
@Route("inicio-sesion")
@PageTitle("Iniciar sesión")
@AnonymousAllowed
public class VistaInicioSesion extends VistaBase implements PantallaInicioSesion, BeforeEnterObserver {

    /** Presentador de P-01. */
    private final PresentadorInicioSesion presentador;

    /** Formulario de usuario y contraseña. */
    private final LoginForm formulario = new LoginForm();

    /** Texto de ayuda de la casilla: aviso de equipos compartidos (07A P-01, P-35). */
    static final String AVISO_MANTENER_SESION =
            "Solo para cuentas de socio, durante 30 días. No usar en equipos compartidos";

    /** Casilla «Mantener la sesión iniciada» (solo tiene efecto en cuentas de socio). */
    private final Checkbox mantenerSesion = new Checkbox("Mantener la sesión iniciada");

    /**
     * Arma P-01 en castellano, con el aviso de equipos compartidos como texto de ayuda de «Mantener la sesión
     * iniciada», y conecta los oyentes con el presentador.
     *
     * <p>Casos de uso: CU-11, CU-13
     * @param presentador presentador de P-01
     */
    public VistaInicioSesion(PresentadorInicioSesion presentador) {
        this.presentador = presentador;
        presentador.vincular(this);
        LoginI18n textos = LoginI18n.createDefault();
        LoginI18n.Form form = textos.getForm();
        form.setTitle("Iniciar sesión");
        form.setUsername("Usuario");
        form.setPassword("Contraseña");
        form.setSubmit("Ingresar");
        form.setForgotPassword("Olvidé mi contraseña");
        textos.setErrorMessage(null);
        formulario.setI18n(textos);
        formulario.setForgotPasswordButtonVisible(true);
        mantenerSesion.setHelperText(AVISO_MANTENER_SESION);
        formulario.addLoginListener(e -> presentador.alIngresar(e.getUsername(), e.getPassword(), mantenerSesion.getValue()));
        formulario.addForgotPasswordListener(e -> presentador.alOlvidarClave());
        getContent().setAlignItems(FlexComponent.Alignment.CENTER);
        getContent().add(mensajes(), formulario, mantenerSesion);
    }

    /**
     * Borra la contraseña escrita en el {@code LoginForm} (el componente no tiene API de servidor para eso).
     *
     * <p>Casos de uso: CU-11
     */
    @Override
    public void limpiarClave() {
        formulario.getElement().executeJs(
                "const c = this.querySelector('vaadin-password-field') || "
                        + "(this.shadowRoot && this.shadowRoot.querySelector('vaadin-password-field'));"
                        + " if (c) { c.value = ''; }");
    }

    /**
     * Habilita o deshabilita el botón Ingresar.
     *
     * <p>Casos de uso: CU-11
     * @param habilitado true para habilitarlo
     */
    @Override
    public void habilitarEnvio(boolean habilitado) {
        formulario.setEnabled(habilitado);
    }

    /**
     * Pasa al presentador el aviso de la dirección ({@code inicio-sesion?aviso=...}) que dejó el cierre de sesión.
     *
     * <p>Agregado en la versión 7.0.
     *
     * <p>Casos de uso: CU-12, CU-15, CU-17
     * @param evento evento de navegación
     */
    @Override
    public void beforeEnter(BeforeEnterEvent evento) {
        List<String> avisos = evento.getLocation().getQueryParameters().getParameters()
                .getOrDefault(AvisoInicioSesion.PARAMETRO, List.of());
        presentador.alEntrar(avisos.isEmpty() ? null : avisos.get(0));
    }
}
