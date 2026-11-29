package ar.edu.ub.club.accesos.ui;

import ar.edu.ub.club.accesos.aplicacion.DatosAcceso;
import ar.edu.ub.club.accesos.aplicacion.DatosAdministrador;
import ar.edu.ub.club.accesos.dominio.Usuario;
import ar.edu.ub.club.compartido.seguridad.Permiso;
import ar.edu.ub.club.compartido.ui.DisposicionPrincipal;
import ar.edu.ub.club.compartido.ui.FormularioEntidad;
import ar.edu.ub.club.compartido.ui.VistaProtegida;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.icon.Icon;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.FlexComponent.Alignment;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.shared.Tooltip;
import com.vaadin.flow.component.textfield.EmailField;
import com.vaadin.flow.component.textfield.PasswordField;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.data.binder.Validator;
import com.vaadin.flow.data.validator.EmailValidator;
import com.vaadin.flow.data.validator.RegexpValidator;
import com.vaadin.flow.data.validator.StringLengthValidator;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.QueryParameters;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.router.RouteParameters;
import java.util.List;

/**
 * Vista de la pantalla P-14: Formulario de cuenta de acceso: alta de administrador o modificación de datos de
 * acceso de cualquier cuenta. MVP (Vista Pasiva): el {@code FormularioEntidad} valida el formato y entrega los
 * datos al presentador; «Cancelar» vuelve al listado sin llamar al presentador (CU-14 FA1, CU-15 FA3). El tipo de
 * cuenta se muestra solo para lectura (CU-16 FA1).
 *
 * <p>Ruta: {@code cuentas/formulario/:id?}. Permiso: {@code GESTIONAR_CUENTAS}.
 *
 * <p>Casos de uso: CU-14, CU-15, CU-16
 */
@Route(value = "cuentas/formulario/:id?", layout = DisposicionPrincipal.class)
@PageTitle("Cuenta de acceso")
public class VistaFormularioCuenta extends VistaProtegida implements PantallaFormularioCuenta {

    /** Ayuda del tipo de cuenta en modificación (07A CU-16, P-14; P-35). */
    static final String AYUDA_TIPO_CUENTA = "El tipo de cuenta no se modifica. Si la persona necesita otro tipo de "
            + "cuenta, se crea una cuenta nueva (CU-01 o CU-14)";

    /** Aviso de P-14 en modificación (07A CU-15; P-35). */
    static final String AVISO_CIERRE_SESIONES = "Al guardar se cierran las sesiones abiertas de la cuenta";

    /** Presentador de P-14. */
    private final PresentadorFormularioCuenta presentador;

    /** Formulario que se muestra (alta o modificación). */
    private FormularioEntidad<?> formulario;

    /**
     * Crea la vista y se vincula al presentador; el contenido lo arma {@code mostrarAlta} o
     * {@code mostrarModificacion}.
     *
     * <p>Casos de uso: CU-14, CU-15, CU-16
     * @param presentador presentador de P-14
     */
    public VistaFormularioCuenta(PresentadorFormularioCuenta presentador) {
        this.presentador = presentador;
        presentador.vincular(this);
    }

    /**
     * Permiso de la pantalla.
     *
     * <p>Casos de uso: CU-14, CU-15, CU-16
     * @return {@code GESTIONAR_CUENTAS}
     */
    @Override
    protected Permiso permisoRequerido() {
        return Permiso.GESTIONAR_CUENTAS;
    }

    /**
     * Lee el id opcional de la ruta y pide al presentador el formulario de alta o de modificación.
     *
     * <p>Casos de uso: CU-14, CU-15, CU-16
     * @param parametros parámetros de la ruta ({@code id} opcional)
     * @param consulta parámetros de consulta (no usa)
     */
    @Override
    protected void alEntrar(RouteParameters parametros, QueryParameters consulta) {
        presentador.cargar(parametros.getLong("id").orElse(null));
    }

    /**
     * Muestra el formulario de alta de administrador.
     *
     * <p>Casos de uso: CU-14, CU-16
     * @param datos datos iniciales
     */
    @Override
    public void mostrarAlta(DatosAdministrador datos) {
        FormularioEntidad<DatosAdministrador> alta = new FormularioEntidad<>(DatosAdministrador.class);
        TextField nombre = new TextField("Nombre");
        TextField apellido = new TextField("Apellido");
        TextField usuario = new TextField("Nombre de usuario");
        EmailField email = new EmailField("Correo electrónico");
        PasswordField clave = new PasswordField("Clave inicial");
        clave.getElement().setAttribute("autocomplete", "new-password");
        clave.setHelperText("De 15 a 64 caracteres; puede usar espacios.");
        alta.vincular(nombre, "nombre", List.of(longitud("Ingrese el nombre.", 1, 60)));
        alta.vincular(apellido, "apellido", List.of(longitud("Ingrese el apellido.", 1, 60)));
        alta.vincular(usuario, "username", List.of(new RegexpValidator(
                "De 4 a 50 caracteres: letras, dígitos, punto y guion.", "^[\\p{L}0-9.\\-]{4,50}$")));
        alta.vincular(email, "email", List.of(new EmailValidator("Ingrese un correo válido.")));
        alta.vincular(clave, "claveInicial", List.of(longitud("De 15 a 64 caracteres.", 15, 64)));
        alta.cargar(datos);
        alta.alEnviar(presentador::alCrear);
        mostrar(new H2("Nueva cuenta de administrador"),
                new Paragraph("Tipo de cuenta: Administrador (queda fijado al crearla)."), alta);
        this.formulario = alta;
    }

    /**
     * Muestra el formulario de modificación de datos de acceso con el detalle de solo lectura, el ícono de ayuda del
     * tipo de cuenta (CU-16) y el aviso «Al guardar se cierran las sesiones abiertas de la cuenta». Si el nombre de
     * usuario cambia, exige el formato del alta ({@code Usuario.PATRON_USERNAME}, P-29). Si la cuenta está
     * inactiva, todos los campos quedan de solo lectura, no hay botón de guardar ni aviso (CU-15 flujo Cuenta
     * inactiva; cambio 7.0).
     *
     * <p>Casos de uso: CU-15, CU-16
     * @param datos datos de acceso precargados
     * @param cuenta detalle de la cuenta
     */
    @Override
    public void mostrarModificacion(DatosAcceso datos, DetalleCuenta cuenta) {
        FormularioEntidad<DatosAcceso> modificacion = new FormularioEntidad<>(DatosAcceso.class);
        TextField usuario = new TextField("Nombre de usuario");
        EmailField email = new EmailField("Correo electrónico");
        PasswordField clave = new PasswordField("Nueva contraseña (opcional)");
        clave.getElement().setAttribute("autocomplete", "new-password");
        clave.setHelperText("Déjela vacía para no cambiarla. De 15 a 64 caracteres.");
        modificacion.vincular(usuario, "username", List.of(longitud("De 4 a 50 caracteres.", 4, 50),
                formatoSiCambia(datos.getUsername())));
        modificacion.vincular(email, "email", List.of(new EmailValidator("Ingrese un correo válido.")));
        modificacion.vincular(clave, "nuevaClave", List.of(longitud("Hasta 64 caracteres.", 0, 64)));
        modificacion.cargar(datos);
        if ("Activa".equals(cuenta.estado())) {
            modificacion.alEnviar(presentador::alModificar);
        } else {
            usuario.setReadOnly(true);
            email.setReadOnly(true);
            clave.setVisible(false);
        }
        HorizontalLayout tipo = new HorizontalLayout(
                new Paragraph("Tipo de cuenta: " + cuenta.tipoCuenta() + " · Estado: " + cuenta.estado()),
                iconoAyuda(AYUDA_TIPO_CUENTA));
        tipo.setAlignItems(Alignment.CENTER);
        if ("Activa".equals(cuenta.estado())) {
            mostrar(new H2("Datos de acceso de " + cuenta.nombreCompleto()), tipo, modificacion,
                    new Paragraph(AVISO_CIERRE_SESIONES));
        } else {
            mostrar(new H2("Datos de acceso de " + cuenta.nombreCompleto()), tipo, modificacion);
        }
        this.formulario = modificacion;
    }

    /**
     * Formulario actual, para que {@code marcarCampo} marque el campo rechazado por la fachada.
     *
     * <p>Casos de uso: CU-14, CU-15
     * @return formulario o {@code null}
     */
    @Override
    protected FormularioEntidad<?> formulario() {
        return formulario;
    }

    /**
     * Reemplaza el contenido de la vista y agrega el botón Cancelar (vuelve al listado sin llamar al presentador).
     *
     * <p>Casos de uso: CU-14, CU-15
     * @param componentes título, detalle y formulario
     */
    private void mostrar(Component... componentes) {
        getContent().removeAll();
        getContent().add(componentes);
        getContent().add(new Button("Cancelar", e -> navegarA("cuentas")));
    }

    /**
     * Validador del formato del nombre de usuario en modificación: acepta el usuario actual sin revisarlo y exige
     * a uno nuevo el formato del alta (letras, dígitos, punto y guion; P-29).
     *
     * <p>Casos de uso: CU-15
     * @param actual nombre de usuario precargado
     * @return validador
     */
    static Validator<String> formatoSiCambia(String actual) {
        return Validator.from(valor -> valor == null || valor.strip().equals(actual)
                || valor.strip().matches(Usuario.PATRON_USERNAME),
                "De 4 a 50 caracteres: letras, dígitos, punto y guion.");
    }

    /**
     * Ícono de información con el texto de ayuda como descripción emergente y como nombre accesible; se puede
     * enfocar con el teclado para leer la ayuda.
     *
     * <p>Casos de uso: CU-16
     * @param texto texto de ayuda
     * @return ícono
     */
    private static Icon iconoAyuda(String texto) {
        Icon icono = VaadinIcon.INFO_CIRCLE_O.create();
        icono.getElement().setAttribute("tabindex", "0");
        icono.getElement().setAttribute("role", "img");
        icono.getElement().setAttribute("aria-label", texto);
        Tooltip.forComponent(icono).withText(texto);
        return icono;
    }

    /**
     * Validador de longitud de texto para los campos del formulario.
     *
     * <p>Casos de uso: CU-14, CU-15
     * @param mensaje mensaje de error
     * @param minimo mínimo de caracteres
     * @param maximo máximo de caracteres
     * @return validador
     */
    private static Validator<?> longitud(String mensaje, int minimo, int maximo) {
        return new StringLengthValidator(mensaje, minimo, maximo);
    }
}
