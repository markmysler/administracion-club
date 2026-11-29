package ar.edu.ub.club.socios.dominio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import ar.edu.ub.club.compartido.dominio.Dinero;
import ar.edu.ub.club.compartido.excepciones.ErrorNegocio;
import ar.edu.ub.club.socios.aplicacion.DatosSocio;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;

/**
 * Pruebas de las validaciones de los datos personales del socio que agregó la versión 7.0 (07A, P-07): nombre y
 * apellido con letras, espacios, apóstrofo y guion; teléfono con dígitos, espacios, «+» y guion; dirección de hasta
 * 150 caracteres.
 *
 * <p>Casos de uso: CU-01, CU-02
 */
class SocioValidacionesTest {

    /** Categoría activa. */
    private final CategoriaSocio categoria = CategoriaSocio.reconstituir(1L, "Activo", Dinero.de("10000"), true);

    /**
     * Datos válidos de un alta.
     *
     * <p>Casos de uso: CU-01
     * @return datos
     */
    private static DatosSocio datos() {
        DatosSocio datos = new DatosSocio();
        datos.setDni("30111222");
        datos.setNombre("María José");
        datos.setApellido("O'Neil-Pérez");
        datos.setFechaNacimiento(LocalDate.of(1995, 3, 4));
        datos.setTelefono("+54 11 4555-1234");
        datos.setDireccion("Av. Cabildo 1234");
        datos.setEmail("maria@club.test");
        datos.setUsername("maria.jose");
        return datos;
    }

    /**
     * Un nombre con letras acentuadas, espacios, apóstrofo y guion es válido, y el teléfono con «+», espacios y
     * guion también.
     *
     * <p>Casos de uso: CU-01
     */
    @Test
    void aceptaNombreYTelefonoConLosCaracteresPermitidos() {
        Socio socio = new Socio(datos(), categoria, "hash");
        assertEquals("María José", socio.getNombre());
        assertEquals("O'Neil-Pérez", socio.getApellido());
        assertEquals("+54 11 4555-1234", socio.getTelefono());
    }

    /**
     * Un nombre con dígitos («Ana3», el ejemplo de la guía de errores) se rechaza y marca el campo {@code nombre}.
     *
     * <p>Casos de uso: CU-01
     */
    @Test
    void rechazaNombreConDigitos() {
        DatosSocio datos = datos();
        datos.setNombre("Ana3");
        ErrorNegocio error = assertThrows(ErrorNegocio.class, () -> new Socio(datos, categoria, "hash"));
        assertEquals("nombre", error.getCampo());
    }

    /**
     * Un apellido de más de 60 caracteres se rechaza.
     *
     * <p>Casos de uso: CU-01, CU-02
     */
    @Test
    void rechazaApellidoDemasiadoLargo() {
        DatosSocio datos = datos();
        datos.setApellido("A".repeat(61));
        ErrorNegocio error = assertThrows(ErrorNegocio.class, () -> new Socio(datos, categoria, "hash"));
        assertEquals("apellido", error.getCampo());
    }

    /**
     * Un teléfono con letras se rechaza y marca el campo {@code telefono}.
     *
     * <p>Casos de uso: CU-01
     */
    @Test
    void rechazaTelefonoConLetras() {
        DatosSocio datos = datos();
        datos.setTelefono("11-4555-abcd");
        ErrorNegocio error = assertThrows(ErrorNegocio.class, () -> new Socio(datos, categoria, "hash"));
        assertEquals("telefono", error.getCampo());
    }

    /**
     * Un teléfono de más de 30 caracteres se rechaza.
     *
     * <p>Casos de uso: CU-01
     */
    @Test
    void rechazaTelefonoDemasiadoLargo() {
        DatosSocio datos = datos();
        datos.setTelefono("1".repeat(31));
        ErrorNegocio error = assertThrows(ErrorNegocio.class, () -> new Socio(datos, categoria, "hash"));
        assertEquals("telefono", error.getCampo());
    }

    /**
     * Una dirección de más de 150 caracteres se rechaza en la modificación (antes llegaba a la base y terminaba en
     * un error inesperado).
     *
     * <p>Casos de uso: CU-02
     */
    @Test
    void rechazaDireccionDemasiadoLargaAlModificar() {
        Socio socio = new Socio(datos(), categoria, "hash");
        DatosSocio cambios = datos();
        cambios.setDireccion("x".repeat(151));
        ErrorNegocio error = assertThrows(ErrorNegocio.class, () -> socio.actualizarDatos(cambios, categoria));
        assertEquals("direccion", error.getCampo());
    }
}
