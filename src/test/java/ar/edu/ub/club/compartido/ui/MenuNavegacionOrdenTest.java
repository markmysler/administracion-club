package ar.edu.ub.club.compartido.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import ar.edu.ub.club.accesos.dominio.Administrador;
import ar.edu.ub.club.accesos.dominio.EstadoCuenta;
import ar.edu.ub.club.accesos.ui.MenuAccesos;
import ar.edu.ub.club.agenda.ui.MenuAgenda;
import ar.edu.ub.club.compartido.seguridad.Autorizable;
import ar.edu.ub.club.compartido.seguridad.ControlAcceso;
import ar.edu.ub.club.compartido.seguridad.SesionActual;
import ar.edu.ub.club.configuracion.ui.MenuConfiguracion;
import ar.edu.ub.club.cuotas.ui.MenuCuotas;
import ar.edu.ub.club.grupos.ui.MenuGrupos;
import ar.edu.ub.club.pagos.ui.MenuPagos;
import ar.edu.ub.club.recursos.ui.MenuRecursos;
import ar.edu.ub.club.reportes.ui.MenuReportes;
import ar.edu.ub.club.reservas.ui.MenuReservas;
import ar.edu.ub.club.socios.dominio.Socio;
import ar.edu.ub.club.socios.ui.MenuSocios;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

/**
 * Prueba del orden del menú lateral (P-46): los valores de {@code OpcionMenu.orden} son únicos, y el orden de las
 * áreas y de las opciones no depende del orden en que se inyectan los {@code ProveedorOpcionesMenu}. El orden
 * esperado es el de los bocetos del 07A (Figura 29 para el socio; P-04 para el administrador).
 *
 * <p>Casos de uso: CU-11, CU-12
 */
class MenuNavegacionOrdenTest {

    /** Etiquetas del menú del socio en el orden de la Figura 29. */
    private static final List<String> MENU_SOCIO = List.of("Turnos disponibles", "Mis reservas", "Inicio",
            "Mi perfil", "Estado de cuenta", "Mis pagos y comprobantes");

    /** Etiquetas del menú del administrador en el orden del boceto de P-04. */
    private static final List<String> MENU_ADMINISTRADOR = List.of("Panel", "Deportes", "Canchas",
            "Disponibilidad del club", "Reglas de reserva", "Turnos disponibles", "Reservas del club", "Socios",
            "Categorías", "Grupos familiares", "Pagos y comprobantes", "Pago manual", "Medios de pago y pasarela",
            "Cuentas de acceso", "Configuración del club", "Uso de canchas", "Cuotas y deudores");

    /**
     * Proveedores de todos los módulos, en el orden alfabético de sus paquetes.
     *
     * <p>Casos de uso: CU-11, CU-12
     * @return proveedores
     */
    private static List<ProveedorOpcionesMenu> proveedores() {
        return List.of(new MenuAccesos(), new MenuAgenda(), new MenuConfiguracion(), new MenuCuotas(),
                new MenuGrupos(), new MenuPagos(), new MenuRecursos(), new MenuReportes(), new MenuReservas(),
                new MenuSocios());
    }

    /**
     * Etiquetas visibles para una cuenta con los proveedores en el orden dado.
     *
     * <p>Casos de uso: CU-11, CU-12
     * @param cuenta cuenta de la sesión
     * @param proveedores proveedores en el orden de inyección simulado
     * @return etiquetas en el orden del menú
     */
    private static List<String> etiquetas(Autorizable cuenta, List<ProveedorOpcionesMenu> proveedores) {
        SesionActual sesion = mock(SesionActual.class);
        when(sesion.autenticada()).thenReturn(true);
        when(sesion.cuenta()).thenReturn(cuenta);
        MenuNavegacion menu = new MenuNavegacion(proveedores, sesion, new ControlAcceso(),
                mock(AccionCierreSesion.class));
        return menu.opcionesVisibles().stream().map(OpcionMenu::etiqueta).toList();
    }

    /**
     * Ningún par de opciones comparte el valor de {@code orden}.
     *
     * <p>Casos de uso: CU-11, CU-12
     */
    @Test
    void losValoresDeOrdenSonUnicos() {
        Set<Integer> vistos = new HashSet<>();
        for (ProveedorOpcionesMenu proveedor : proveedores()) {
            for (OpcionMenu opcion : proveedor.opciones()) {
                assertTrue(vistos.add(opcion.orden()), "orden repetido: " + opcion);
            }
        }
    }

    /**
     * El menú del socio y el del administrador salen iguales con los proveedores en orden directo e inverso.
     *
     * <p>Casos de uso: CU-11, CU-12
     */
    @Test
    void elOrdenNoDependeDeLaInyeccion() {
        Socio socio = Socio.reconstituir(1L, "socio", "socio@club.test", "hash", EstadoCuenta.ACTIVA, 0, null,
                LocalDateTime.of(2026, 1, 1, 9, 0), "20000001", "N", "A", LocalDate.of(1990, 1, 1), null, null,
                LocalDate.of(2026, 1, 1));
        Administrador administrador = Administrador.reconstituir(2L, "admin", "admin@club.test", "hash",
                EstadoCuenta.ACTIVA, 0, null, LocalDateTime.of(2026, 1, 1, 9, 0), "N", "A");
        List<ProveedorOpcionesMenu> inverso = new ArrayList<>(proveedores());
        Collections.reverse(inverso);
        assertEquals(MENU_SOCIO, etiquetas(socio, proveedores()));
        assertEquals(MENU_SOCIO, etiquetas(socio, inverso));
        assertEquals(MENU_ADMINISTRADOR, etiquetas(administrador, proveedores()));
        assertEquals(MENU_ADMINISTRADOR, etiquetas(administrador, inverso));
    }
}
