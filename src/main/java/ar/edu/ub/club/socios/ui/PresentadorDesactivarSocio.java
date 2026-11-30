package ar.edu.ub.club.socios.ui;

import ar.edu.ub.club.compartido.dominio.ResultadoBaja;
import ar.edu.ub.club.compartido.excepciones.ConcurrenciaException;
import ar.edu.ub.club.compartido.excepciones.ErrorNegocio;
import ar.edu.ub.club.compartido.ui.FilaResumenReserva;
import ar.edu.ub.club.compartido.ui.OpcionSeleccion;
import ar.edu.ub.club.compartido.ui.PresentadorBase;
import ar.edu.ub.club.socios.aplicacion.ServicioSocios;
import com.vaadin.flow.spring.annotation.SpringComponent;
import com.vaadin.flow.spring.annotation.UIScope;
import java.util.List;
import java.util.function.Supplier;

/**
 * Presentador del diálogo P-09 (baja de socio en dos pasos, {@code est_dialogo_baja}): al abrir pide
 * {@code desactivarSocio(id, null, false)} y muestra las reservas futuras que se cancelarán y, si corresponde, el
 * selector de nuevo titular; al confirmar pide {@code desactivarSocio(id, idNuevoTitular, true)} y cierra con
 * éxito, lo que dispara {@code DialogoResueltoEvento} para que P-08 recargue la ficha.
 *
 * <p>Presentador del patrón MVP (Vista Pasiva): no usa tipos de Vaadin; llama a la fachada dentro de
 * {@code consultar(...)} y convierte con {@code FilaResumenReserva.desde(...)}.
 *
 * <p>Casos de uso: CU-03
 */
@SpringComponent
@UIScope
public class PresentadorDesactivarSocio extends PresentadorBase<PantallaDesactivarSocio> {

    /** Fachada de socios. */
    private final ServicioSocios servicioSocios;

    /** Socio que se da de baja. */
    private Long idSocio;

    /** Nombre del socio (para repetir el primer paso, CU-03 FA6). */
    private String nombre;

    /** DNI del socio (para repetir el primer paso, CU-03 FA6). */
    private String dni;

    /** Candidatos a nuevo titular recibidos de P-08 (sin los que la fachada rechazó). */
    private List<OpcionSeleccion> candidatosTitular = List.of();

    /**
     * Crea el presentador (inyección por constructor).
     *
     * <p>Casos de uso: ninguno (configuración)
     * @param servicioSocios fachada de socios
     */
    public PresentadorDesactivarSocio(ServicioSocios servicioSocios) {
        this.servicioSocios = servicioSocios;
    }

    /**
     * Primer paso (estado «ConsultandoAfectadas»): muestra el socio y pide
     * {@code ServicioSocios.desactivarSocio(idSocio, null, false)}, que sin confirmar siempre devuelve una baja
     * pendiente, y muestra {@code FilaResumenReserva.desde(...)} y los candidatos a titular (estado «Advertencia»;
     * P-63: no hay rama para una baja ya realizada). Si la fachada lanza
     * {@code ErrorNegocio} sin campo porque el socio ya está inactivo, muestra el mensaje y cierra el diálogo
     * ({@code cerrarConExito}), con lo que P-08 recarga la ficha y la muestra dada de baja (CU-03 FA1, 07A P-09).
     *
     * <p>Casos de uso: CU-03
     * @param idSocio socio
     * @param nombre apellido y nombre
     * @param dni documento
     * @param candidatosTitular integrantes que pueden reemplazarlo como titular (vacía si no corresponde)
     */
    public void alAbrir(Long idSocio, String nombre, String dni, List<OpcionSeleccion> candidatosTitular) {
        this.idSocio = idSocio;
        this.nombre = nombre;
        this.dni = dni;
        this.candidatosTitular = List.copyOf(candidatosTitular);
        consultarAfectadas();
    }

    /**
     * Segundo paso (estado «Confirmando»): {@code ServicioSocios.desactivarSocio(idSocio, idNuevoTitular, true)};
     * informa la baja y la cantidad de reservas canceladas y cierra con éxito ({@code DialogoResueltoEvento}). Un
     * {@code ErrorNegocio} deja el diálogo abierto con el mensaje (FA5). Si se había elegido un titular y la
     * fachada lo rechaza (FA6, «Nuevo titular no válido»), lo quita de los candidatos y vuelve a ejecutar el primer
     * paso para refrescar las reservas y el selector (02D CU-03 7.1: vuelve al paso 3). Un error sin campo (por
     * ejemplo, el socio fue dado de baja entretanto) también repite el primer paso, que cierra el diálogo (FA1).
     *
     * <p>Casos de uso: CU-03
     * @param idNuevoTitular nuevo titular elegido o {@code null}
     */
    public void alConfirmar(Long idNuevoTitular) {
        ErrorNegocio[] error = new ErrorNegocio[1];
        consultar(() -> registrandoError(() -> servicioSocios.desactivarSocio(idSocio, idNuevoTitular, true), error))
                .ifPresent(resultado -> {
                    pantalla.mostrarMensaje("Socio dado de baja. Reservas canceladas: "
                            + resultado.reservasAfectadas().size() + ".");
                    pantalla.cerrarConExito();
                });
        if (error[0] != null && (idNuevoTitular != null || error[0].getCampo() == null)) {
            candidatosTitular = candidatosTitular.stream()
                    .filter(c -> !c.id().equals(idNuevoTitular)).toList();
            consultarAfectadas();
        }
    }

    /**
     * Gancho de {@code PresentadorBase} ante {@code ConcurrenciaException} al confirmar (CU-03 FA7): muestra el
     * mensaje común «Los datos cambiaron mientras los editaba. Se vuelven a cargar.» y repite el primer paso, que
     * recarga las reservas afectadas y el selector de titular (o cierra el diálogo si el socio ya está inactivo).
     *
     * <p>Agregado en la versión 7.0 (02D_7.0 D-5): antes el mensaje prometía una recarga que no ocurría.
     *
     * <p>Casos de uso: CU-03
     * @param ex excepción de concurrencia
     */
    @Override
    protected void alConflicto(ConcurrenciaException ex) {
        super.alConflicto(ex);
        if (idSocio != null) {
            consultarAfectadas();
        }
    }

    /**
     * Primer paso de la baja con los datos guardados: muestra el socio y las reservas afectadas que devuelve la
     * fachada sin confirmar (siempre una baja pendiente), o cierra si el socio ya está inactivo (FA1).
     *
     * <p>Casos de uso: CU-03
     */
    private void consultarAfectadas() {
        pantalla.mostrarSocio(nombre, dni);
        ErrorNegocio[] error = new ErrorNegocio[1];
        consultar(() -> registrandoError(() -> servicioSocios.desactivarSocio(idSocio, null, false), error))
                .ifPresent(resultado -> pantalla.mostrarAfectadas(resultado.reservasAfectadas().stream()
                        .map(FilaResumenReserva::desde).toList(), candidatosTitular));
        if (error[0] != null && error[0].getCampo() == null) {
            pantalla.cerrarConExito();
        }
    }

    /**
     * Ejecuta la llamada a la fachada y, si lanza {@code ErrorNegocio}, lo guarda antes de relanzarlo para que
     * {@code PresentadorBase} lo muestre.
     *
     * <p>Casos de uso: CU-03
     * @param llamada llamada a la fachada
     * @param error arreglo de un elemento donde se guarda el error
     * @return el resultado de la baja
     */
    private static ResultadoBaja registrandoError(Supplier<ResultadoBaja> llamada, ErrorNegocio[] error) {
        try {
            return llamada.get();
        } catch (ErrorNegocio ex) {
            error[0] = ex;
            throw ex;
        }
    }
}
