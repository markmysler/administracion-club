package ar.edu.ub.club.grupos.ui;

import ar.edu.ub.club.compartido.ui.PresentadorBase;
import ar.edu.ub.club.grupos.aplicacion.CriterioBusquedaGrupo;
import ar.edu.ub.club.grupos.aplicacion.ServicioGruposFamiliares;
import ar.edu.ub.club.socios.aplicacion.CriterioBusquedaSocio;
import ar.edu.ub.club.socios.aplicacion.ServicioSocios;
import ar.edu.ub.club.socios.ui.FilaSocio;
import com.vaadin.flow.spring.annotation.SpringComponent;
import com.vaadin.flow.spring.annotation.UIScope;
import java.util.List;
import java.util.Optional;

/**
 * Presentador de P-11 (búsqueda de grupos y detalle del grupo familiar: integrantes, titular e importe de la
 * próxima cuota; acciones ver la ficha de un integrante (P-08), cambiar titular, quitar integrante y asociar un socio a este grupo, que abre P-12 con
 * el grupo preseleccionado como destino).
 *
 * <p>Presentador del patrón MVP (Vista Pasiva): no usa tipos de Vaadin; llama a las fachadas dentro de
 * {@code consultar(...)} y convierte con {@code FilaGrupo.desde}, {@code FichaGrupo.desde} y {@code FilaSocio.desde}.
 *
 * <p>Casos de uso: CU-07, CU-08, CU-09, CU-10
 */
@SpringComponent
@UIScope
public class PresentadorGrupoFamiliar extends PresentadorBase<PantallaGrupoFamiliar> {

    /** Fachada de grupos. */
    private final ServicioGruposFamiliares servicioGruposFamiliares;

    /** Fachada de socios (búsqueda del socio a asociar). */
    private final ServicioSocios servicioSocios;

    /** Grupo mostrado en el detalle. */
    private Long idGrupo;

    /** Última búsqueda de socios (para abrir P-12 con el nombre, el DNI y el grupo del socio elegido). */
    private List<FilaSocio> sociosEncontrados = List.of();

    /**
     * Crea el presentador (inyección por constructor).
     *
     * <p>Casos de uso: ninguno (configuración)
     * @param servicioGruposFamiliares fachada de grupos
     * @param servicioSocios fachada de socios
     */
    public PresentadorGrupoFamiliar(ServicioGruposFamiliares servicioGruposFamiliares, ServicioSocios servicioSocios) {
        this.servicioGruposFamiliares = servicioGruposFamiliares;
        this.servicioSocios = servicioSocios;
    }

    /**
     * {@code ServicioGruposFamiliares.buscarGrupos(new CriterioBusquedaGrupo(texto, null))} →
     * {@code FilaGrupo.desde(r)} → {@code mostrarGrupos}; sin coincidencias lo informa (CU-10 FA1); con un único
     * resultado además abre su detalle ({@code cargar}, 07A P-11). Cambio 7.0 (MODELO §12.4, punto 2): el texto debe
     * tener de 2 a 60 caracteres, como en CU-07 y CU-36; si no, marca el campo {@code texto} sin llamar a la fachada.
     *
     * <p>Casos de uso: CU-10
     * @param texto DNI o nombre de un integrante o del titular
     */
    public void alBuscarGrupo(String texto) {
        String buscado = texto == null ? "" : texto.strip();
        if (buscado.length() < 2 || buscado.length() > 60) {
            pantalla.marcarCampo("texto", PresentadorAsociarSocio.MENSAJE_TEXTO);
            return;
        }
        consultar(() -> servicioGruposFamiliares.buscarGrupos(new CriterioBusquedaGrupo(buscado, null)).stream()
                .map(FilaGrupo::desde).toList()).ifPresent(filas -> {
                    pantalla.mostrarGrupos(filas);
                    if (filas.isEmpty()) {
                        pantalla.mostrarMensaje("No hay grupos que coincidan con la búsqueda.");
                    } else if (filas.size() == 1) {
                        cargar(filas.get(0).idGrupo());
                    }
                });
    }

    /**
     * {@code ServicioGruposFamiliares.consultarGrupo(idGrupo)} → {@code FichaGrupo.desde(detalle)} →
     * {@code mostrarGrupo}.
     *
     * <p>Casos de uso: CU-08, CU-09, CU-10
     * @param idGrupo grupo
     */
    public void cargar(Long idGrupo) {
        this.idGrupo = idGrupo;
        consultar(() -> FichaGrupo.desde(servicioGruposFamiliares.consultarGrupo(idGrupo)))
                .ifPresent(pantalla::mostrarGrupo);
    }

    /**
     * Abre la ficha (P-08) del integrante elegido: {@code navegarA("socios/ficha/" + idSocio)} (CU-10 pasos 7 y 8,
     * CU-04).
     *
     * <p>Casos de uso: CU-04, CU-10
     * @param idSocio integrante elegido
     */
    public void alVerFicha(Long idSocio) {
        pantalla.navegarA("socios/ficha/" + idSocio);
    }

    /**
     * {@code ServicioGruposFamiliares.cambiarTitular(idGrupo, idNuevoTitular)} → {@code mostrarGrupo} (la vista ya
     * pidió la confirmación con {@code DialogoConfirmacion}). Si la fachada rechaza el cambio (por ejemplo, el
     * integrante fue desactivado o quitado entretanto), muestra el motivo y recarga el grupo para volver a ofrecer
     * la lista (CU-08 FA2, 07A P-11).
     *
     * <p>Casos de uso: CU-08
     * @param idNuevoTitular integrante elegido
     */
    public void alCambiarTitular(Long idNuevoTitular) {
        Optional<FichaGrupo> resultado = consultar(
                () -> FichaGrupo.desde(servicioGruposFamiliares.cambiarTitular(idGrupo, idNuevoTitular)));
        resultado.ifPresent(ficha -> {
            pantalla.mostrarGrupo(ficha);
            pantalla.mostrarMensaje("Titular cambiado: " + ficha.titular() + " es el responsable de la cuota.");
        });
        if (resultado.isEmpty()) {
            cargar(idGrupo);
        }
    }

    /**
     * {@code ServicioGruposFamiliares.quitarSocio(idGrupo, idSocio)} → {@code mostrarGrupo} (la vista ya pidió la
     * confirmación). Si la fachada lo rechaza (grupo unipersonal, socio que ya no pertenece o titular), muestra el
     * motivo y recarga el grupo (CU-09, 07A P-11).
     *
     * <p>Casos de uso: CU-09
     * @param idSocio integrante a quitar
     */
    public void alQuitar(Long idSocio) {
        Optional<FichaGrupo> resultado = consultar(
                () -> FichaGrupo.desde(servicioGruposFamiliares.quitarSocio(idGrupo, idSocio)));
        resultado.ifPresent(ficha -> {
            pantalla.mostrarGrupo(ficha);
            pantalla.mostrarMensaje("Integrante quitado: pasó a un grupo unipersonal propio.");
        });
        if (resultado.isEmpty()) {
            cargar(idGrupo);
        }
    }

    /**
     * {@code ServicioSocios.buscarSocios(criterio)} → {@code FilaSocio.desde} → {@code mostrarSocios} (búsqueda
     * del socio que se asociará a este grupo).
     *
     * <p>Casos de uso: CU-07
     * @param criterio texto y estado
     */
    public void alBuscarSocio(CriterioBusquedaSocio criterio) {
        consultar(() -> servicioSocios.buscarSocios(criterio).stream().map(FilaSocio::desde).toList())
                .ifPresent(filas -> {
                    this.sociosEncontrados = filas;
                    pantalla.mostrarSocios(filas);
                });
    }

    /**
     * Con la {@code FilaSocio} elegida abre P-12 con este grupo como destino:
     * {@code pantalla.abrirAsociacion(idSocio, nombre, dni, idGrupoActual, grupoActual, idGrupo)}; el texto del
     * grupo actual se arma con su titular ({@code consultarGrupo}).
     *
     * <p>Casos de uso: CU-07
     * @param idSocio socio elegido
     */
    public void alElegirSocioParaAsociar(Long idSocio) {
        Optional<FilaSocio> fila = sociosEncontrados.stream().filter(f -> f.id().equals(idSocio)).findFirst();
        if (fila.isEmpty()) {
            return;
        }
        FilaSocio socio = fila.get();
        String grupoActual = consultar(() -> FichaGrupo.desde(servicioGruposFamiliares.consultarGrupo(socio.idGrupo())))
                .map(f -> "Grupo " + f.id() + ": " + f.titular()).orElse("Grupo " + socio.idGrupo());
        pantalla.abrirAsociacion(idSocio, socio.apellido() + ", " + socio.nombre(), socio.dni(), socio.idGrupo(),
                grupoActual, idGrupo);
    }
}
