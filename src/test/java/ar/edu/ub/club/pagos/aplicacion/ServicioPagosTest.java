package ar.edu.ub.club.pagos.aplicacion;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import ar.edu.ub.club.accesos.aplicacion.UsuarioActual;
import ar.edu.ub.club.accesos.dominio.Administrador;
import ar.edu.ub.club.accesos.dominio.Usuario;
import ar.edu.ub.club.auditoria.aplicacion.ServicioAuditoria;
import ar.edu.ub.club.compartido.dominio.Dinero;
import ar.edu.ub.club.compartido.dominio.Reloj;
import ar.edu.ub.club.compartido.excepciones.AccesoDenegadoException;
import ar.edu.ub.club.compartido.excepciones.ErrorNegocio;
import ar.edu.ub.club.compartido.persistencia.FachadaPersistencia;
import ar.edu.ub.club.compartido.seguridad.ControlAcceso;
import ar.edu.ub.club.compartido.seguridad.Permiso;
import ar.edu.ub.club.cuotas.aplicacion.ServicioCuotas;
import ar.edu.ub.club.cuotas.dominio.Cuota;
import ar.edu.ub.club.cuotas.dominio.EstadoCuota;
import ar.edu.ub.club.pagos.dominio.Comprobante;
import ar.edu.ub.club.pagos.dominio.ConfiguracionPasarela;
import ar.edu.ub.club.pagos.dominio.GeneradorComprobante;
import ar.edu.ub.club.pagos.dominio.MedioPago;
import ar.edu.ub.club.pagos.dominio.ModoPasarela;
import ar.edu.ub.club.pagos.dominio.PagoOnline;
import ar.edu.ub.club.pagos.dominio.ProcesadorPagoManual;
import ar.edu.ub.club.pagos.dominio.ProcesadorPagoOnline;
import ar.edu.ub.club.pagos.dominio.ResultadoPasarela;
import ar.edu.ub.club.pagos.integracion.MercadoPagoAdapter;
import ar.edu.ub.club.pagos.integracion.PasarelaPago;
import ar.edu.ub.club.pagos.persistencia.PagoPorReferenciaExterna;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Pruebas de {@code ServicioPagos.confirmarResultadoPasarela} sin base de datos: un pago aprobado sobre una cuota
 * ya pagada queda ACREDITADO y genera crédito (RN-21); sobre una cuota impaga queda APROBADO y la cuota PAGADA;
 * una notificación repetida no cambia nada (idempotencia); el vencimiento «Abandonado» (RN-22) con una transacción
 * por pago; el pago manual simultáneo (CU-36 FA8) y los permisos de {@code obtenerComprobante} y {@code
 * consultarMediosYPasarela}.
 *
 * <p>Casos de uso: CU-34, CU-35, CU-36, CU-37; tareas programadas: vencimiento de pagos online pendientes
 */
class ServicioPagosTest {

    /** Momento de prueba. */
    private static final LocalDateTime AHORA = LocalDateTime.of(2026, 11, 5, 10, 0);

    /** Fachada simulada. */
    private FachadaPersistencia fachada;

    /** Pasarela simulada. */
    private PasarelaPago pasarela;

    /** Generador de comprobantes simulado. */
    private GeneradorComprobante generador;

    /** Fachada de cuotas simulada. */
    private ServicioCuotas servicioCuotas;

    /** Auditoría simulada. */
    private ServicioAuditoria auditoria;

    /** Creador de pagos manuales simulado. */
    private ProcesadorPagoManual procesadorManual;

    /** Control de acceso simulado (por omisión no rechaza nada). */
    private ControlAcceso controlAcceso;

    /** Fachada bajo prueba. */
    private ServicioPagos servicio;

    /**
     * Arma la fachada con colaboradores simulados y la pasarela habilitada en modo SIMULADA.
     *
     * <p>Casos de uso: CU-35
     */
    @BeforeEach
    void preparar() {
        fachada = mock(FachadaPersistencia.class);
        pasarela = mock(PasarelaPago.class);
        generador = mock(GeneradorComprobante.class);
        servicioCuotas = mock(ServicioCuotas.class);
        auditoria = mock(ServicioAuditoria.class);
        Reloj reloj = new Reloj() {
            /**
             * Fecha fija.
             *
             * <p>Casos de uso: CU-35
             * @return fecha
             */
            @Override
            public LocalDate hoy() {
                return AHORA.toLocalDate();
            }

            /**
             * Momento fijo.
             *
             * <p>Casos de uso: CU-35
             * @return momento
             */
            @Override
            public LocalDateTime ahora() {
                return AHORA;
            }
        };
        when(fachada.get(ConfiguracionPasarela.ID_UNICO, ConfiguracionPasarela.class))
                .thenReturn(ConfiguracionPasarela.reconstituir(1L, "Mercado Pago", ModoPasarela.SIMULADA, true, false));
        procesadorManual = mock(ProcesadorPagoManual.class);
        controlAcceso = mock(ControlAcceso.class);
        servicio = new ServicioPagos(fachada, pasarela, mock(MercadoPagoAdapter.class), mock(ProcesadorPagoOnline.class),
                procesadorManual, generador, servicioCuotas, controlAcceso, auditoria, reloj,
                mock(UsuarioActual.class), "http://localhost:8080",
                new TransactionTemplate(mock(PlatformTransactionManager.class)));
    }

    /**
     * Pago online PENDIENTE (id 7) sobre una cuota del grupo 3 en el estado indicado.
     *
     * <p>Casos de uso: CU-35
     * @param estadoCuota código del estado de la cuota
     * @return el pago
     */
    private PagoOnline pagoSobreCuota(String estadoCuota) {
        Cuota cuota = Cuota.reconstituir(20L, 3L, "2026-11", Dinero.de("35000"), Dinero.cero(),
                LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 10), EstadoCuota.desdeCodigo(estadoCuota), List.of());
        PagoOnline pago = new PagoOnline(cuota, Dinero.de("35000"), UUID.randomUUID(), AHORA.minusMinutes(5));
        pago.asignarId(7L);
        return pago;
    }

    /**
     * Configura la pasarela y la consulta por referencia para devolver el resultado y el pago.
     *
     * <p>Casos de uso: CU-35
     * @param pago pago guardado
     * @param estado estado que informa la pasarela
     */
    private void pasarelaInforma(PagoOnline pago, String estado) {
        when(pasarela.obtenerResultado("SIM-1"))
                .thenReturn(new ResultadoPasarela("SIM-1", pago.getReferenciaExterna(), estado, Dinero.de("35000"), null));
        doReturn(Optional.of(pago)).when(fachada).buscarUno(any(PagoPorReferenciaExterna.class));
    }

    /**
     * Pago aprobado sobre una cuota ya pagada: ACREDITADO, constancia y crédito a favor del grupo (RN-21).
     *
     * <p>Casos de uso: CU-35
     */
    @Test
    void aprobadoSobreCuotaPagadaQuedaAcreditado() {
        PagoOnline pago = pagoSobreCuota("PAGADA");
        pasarelaInforma(pago, ResultadoPasarela.APROBADO);
        servicio.confirmarResultadoPasarela("SIM-1");
        assertEquals("ACREDITADO", pago.getEstado().codigo());
        assertEquals("SIM-1", pago.getIdPagoPasarela());
        verify(generador).generar(pago);
        verify(servicioCuotas).registrarCredito(3L, Dinero.de("35000"), 7L);
        verify(auditoria).registrar(eq(null), eq("PAGO_ACREDITADO"), eq("Pago"), eq(7L), anyString());
    }

    /**
     * Pago aprobado sobre una cuota impaga: APROBADO, cuota PAGADA, comprobante y sin crédito.
     *
     * <p>Casos de uso: CU-35
     */
    @Test
    void aprobadoSobreCuotaImpagaQuedaAprobado() {
        PagoOnline pago = pagoSobreCuota("VENCIDA");
        pasarelaInforma(pago, ResultadoPasarela.APROBADO);
        servicio.confirmarResultadoPasarela("SIM-1");
        assertEquals("APROBADO", pago.getEstado().codigo());
        assertEquals("PAGADA", pago.getCuota().getEstado().codigo());
        verify(generador).generar(pago);
        verify(servicioCuotas, never()).registrarCredito(anyLong(), any(), anyLong());
    }

    /**
     * Una notificación repetida sobre un pago ya aprobado no cambia nada (idempotencia).
     *
     * <p>Casos de uso: CU-35
     */
    @Test
    void notificacionRepetidaNoCambiaNada() {
        PagoOnline pago = pagoSobreCuota("PENDIENTE");
        pago.aprobar(AHORA);
        pasarelaInforma(pago, ResultadoPasarela.APROBADO);
        servicio.confirmarResultadoPasarela("SIM-1");
        verify(generador, never()).generar(any());
        verify(fachada, never()).put(any());
    }

    /**
     * Rechazo de la pasarela: el pago queda RECHAZADO y la cuota sigue impaga.
     *
     * <p>Casos de uso: CU-35
     */
    @Test
    void rechazado() {
        PagoOnline pago = pagoSobreCuota("PENDIENTE");
        pasarelaInforma(pago, ResultadoPasarela.RECHAZADO);
        servicio.confirmarResultadoPasarela("SIM-1");
        assertEquals("RECHAZADO", pago.getEstado().codigo());
        assertEquals("PENDIENTE", pago.getCuota().getEstado().codigo());
    }

    /**
     * Un pago pendiente de más de 24 horas sin resultado en la pasarela vence con motivo «Abandonado» (RN-22).
     *
     * <p>Casos de uso: tareas programadas: vencimiento de pagos online pendientes
     */
    @Test
    void vencePendienteAbandonado() {
        PagoOnline pago = pagoSobreCuota("PENDIENTE");
        doReturn(List.of(pago)).when(fachada).buscar(any());
        doReturn(Optional.of(pago)).when(fachada).buscarUno(any(PagoPorReferenciaExterna.class));
        assertEquals(1, servicio.vencerPagosPendientes(AHORA));
        assertEquals("VENCIDO", pago.getEstado().codigo());
        assertEquals("Abandonado", pago.getMotivoRechazo());
        verify(pasarela).obtenerResultadoPorReferencia(pago.getReferenciaExterna());
    }

    /**
     * Un pago pendiente sin {@code idPagoPasarela} se consulta a la pasarela por su referencia externa; si ya fue
     * aprobado, se procesa como una confirmación normal y no vence (CU-35 FA8).
     *
     * <p>Casos de uso: CU-35; tareas programadas: vencimiento de pagos online pendientes
     */
    @Test
    void pendienteAprobadoEnLaPasarelaNoVence() {
        PagoOnline pago = pagoSobreCuota("PENDIENTE");
        doReturn(List.of(pago)).when(fachada).buscar(any());
        doReturn(Optional.of(pago)).when(fachada).buscarUno(any(PagoPorReferenciaExterna.class));
        when(pasarela.obtenerResultadoPorReferencia(pago.getReferenciaExterna())).thenReturn(new ResultadoPasarela(
                "SIM-2", pago.getReferenciaExterna(), ResultadoPasarela.APROBADO, Dinero.de("35000"), null));
        assertEquals(0, servicio.vencerPagosPendientes(AHORA));
        assertEquals("APROBADO", pago.getEstado().codigo());
        assertEquals("SIM-2", pago.getIdPagoPasarela());
        assertEquals("PAGADA", pago.getCuota().getEstado().codigo());
        verify(generador).generar(pago);
        verify(pasarela, never()).obtenerResultado(any());
    }

    /**
     * Cada pago se procesa en su propia transacción: si guardar el primero falla, el error se registra y el segundo
     * vence igual (P-48).
     *
     * <p>Casos de uso: tareas programadas: vencimiento de pagos online pendientes
     */
    @Test
    void unPagoQueFallaNoImpideVencerLosDemas() {
        PagoOnline falla = pagoSobreCuota("PENDIENTE");
        PagoOnline vence = pagoSobreCuota("PENDIENTE");
        vence.asignarId(8L);
        pendientes(falla, vence);
        doThrow(new IllegalStateException("falla de base de datos")).when(fachada).put(falla);
        assertEquals(1, servicio.vencerPagosPendientes(AHORA));
        assertEquals("VENCIDO", vence.getEstado().codigo());
        verify(auditoria).registrar(eq(null), eq("VENCIMIENTO"), eq("Pago"), eq(8L), anyString());
        verify(auditoria, never()).registrar(eq(null), eq("VENCIMIENTO"), eq("Pago"), eq(7L), anyString());
    }

    /**
     * Si al volver a leer el pago con bloqueo ya no está Pendiente (una notificación lo resolvió entretanto), no se
     * vence ni se cuenta.
     *
     * <p>Casos de uso: tareas programadas: vencimiento de pagos online pendientes
     */
    @Test
    void pagoResueltoEntretantoNoVence() {
        PagoOnline pago = pagoSobreCuota("PENDIENTE");
        doReturn(List.of(pago)).when(fachada).buscar(any());
        PagoOnline releido = pagoSobreCuota("PENDIENTE");
        releido.aprobar(AHORA);
        doReturn(Optional.of(releido)).when(fachada).buscarUno(any(PagoPorReferenciaExterna.class));
        assertEquals(0, servicio.vencerPagosPendientes(AHORA));
        verify(fachada, never()).put(any());
    }

    /**
     * CU-36 FA8 (P-24): si el índice único rechaza el pago porque otro operador pagó la misma cuota, la fachada
     * informa «La cuota ya fue pagada.».
     *
     * <p>Casos de uso: CU-36
     */
    @Test
    void pagoManualSimultaneoInformaCuotaPagada() {
        MedioPago medio = new MedioPago("Efectivo");
        medio.cambiarHabilitado(true);
        Cuota cuota = pagoSobreCuota("PENDIENTE").getCuota();
        when(fachada.get(5L, MedioPago.class)).thenReturn(medio);
        when(fachada.get(20L, Cuota.class)).thenReturn(cuota);
        when(procesadorManual.registrar(any(), any())).thenThrow(new IllegalStateException("Error de base de datos",
                new SQLException("duplicate key value violates unique constraint", "23505")));
        ErrorNegocio error = assertThrows(ErrorNegocio.class,
                () -> servicio.registrarPagoManual(mock(Administrador.class), 20L, 5L, Dinero.de("35000")));
        assertEquals(ServicioPagos.MENSAJE_CUOTA_PAGADA, error.getMensaje());
        assertEquals("La cuota ya fue pagada.", error.getMensaje());
    }

    /**
     * P-50: sin {@code CONSULTAR_PAGOS_CLUB} ni {@code CONSULTAR_PAGOS_PROPIOS} se rechaza antes de leer el
     * comprobante.
     *
     * <p>Casos de uso: CU-37
     */
    @Test
    void comprobanteSinPermisoNoSeLee() {
        doThrow(new AccesoDenegadoException("sin permiso")).when(controlAcceso)
                .verificar(any(), eq(Permiso.CONSULTAR_PAGOS_PROPIOS));
        assertThrows(AccesoDenegadoException.class, () -> servicio.obtenerComprobante(mock(Usuario.class), 9L));
        verify(fachada, never()).get(anyLong(), eq(Comprobante.class));
    }

    /**
     * P-51: {@code consultarMediosYPasarela} exige {@code CONFIGURAR_PAGOS}; {@code REGISTRAR_PAGO_MANUAL} ya no
     * alcanza (CU-36 usa {@code listarMediosHabilitados}).
     *
     * <p>Casos de uso: CU-34
     */
    @Test
    void mediosYPasarelaExigeConfigurarPagos() {
        when(controlAcceso.tienePermiso(any(), eq(Permiso.REGISTRAR_PAGO_MANUAL))).thenReturn(true);
        doThrow(new AccesoDenegadoException("sin permiso")).when(controlAcceso)
                .verificar(any(), eq(Permiso.CONFIGURAR_PAGOS));
        assertThrows(AccesoDenegadoException.class, () -> servicio.consultarMediosYPasarela());
        verify(fachada, never()).buscar(any());
    }

    /**
     * Configura la consulta de pagos pendientes y la relectura con bloqueo, en el mismo orden.
     *
     * <p>Casos de uso: tareas programadas: vencimiento de pagos online pendientes
     * @param primero primer pago pendiente
     * @param segundo segundo pago pendiente
     */
    private void pendientes(PagoOnline primero, PagoOnline segundo) {
        doReturn(List.of(primero, segundo)).when(fachada).buscar(any());
        doReturn(Optional.of(primero), Optional.of(segundo)).when(fachada).buscarUno(any(PagoPorReferenciaExterna.class));
    }
}
