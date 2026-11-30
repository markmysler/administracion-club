package ar.edu.ub.club.reservas.ui;

import ar.edu.ub.club.compartido.ui.DialogoBase;
import ar.edu.ub.club.compartido.ui.FormatoUI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;

/**
 * Vista de la pantalla P-20 (MVP, Vista Pasiva): diálogo de P-19 que muestra cancha, fecha y horario elegidos y
 * que la reserva no tiene costo (RN-10), y confirma la reserva. No tiene lógica: «Confirmar» llama a {@code presentador.alConfirmar()}; al abrir llama a
 * {@code presentador.alAbrir(turno, idSocio)}. No verifica permiso propio: lo abre la vista protegida P-19 y la
 * fachada verifica la operación.
 *
 * <p>Casos de uso: CU-27, CU-28
 */
public class DialogoConfirmarReserva extends DialogoBase implements PantallaConfirmarReserva {

    /** Presentador del diálogo. */
    private final PresentadorConfirmarReserva presentador;

    /** Turno elegido en la grilla. */
    private final FilaTurno turno;

    /** Socio elegido por el administrador ({@code null}: reserva online). */
    private final Long idSocio;

    /** Texto con cancha, fecha y horario. */
    private final Paragraph datosTurno = new Paragraph();

    /** Texto del socio elegido, «apellido, nombre (DNI)» ({@code null}: reserva online). */
    private final String socio;

    /** Texto con el socio de la reserva manual. */
    private final Paragraph datosSocio = new Paragraph();

    /** Indicación constante de que la reserva no tiene costo (RN-10; CU-27 paso 2, CU-28 paso 8). */
    private final Paragraph costo = new Paragraph("Costo: Sin costo");

    /** Confirmación con los datos de la reserva registrada, que la vista anfitriona anuncia ({@code null} hasta el éxito). */
    private String confirmacion;

    /** Botón «Confirmar» (se deshabilita mientras se procesa la reserva). */
    private final Button confirmar = new Button("Confirmar");

    /**
     * Arma el diálogo y vincula el presentador. «Confirmar» se deshabilita al pulsarlo para no registrar dos
     * reservas; el presentador lo vuelve a habilitar si la operación falla.
     *
     * <p>Casos de uso: CU-27, CU-28
     * @param presentador presentador de P-20
     * @param turno turno elegido
     * @param idSocio socio elegido o {@code null}
     * @param socio texto del socio elegido, «apellido, nombre (DNI)», o {@code null}
     */
    public DialogoConfirmarReserva(PresentadorConfirmarReserva presentador, FilaTurno turno, Long idSocio,
                                   String socio) {
        this.presentador = presentador;
        this.turno = turno;
        this.idSocio = idSocio;
        this.socio = socio;
        presentador.vincular(this);
        getContent().setHeaderTitle("Confirmar reserva");
        datosSocio.setVisible(false);
        getContent().add(new VerticalLayout(datosSocio, datosTurno, costo));
        confirmar.setDisableOnClick(true);
        confirmar.addClickListener(e -> presentador.alConfirmar());
        confirmar.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        Button cerrar = new Button("Cerrar", e -> cerrar());
        getContent().getFooter().add(cerrar, confirmar);
    }

    /**
     * Abre el diálogo y pide al presentador que muestre el turno y el socio (sec_cu27_p1: «create»; abrir();
     * alAbrir).
     *
     * <p>Casos de uso: CU-27, CU-28
     */
    @Override
    public void abrir() {
        presentador.alAbrir(turno, idSocio, socio);
        super.abrir();
    }

    /**
     * Cierra el diálogo sin registrar la reserva (CU-27 FA1, CU-28 FA2).
     *
     * <p>Casos de uso: CU-27, CU-28
     */
    @Override
    public void cerrar() {
        super.cerrar();
    }

    /**
     * Agregado en la implementación: registra un oyente que se ejecuta cada vez que el diálogo se cierra (con o sin
     * éxito), para que la vista anfitriona recargue la grilla (CU-27 FA9).
     *
     * <p>Casos de uso: CU-27, CU-28
     * @param oyente acción de la vista anfitriona
     */
    public void alCerrar(Runnable oyente) {
        getContent().addOpenedChangeListener(e -> {
            if (!e.isOpened()) {
                oyente.run();
            }
        });
    }

    /**
     * Muestra cancha, fecha y horario y, si corresponde, el socio.
     *
     * <p>Casos de uso: CU-27, CU-28
     * @param turno turno elegido
     * @param socio descripción del socio o {@code null}
     */
    @Override
    public void mostrarTurno(FilaTurno turno, String socio) {
        datosTurno.setText(turno.cancha() + " (" + turno.deporte() + ") · " + FormatoUI.fecha(turno.fecha()) + " · "
                + FormatoUI.hora(turno.horaInicio()) + " a " + FormatoUI.hora(turno.horaFin()));
        datosSocio.setVisible(socio != null);
        datosSocio.setText(socio == null ? "" : "Socio: " + socio);
    }

    /**
     * Habilita o deshabilita el botón «Confirmar».
     *
     * <p>Casos de uso: CU-27, CU-28
     * @param habilitado true para habilitarlo
     */
    @Override
    public void habilitarConfirmacion(boolean habilitado) {
        confirmar.setEnabled(habilitado);
    }

    /**
     * Guarda la confirmación con los datos de la reserva, cierra el diálogo y dispara {@code DialogoResueltoEvento}
     * para que la vista anfitriona la anuncie (CU-27 paso 14, CU-28 paso 20).
     *
     * <p>Casos de uso: CU-27, CU-28
     * @param confirmacion texto de la confirmación que armó el presentador
     */
    @Override
    public void cerrarConExito(String confirmacion) {
        this.confirmacion = confirmacion;
        notificarResuelto();
    }

    /**
     * Devuelve la confirmación de la reserva registrada, que la vista anfitriona muestra al recibir {@code
     * DialogoResueltoEvento}.
     *
     * <p>Casos de uso: CU-27, CU-28
     * @return texto de la confirmación o {@code null} si la reserva no se registró
     */
    public String getConfirmacion() {
        return confirmacion;
    }
}
