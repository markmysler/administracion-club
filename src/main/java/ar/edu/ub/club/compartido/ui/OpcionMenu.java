package ar.edu.ub.club.compartido.ui;

import ar.edu.ub.club.compartido.seguridad.Permiso;

/**
 * Opción del menú lateral (record inmutable) que registra cada módulo con su {@code Menu<Módulo>}; el menú solo
 * muestra las opciones cuyo permiso tiene la cuenta.
 *
 * <p>Casos de uso: todos
 *
 * @param etiqueta texto visible
 * @param ruta ruta de la pantalla
 * @param permiso permiso necesario para verla
 * @param area agrupación en el menú
 * @param orden orden dentro del menú: valor único en todo el menú, por bloques de área (Inicio 1; Instalaciones
 *     10 a 13; Reservas 20 a 22; Mi club 30 y 31; Socios 40 a 42; Pagos 50 a 54; Administración 60 y 61;
 *     Reportes 70 y 71), para que el orden de las áreas no dependa del orden en que Spring inyecta los
 *     proveedores (P-46)
 */
public record OpcionMenu(String etiqueta, String ruta, Permiso permiso, String area, Integer orden) {
}
