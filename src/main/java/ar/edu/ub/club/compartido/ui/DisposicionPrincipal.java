package ar.edu.ub.club.compartido.ui;

import com.vaadin.flow.component.applayout.AppLayout;
import com.vaadin.flow.component.applayout.DrawerToggle;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.router.AfterNavigationEvent;
import com.vaadin.flow.router.AfterNavigationObserver;
import com.vaadin.flow.router.RouterLayout;
import java.util.Comparator;
import java.util.List;

/**
 * Disposición común de las pantallas protegidas («componente» sobre {@code AppLayout}): encabezado con el nombre
 * del club, menú lateral ({@code MenuNavegacion}, cajón desplegable en teléfonos) y zona de mensajes. Las vistas
 * protegidas la declaran como {@code layout} de su {@code @Route}.
 *
 * <p>Casos de uso: todos
 */
public class DisposicionPrincipal extends AppLayout implements RouterLayout, AfterNavigationObserver {

    /** Menú lateral con las opciones visibles para la cuenta. */
    private final MenuNavegacion menu;

    /** Zona de mensajes que usan las vistas. */
    private final MensajeEstado mensajes = new MensajeEstado();

    /** Nombre de la pantalla actual. */
    private final H1 titulo = new H1();

    /** Nombre del club en el encabezado (inyectado). */
    private final InformacionClub informacionClub;

    /** Etiqueta del encabezado con el nombre del club. */
    private final Span club = new Span();

    /**
     * Arma el encabezado, el menú y la zona de mensajes.
     *
     * <p>Casos de uso: todos
     * @param menu menú lateral
     * @param informacionClub fuente del nombre del club
     */
    public DisposicionPrincipal(MenuNavegacion menu, InformacionClub informacionClub) {
        this.menu = menu;
        this.informacionClub = informacionClub;
        club.setText(informacionClub.nombreClub());
        club.addClassName("nombre-club");
        titulo.addClassName("titulo-pantalla");
        addToNavbar(new DrawerToggle(), club, titulo, mensajes);
        addToDrawer(menu);
        setPrimarySection(Section.DRAWER);
    }

    /**
     * Reconstruye el menú (la cuenta pudo cambiar) y actualiza el título con la etiqueta de la opción del menú de
     * la pantalla actual ({@link #tituloPara(String, List)}).
     *
     * <p>Casos de uso: todos
     * @param evento evento de navegación
     */
    @Override
    public void afterNavigation(AfterNavigationEvent evento) {
        menu.construir();
        titulo.setText(tituloPara(evento.getLocation().getPath(), menu.opcionesVisibles()));
    }

    /**
     * Elige el título de la pantalla actual: la etiqueta de la opción cuya ruta es igual a la ruta actual; si
     * ninguna lo es, la de la opción con el prefijo más largo de la ruta (por ejemplo, P-08 {@code socios/ficha/5}
     * toma «Socios»). Así {@code pagos/manual} muestra «Pago manual» y no «Pagos y comprobantes» (07A, disposición
     * común). Sin coincidencias devuelve el texto vacío.
     *
     * <p>Casos de uso: todos
     * @param ruta ruta actual (sin barra inicial)
     * @param opciones opciones visibles del menú
     * @return etiqueta de la opción elegida o {@code ""}
     */
    static String tituloPara(String ruta, List<OpcionMenu> opciones) {
        return opciones.stream()
                .filter(o -> ruta.equals(o.ruta()))
                .findFirst()
                .or(() -> opciones.stream()
                        .filter(o -> !o.ruta().isEmpty() && ruta.startsWith(o.ruta() + "/"))
                        .max(Comparator.comparingInt(o -> o.ruta().length())))
                .map(OpcionMenu::etiqueta)
                .orElse("");
    }

    /**
     * Zona de mensajes que usan las vistas.
     *
     * <p>Casos de uso: todos
     * @return zona de mensajes
     */
    public MensajeEstado mensajes() {
        return mensajes;
    }

    /**
     * Vuelve a leer el nombre del club con {@code InformacionClub.nombreClub()} y lo muestra en el encabezado; la
     * llama P-34 después de guardar los datos del club (CU-41 paso 7).
     *
     * <p>Casos de uso: CU-41
     */
    public void actualizarNombreClub() {
        club.setText(informacionClub.nombreClub());
    }
}
