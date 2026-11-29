package ar.edu.ub.club.socios.ui;

import ar.edu.ub.club.compartido.ui.PresentadorBase;
import ar.edu.ub.club.socios.aplicacion.ServicioSocios;
import ar.edu.ub.club.socios.aplicacion.SocioActual;
import com.vaadin.flow.spring.annotation.SpringComponent;
import com.vaadin.flow.spring.annotation.UIScope;

/**
 * Presentador de P-05 (inicio del socio): resumen de la cuota vigente, próximas reservas y accesos a reservar y
 * pagar. Obtiene la cuenta con {@code socioActual.obtener()} (RN-20: la vista nunca envía la identidad).
 *
 * <p>Presentador del patrón MVP (Vista Pasiva): no usa tipos de Vaadin, llama a la fachada dentro de
 * {@code consultar(...)} y convierte el resultado con {@code ResumenPerfil.desde(...)}.
 *
 * <p>Casos de uso: CU-05, CU-29
 */
@SpringComponent
@UIScope
public class PresentadorInicioSocio extends PresentadorBase<PantallaInicioSocio> {

    /** Aviso de cuota vencida de P-05 (07A, RN-11). */
    static final String AVISO_CUOTA_VENCIDA =
            "Su grupo tiene una cuota vencida: no podrá registrar reservas nuevas hasta pagarla";

    /** Fachada de socios. */
    private final ServicioSocios servicioSocios;

    /** Socio de la sesión. */
    private final SocioActual socioActual;

    /**
     * Crea el presentador (inyección por constructor).
     *
     * <p>Casos de uso: ninguno (configuración)
     * @param servicioSocios fachada de socios
     * @param socioActual socio de la sesión
     */
    public PresentadorInicioSocio(ServicioSocios servicioSocios, SocioActual socioActual) {
        this.servicioSocios = servicioSocios;
        this.socioActual = socioActual;
    }

    /**
     * Carga el resumen: {@code ServicioSocios.consultarPerfilPropio(socioActual.obtener())} →
     * {@code ResumenPerfil.desde(perfil)} (hasta 5 próximas reservas) → {@code mostrarResumen}. Si la cuota vigente
     * está VENCIDA muestra el aviso «Su grupo tiene una cuota vencida: no podrá registrar reservas nuevas hasta
     * pagarla» (07A P-05, RN-11).
     *
     * <p>Casos de uso: CU-05
     */
    public void cargar() {
        consultar(() -> ResumenPerfil.desde(servicioSocios.consultarPerfilPropio(socioActual.obtener())))
                .ifPresent(resumen -> {
                    pantalla.mostrarResumen(resumen);
                    if (resumen.cuotaVigente() != null && "VENCIDA".equals(resumen.cuotaVigente().estado())) {
                        pantalla.mostrarError(AVISO_CUOTA_VENCIDA);
                    }
                });
    }

    /**
     * Va a la grilla de turnos disponibles (CU-26/CU-27).
     *
     * <p>Casos de uso: CU-05, CU-27
     */
    public void alReservar() {
        pantalla.navegarA("turnos");
    }

    /**
     * Va al estado de cuenta del grupo (P-25, CU-35).
     *
     * <p>Casos de uso: CU-05, CU-35
     */
    public void alPagar() {
        pantalla.navegarA("estado-cuenta");
    }
}
