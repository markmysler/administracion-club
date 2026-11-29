package ar.edu.ub.club.socios.ui;

import java.util.Set;
import java.util.List;
import ar.edu.ub.club.socios.dominio.Socio;
import ar.edu.ub.club.accesos.dominio.EstadoCuenta;
import ar.edu.ub.club.compartido.ui.PresentadorBase;
import ar.edu.ub.club.socios.aplicacion.CriterioBusquedaSocio;
import ar.edu.ub.club.socios.aplicacion.ServicioSocios;
import com.vaadin.flow.spring.annotation.SpringComponent;
import com.vaadin.flow.spring.annotation.UIScope;

/**
 * Presentador de P-06 (listado y búsqueda de socios con acceso a la ficha y al alta).
 *
 * <p>Presentador del patrón MVP (Vista Pasiva): no usa tipos de Vaadin; llama a la fachada dentro de
 * {@code consultar(...)} y convierte con {@code FilaSocio.desde(...)}.
 *
 * <p>Casos de uso: CU-01, CU-02, CU-04
 */
@SpringComponent
@UIScope
public class PresentadorListadoSocios extends PresentadorBase<PantallaListadoSocios> {

    /** Fachada de socios. */
    private final ServicioSocios servicioSocios;

    /**
     * Último criterio de búsqueda (el presentador es de alcance de UI, por eso se conserva al volver desde la
     * ficha, 07A P-06). Inicialmente sin texto y con el estado «Activos».
     */
    private CriterioBusquedaSocio ultimoCriterio = criterioInicial();

    /**
     * Crea el presentador (inyección por constructor).
     *
     * <p>Casos de uso: ninguno (configuración)
     * @param servicioSocios fachada de socios
     */
    public PresentadorListadoSocios(ServicioSocios servicioSocios) {
        this.servicioSocios = servicioSocios;
    }

    /**
     * Carga de la vista: restablece en los campos el último criterio de búsqueda ({@code mostrarCriterio}; al
     * entrar por primera vez, sin texto y con el estado «Activos») y ejecuta la búsqueda con él (07A, P-06).
     *
     * <p>Casos de uso: CU-02, CU-04
     */
    public void alEntrar() {
        pantalla.mostrarCriterio(ultimoCriterio);
        alBuscar(ultimoCriterio);
    }

    /**
     * Guarda el criterio como último criterio de búsqueda y ejecuta {@code ServicioSocios.buscarSocios(criterio)}
     * → {@code FilaSocio.desde(socio)} → {@code mostrarSocios}; sin coincidencias informa el mensaje de CU-04 FA1.
     *
     * <p>Casos de uso: CU-02, CU-04
     * @param criterio texto y estado
     */
    public void alBuscar(CriterioBusquedaSocio criterio) {
        ultimoCriterio = criterio;
        consultar(() -> {
            List<Socio> socios = servicioSocios.buscarSocios(criterio);
            Set<Long> titulares = servicioSocios.titularesEntre(socios);
            return socios.stream().map(s -> FilaSocio.desde(s, titulares.contains(s.getId()))).toList();
        })
                .ifPresent(filas -> {
                    pantalla.mostrarSocios(filas);
                    if (filas.isEmpty()) {
                        pantalla.mostrarMensaje("No hay socios que coincidan con la búsqueda.");
                    }
                });
    }

    /**
     * Abre la ficha del socio elegido (P-08).
     *
     * <p>Casos de uso: CU-02, CU-04
     * @param idSocio socio elegido
     */
    public void alSeleccionar(Long idSocio) {
        pantalla.navegarA("socios/ficha/" + idSocio);
    }

    /**
     * Abre el formulario de alta (P-07).
     *
     * <p>Casos de uso: CU-01
     */
    public void alNuevo() {
        pantalla.navegarA("socios/formulario");
    }

    /**
     * Criterio inicial de P-06: sin texto y con el estado «Activos» ({@code EstadoCuenta.ACTIVA}, 07A).
     *
     * <p>Casos de uso: CU-02, CU-04
     * @return criterio inicial
     */
    private static CriterioBusquedaSocio criterioInicial() {
        CriterioBusquedaSocio criterio = new CriterioBusquedaSocio();
        criterio.setEstado(EstadoCuenta.ACTIVA);
        return criterio;
    }
}
