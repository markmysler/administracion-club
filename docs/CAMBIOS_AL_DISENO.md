# Cambios y precisiones respecto del diseño 6.0 y 7.0

Registro de todo lo que la implementación tuvo que cambiar, agregar o precisar respecto de los documentos de la
versión 6.0 (MODELO §11, 07B, 07C, 06, 08 y el modelo global). Sirve para actualizar la documentación y que vuelva a
coincidir con el código. Cada fila indica el documento afectado y el tipo: **Cambio** (el código difiere del diseño),
**Agregado** (el diseño no lo tenía) o **Precisión** (el diseño callaba y se eligió la opción más simple).

## Núcleo compartido, infraestructura y base de datos

| # | Tipo | Elemento | Diseño | Implementación | Motivo | Documentos a actualizar |
|---|---|---|---|---|---|---|
| G-1 | Cambio | Versión de Vaadin | Vaadin Flow 24 | Vaadin 24.9.10, solo `vaadin-core` + `vaadin-spring` | Las versiones 24.9.30+ y 24.10.x son de mantenimiento extendido comercial y piden licencia; el starter completo incluye componentes comerciales | 04B (D-09), 11.2 |
| G-2 | Cambio | `ControlAcceso` | Interfaz | Clase concreta (`@Component`) con `verificar` y `tienePermiso` | El modelo no nombra ninguna implementación; una sola clase es lo más simple | Modelo global, 07B (compartido.seguridad) |
| G-3 | Agregado | `RelojSistema` (compartido.dominio) y bean en `ConfiguracionAplicacion` | Solo la interfaz `Reloj` | Implementación sobre `Clock` en la zona America/Argentina/Buenos_Aires | Hace falta una implementación concreta | Modelo global, 07B |
| G-4 | Agregado | Operaciones de `Dinero` | Solo atributo `moneda` (y monto implícito) | `monto: BigDecimal`, `moneda`; `de`, `cero`, `sumar`, `restar`, `minimo`, `esMayorQue`, `esCero`, `esPositivo`, `esNegativo`, `getMonto`, `compareTo` | El diseño usa importes pero no define sus operaciones | Modelo global, 07B (compartido.dominio) |
| G-5 | Cambio | `ResumenReserva`, `ResultadoBaja` | Clases con atributos | `record` (más `ResultadoBaja.pendiente(...)` y `ResultadoBaja.realizada(...)`) | Objetos de datos inmutables sin comportamiento | Modelo global, 07B |
| G-6 | Cambio | `FachadaPersistencia.brokerDe` | Visibilidad de paquete (`~`) | Pública | `BrokerReserva` (otro paquete) la usa para materializar socio y cancha desde el JOIN, como indica 11.8.3 | 11.8.1, 07C |
| G-7 | Agregado | `BrokerBaseDatos.ejecutarActualizacion(sql, parametros)` (protegido final) | — | Ejecuta un INSERT/UPDATE/DELETE con la conexión de la transacción | Lo usan los ganchos `guardarPartes`/`borrarPartes` (tablas hijas, `dia_atencion`, `item_cuota`) | 11.8.1, 07C |
| G-8 | Precisión | SQL de brokers y consultas | `"WHERE <alias>.clave = ?"` | Las columnas se califican con el nombre de la tabla, sin alias (`WHERE reserva.fecha = ?`); `consultaBase()` por omisión `SELECT * FROM <tabla>` | Los objetos consulta tienen que conocer el calificador de columnas | 11.8.1, 07C |
| G-9 | Precisión | `aParametro` | Dinero, DateTime, enumerado, estado | Además: entidad persistente → su id; los estados se reconocen por su método `codigo()` | Simplifica `valoresInsercion` | 11.8.1 |
| G-10 | Precisión | `MapaIdentidad` | Uno por transacción | La clave del recurso es el `ConnectionHolder` de la transacción (cada `REQUIRES_NEW` tiene su mapa); las claves numéricas se normalizan a `Long` | Filas únicas con `SMALLINT` y transacciones anidadas | 11.8.2, 07C |
| G-11 | Precisión | Traducción de errores SQL | 23P01 → `ErrorNegocio` | 23P01 → `ErrorNegocio("El turno ya fue reservado; elija otro turno.")`; el resto → `IllegalStateException` | — | 07C (5.1) |
| G-12 | Cambio | `ck_grupo_titular_vigente` | Restricción diferible (alta: grupo antes que socio) | CHECK no diferible (PostgreSQL no admite CHECK diferibles): el grupo se inserta no vigente / sin titular, luego el socio y luego se actualiza el grupo | Limitación de PostgreSQL | 07C (grupo_familiar, ciclo de vida), SD de CU-01 |
| G-13 | Cambio | Usuarios de base | Usuario de migración y usuario de aplicación separados | Un solo usuario (`club`) | Simplicidad del entorno de demostración | 07C (Flyway), 04B |
| G-14 | Agregado | `V8__datos_demo.sql` | Plan V1–V7 | Migración de datos de demostración | Requisito de la demostración | 07C (plan de Flyway) |
| G-15 | Agregado | Zona horaria de la JVM | — | `AplicacionClub.main` fija America/Argentina/Buenos_Aires; pruebas con `-Duser.timezone` | Windows informa el alias «America/Buenos_Aires», que PostgreSQL 16 rechaza | 04B / 09 (despliegue) |
| G-16 | Precisión | URL JDBC | — | `stringtype=unspecified` (JSONB y UUID desde texto); las consultas arman el WHERE solo con los filtros no nulos | Evitar conversiones manuales | 07C |
| G-17 | Agregado | `DialogoBase.notificarResuelto()` y `addListener` público | `addListener(tipo, oyente)` | Además `notificarResuelto()` cierra y dispara `DialogoResueltoEvento` | Disparo del evento desde las subclases | 11.4.2, 07B |
| G-18 | Agregado | `FormularioEntidad.tieneCampo(campo)` | — | Indica si existe un campo vinculado a la propiedad | `VistaBase.marcarCampo` decide entre marcar el campo o mostrar el error general | 11.4.3, 07B |
| G-19 | Agregado | `FilaResumenReserva.comoTexto()`, `OpcionSeleccion.toString()` | — | Texto de una línea para advertencias y combos | Presentación | 11.6.1 |
| G-20 | Precisión | `MenuNavegacion` | Componente | Bean de Spring de alcance prototipo; el menú se reconstruye en cada navegación (`DisposicionPrincipal.afterNavigation`) | La cuenta puede cambiar en la misma UI | 11.4.1 |
| G-21 | Precisión | `VistaProtegida` | `sesionActual`, `controlAcceso` protegidos | Inyectados por Spring en los atributos (`@Autowired`) para no obligar a cada vista a pasarlos al constructor | Simplicidad | 11.4.2 |
| G-22 | Agregado | Getters y setters | No figuran en el modelo | Getters en entidades y objetos de datos; getters, setters y constructor vacío en los `Datos*`/`Filtro*`/`Criterio*` | Acceso a los atributos privados; requisito del `Binder` de Vaadin | Modelo global (nota general) |
| G-23 | Cambio | `AlmacenTokensSesionPersistente.updateToken` | `fecha: Date` | `java.util.Date` (no `LocalDate`) | Es la firma de `PersistentTokenRepository` de Spring Security | Modelo global |
| G-24 | Cambio | `ServicioAgenda.consultarReglas()` | Permiso CONFIGURAR_AGENDA (07B) | Sin permiso específico (cuenta autenticada) | Contradicción del diseño: sec_cu26/sec_cu29 la llaman desde pantallas del socio (P-19, P-21), que no tienen ese permiso | 07B (agenda.aplicacion), 06 |
| G-25 | Cambio | Constructor de `FachadaPersistencia` | `(brokers, proveedor)` | `(brokers, proveedor, gestorTransacciones: PlatformTransactionManager)`; cada operación (`get`, `put`, `eliminar`, `buscar`, `contar`) se une a la transacción en curso o, si no hay, abre una para esa llamada | Las lecturas fuera de transacción (proxies recorridos por un presentador, sesión de Spring Security) creaban un mapa de identidad por conexión y la asociación circular socio → grupo → titular agotaba el pool | 11.8.1, 11.8.2, 07C |
| G-26 | Precisión | `MenuNavegacion.alCerrarSesion` | `cierreSesion.cerrarSesion(); setLocation("inicio-sesion")` | Primero `setLocation`, luego `cerrarSesion()` | Al invalidar la sesión `UI.getCurrent()` ya no existe | 11.4.1, sec_cu12 |
| G-27 | Agregado | `PlanificadorSesiones` (accesos.aplicacion) con `eliminarTokensVencidos()` (todos los días a las 03:00) | `AlmacenTokensSesionPersistente.eliminarVencidos(ahora)` y `TokensSesionVencidos` sin ninguna tarea que los use | Tarea programada que llama a `eliminarVencidos(reloj.ahora())` | Sin ella la tabla `token_sesion_persistente` acumula los tokens vencidos | 07B (accesos.aplicacion), MODELO §11 (tareas programadas), 08 (nuevo `sec_tmp_tokens_vencidos`), modelo global |
| G-28 | Cambio (eliminado) | Objetos consulta `ReservasQueSeSuperponen`, `ReservasVigentesDeSocio` | Consultas 32 y 33 (11.8.4) para `ValidadorTurnoLibre` y `ValidadorLimiteReservas` (11.8.5) | Eliminadas: la fábrica de la cadena usa `ConsultaTurnosOcupados` y `ReservasFuturasDeSocio` | Sin uso (análisis de código no usado) | MODELO §11.8.4 y §11.8.5, 07C, 06, modelo global |
| G-29 | Cambio (eliminado) | `DeportesActivos`, `CanchasActivasDeDeporte` | Consultas 23 y 26 | Eliminadas: CU-26 usa `CanchasDeDeporte` + `estaDisponibleParaReservar()` como `sec_cu26_p2` | Sin uso | MODELO §11.8.4 y §11.8.5, 07C, modelo global |
| G-30 | Cambio (eliminado) | `NotificacionesFallidas`, `CuotaDeGrupoYPeriodo`, `PagoPorIdPasarela`, `RegistrosDeEntidad` | Consultas 45, 48, 55 y 46 | Eliminadas: ningún caso de uso reenvía notificaciones ni muestra el historial de auditoría; la emisión usa `GruposVigentesSinCuota` y la restricción UNIQUE; el webhook usa `PagoPorReferenciaExterna` | Sin uso | MODELO §11.8.4 y §11.8.5, 07C, modelo global (total de consultas 71 → 63) |
| G-31 | Cambio (eliminado) | `TablaDatos.filaSeleccionada()`, `FiltroFechas.alCambiar(oyente)` | Métodos de 11.4.3 | Eliminados: las tablas usan columnas de acción y los filtros se aplican con el botón | Sin uso | MODELO §11.4.3, 07B (compartido.ui), modelo global |
| G-32 | Cambio (eliminado) | `ServicioAuditoria.consultarHistorial`, `PasarelaSimuladaAdapter.getUrlWebhook` (y su atributo `urlWebhook`), `TokenSesionPersistente.getPersistido` | Agregados de la implementación (no estaban en el diseño) | Eliminados | Sin uso | — (no figuran en el diseño) |
| G-33 | Agregado | `ServicioSocios.listarCategoriasActivas()` | P-07 usaba `listarCategorias()` y filtraba | Nuevo método con el objeto consulta `CategoriasActivas`; P-07 lo usa (y agrega la categoría actual del socio si está inactiva) | Usar la consulta que el diseño prevé para P-07 | 07B (socios.aplicacion, P-07), MODELO §11.5.2 fila P-07, sec_cu01/sec_cu02 |
| G-34 | Agregado | `ServicioPagos.listarMediosHabilitados()` (permiso REGISTRAR_PAGO_MANUAL) | P-30 usaba `consultarMediosYPasarela()` y filtraba | Nuevo método con `MediosPagoHabilitados`; P-30 lo usa | Usar la consulta que el diseño prevé para CU-36 | 07B (pagos.aplicacion, P-30), MODELO §11.5.2 fila P-30, sec_cu36_p1 |
| G-35 | Precisión | Carga paginada en P-22 y P-28 | `TablaDatos.mostrarPaginado` sin uso | P-22 usa `mostrarPaginado` y P-28 un `CallbackDataProvider`: la grilla pide solo las filas visibles (la fachada sigue devolviendo la lista filtrada) | Usar el componente del diseño | 07B (P-22, P-28) |
| G-36 | Precisión | Gancho `BrokerBaseDatos.aParametro` | Gancho del Template Method | Cada broker vincula sus parámetros pasando por `aParametro` (antes se llamaba a la conversión estática) | El gancho queda activo y redefinible | 11.8.1, 07C |
| G-37 | Precisión | `SesionUsuario.nombreVisible` | Se arma en `sec_cu11_p3` | `PresentadorInicioSesion` saluda «Bienvenido/a, {nombre}» al ingresar | El dato no se usaba | 07B (P-01), sec_cu11_p1 |
| G-38 | Precisión | `Comprobante.esConstanciaAcreditacion()` | — | `DetalleComprobante.desde` lo usa para el tipo de documento | Evitar repetir la condición | 11.6.1 (DetalleComprobante) |

## Cambios de los módulos

Tablas copiadas de las notas de implementación de cada módulo.

### Módulo accesos, auditoría y configuración

| Tipo (Cambio/Agregado/Precisión) | Elemento | Qué dice el diseño | Qué hace el código | Motivo | Documentos a actualizar |
|---|---|---|---|---|---|
| Agregado | `Usuario()` protegido, `Usuario(username, email, passwordHash)` protegido, `restaurarDatosAcceso(id, username, email, passwordHash, estado, intentosFallidos, bloqueadoHasta, fechaCreacion)` protegido | Sin constructores | Constructores para alta (ACTIVA, 0 intentos, fechaCreacion = ahora) y reconstitución desde las subclases | Atributos privados y subclases en otros paquetes (Socio) | 07B (Usuario), modelo global |
| Agregado | `Usuario.INTENTOS_MAXIMOS = 5`, `Usuario.DURACION_BLOQUEO = 15 min` (public static final) | «PoliticaBloqueo» nombrada como regla, sin clase | Constantes en `Usuario` | PoliticaBloqueo no es clase en el modelo | 07B, MODELO §11 |
| Precisión | `Usuario.registrarIntentoFallido` | Incrementa; al quinto bloquea | Si ya había 5 (bloqueo vencido) recomienza en 1 | CHECK `intentos_fallidos BETWEEN 0 AND 5` | 07B, 06 (est_cuenta) |
| Cambio | `Usuario.tipoCuenta()` | Descrito como abstracto, esqueleto concreto | `abstract` | Lo redefinen Socio y Administrador | modelo global |
| Precisión | `Usuario.nombreCompleto()` | Descrito como abstracto | Concreto (devuelve username); Administrador y Socio lo redefinen | El esqueleto de Socio no lo declaraba | 07B, modelo global |
| Agregado | `Administrador.nombreCompleto()` (redefinición), constructor privado vacío | No listado en Administrador | "Apellido, Nombre" | Polimorfismo de nombreCompleto | 07B |
| Agregado | `TokenSesionPersistente(serie, usuario, tokenHash, ahora)`, `rotar(nuevoHash, ahora)`, `marcarPersistido()`, `esNuevo()` redefinido, `VIGENCIA = 30 días` | 07C nombra `rotar` y `marcarPersistido`; el modelo solo `reconstituir`/`restaurarAsociaciones` | Implementados | Emisión, rotación y clave natural | modelo global, 07B |
| Agregado | `RegistroAuditoria(usuario, fechaHora, accion, entidad, idEntidad, detalle)` | Solo `reconstituir` | Constructor público | `ServicioAuditoria.registrar` crea registros | modelo global, 07C |
| Agregado | `ServicioAuditoria.consultarHistorial(entidad, id)` | 07C documenta `RegistrosDeEntidad` sin método de fachada | Consulta de solo lectura | Uso de la consulta del diseño | 07B |
| Precisión | `ServicioAuditoria.registrar` | Propagación MANDATORY | `@Transactional(propagation = MANDATORY)` | — | — |
| Cambio | `ConfiguracionClub.ID_UNICO` | `Long {static}`; esqueleto de instancia | `public static final Long ID_UNICO = 1L` | Acordado con el integrador | — |
| Agregado | `ConfiguracionClub.actualizar(nombre, direccion, telefono, email)` | «la fachada actualiza sus atributos» | Método de la entidad | Atributos privados | 07B, modelo global |
| Agregado | `SesionUsuario.agregarTokenPersistente(valorCookie)` | Mensaje «agrega el token persistente» (sec_cu11_p3) | Método | Nombrar el mensaje | 07B, modelo global |
| Agregado | `ResumenCuenta(…7 args)` y `ResumenCuenta.desde(usuario, ahora)` | Sin constructor | Construcción desde la cuenta | `buscarCuentas` arma los resúmenes | modelo global |
| Agregado | `DatosAcceso()` (constructor vacío) | Solo `desde` | Para el Binder | Vaadin Binder | — |
| Agregado | Constructores de todos los objetos consulta (`UsuarioPorUsername(String)`, `UsuarioPorEmail(String)`, `CuentasPorCriterio(String)`, `Administradores()`, `AdministradoresActivos()`, `TokenRecuperacionPorHash(String)`, `TokensRecuperacionVigentes(Long, LocalDateTime)`, `TokenSesionPorSerie(String)`, `TokensSesionDeUsuario(Long)`, `TokensSesionVencidos(LocalDateTime)`, `RegistrosDeEntidad(String, Long)`) y `CuentasPorCriterio.comparador()` | Atributos sin constructor | Constructores con los atributos `final` | Uso con `new` | modelo global |
| Precisión | `AdministradoresActivos.sql()` | «contar con bloqueo» | `WHERE usuario.estado = ? ORDER BY usuario.id FOR UPDATE OF usuario` | Concurrencia CU-17 FA3 | 07C |
| Precisión | `CuentasPorCriterio.sql()` | — | `ILIKE` sobre username, email, `nombre`, `apellido` (estas dos sin calificar) | Consulta polimórfica sobre dos tablas hijas | 07C |
| Agregado | `CodificadorClaveBCrypt` (`accesos.aplicacion`, `@Component implements CodificadorClave`) | «la implementación usa BCrypt con prehash» sin nombre | BCrypt costo 10; prehash SHA-256/Base64 si > 72 bytes | Faltaba la clase | 07B, modelo global |
| Agregado | `ListaContrasenasProhibidas(Set<String>)` y recurso `accesos/dominio/contrasenas-prohibidas.txt` | Cargada de un recurso | Constructor para pruebas; recurso en el classpath | Pruebas sin Spring | 07B |
| Agregado | `PoliticaContrasenas(ListaContrasenasProhibidas)`; ambas `@Component` | — | Bean inyectable | ServicioSocios y ServicioAccesos la reciben | 07B |
| Agregado | `GestorSesiones.hashSha256(String)` (public static) | Hash SHA-256 de tokens (07C) | Utilidad común | Compartida con Almacén y ServicioAccesos | 07B |
| Precisión | `GestorSesiones.invalidarSesionesDe` | `getAllSessions(principal, false)` | Recorre `getAllPrincipals()` y compara por nombre (= id) | Principal = id de la cuenta | 07B, 07C |
| Agregado | Atributo `ServicioAccesos.urlBase` (`club.url-base`) y constructor con 10 parámetros | — | Arma el enlace de P-03 | Enlace absoluto en el correo | 07B |
| Precisión | `ServicioAccesos.iniciarSesion` | Orden del diagrama | Igual; además rechaza username/clave vacíos con el mensaje genérico; el quinto fallo devuelve ya el mensaje de bloqueo | — | 08 (sec_cu11_p2) |
| Precisión | `ServicioAccesos.crearAdministrador`/`modificarDatosAcceso` | Política y unicidad | Además valida formato (username 4–50 sin espacios, correo, nombre/apellido obligatorios) | Defensa en la fachada | 07B |
| Agregado | `CuentasParaRecordarme` (`accesos.ui`, `UserDetailsService`) con `principalDe(id, permisos)` | No existe | Mínimo para remember-me; fabrica el principal común | Requisito de Spring Security | 07B, MODELO §11.4.4, modelo global |
| Agregado | `ServicioRecordarmeClub extends PersistentTokenBasedRememberMeServices` (`accesos.ui`): `processAutoLoginCookie` (hash + registro de sesión), `escribirCookie`, `borrarCookie` | Se usa `PersistentTokenBasedRememberMeServices` directamente | Subclase | Comparar hashes y exponer la cookie | 07B, 07C §sesiones, modelo global |
| Cambio | Tipo de `RegistroSesionVaadin.servicioRecordarme` | `PersistentTokenBasedRememberMeServices` | `ServicioRecordarmeClub` (subclase) | Necesita `escribirCookie`/`borrarCookie` | 07B |
| Agregado | `ConfiguracionSeguridad.almacenContexto()` (`HttpSessionSecurityContextRepository`) y `publicadorEventosSesion()` (`HttpSessionEventPublisher`, static) | Solo `registroSesiones()` | Beans | Inyección en RegistroSesionVaadin; mantener el SessionRegistry | 07B |
| Precisión | `ConfiguracionSeguridad.configure` | — | `@PropertySource` con `vaadin.closeIdleSessions=true`; `maximumSessions(-1)`, `expiredUrl("/inicio-sesion")`, `sessionFixation().changeSessionId()`; obtiene `ServicioRecordarmeClub` del `ApplicationContext` (sin atributos) | No tocar application.yml; evitar ciclo | 07B, 07C |
| Precisión | `RegistroSesionVaadin.cerrar` | logout, invalidar sesión y VaadinSession, borrar cookie | Además `UI.getPage().setLocation("inicio-sesion")` antes del logout | Patrón de Vaadin para que llegue la navegación | 08 (sec_cu12) |
| Precisión | `PresentadorCierreSesion` | — | `@SpringComponent @UIScope`; captura `AccesoDenegadoException` (FA1) y siempre llama a `registroSesion.cerrar()` | — | — |
| Precisión | `PresentadorInicioSesion.alIngresar` | — | `limpiarClave()` siempre; en rechazo `habilitarEnvio(true)`; `registroSesion.iniciar` envuelto en `ejecutar` | — | 08 (sec_cu11_p1) |
| Precisión | `VistaRestablecerClave` | — | Implementa `BeforeEnterObserver` para leer `?token`; redefine `marcarCampo` (campos `nuevaClave`/`repeticion`) y `mostrarMensaje` (Notification, porque navega a P-01) | — | 07B |
| Precisión | `MenuAccesos`/`MenuConfiguracion` | Etiqueta, ruta y permiso | Área "Administración", orden 90 y 92 | El diseño no fija área ni orden | 07B |
| Precisión | `InformacionClubConfigurada.nombreClub` | `consultar().nombre` | Devuelve "Club" si falla la lectura | No romper el encabezado | — |
| Precisión | `AlmacenTokensSesionPersistente` | Paquete «accesos.persistencia» en el texto; esqueleto en `aplicacion` | Queda en `accesos.aplicacion`, `@Component @Transactional`; `username` del token = id de la cuenta; `tokenValue` = hash | Lo llama Spring Security fuera de las fachadas | 07B, 07C |
| Agregado | `EstadoCuenta`, `UsuarioActualSesion implements UsuarioActual, SesionActual` | Esqueleto solo `UsuarioActual` | Implementa también `SesionActual` (como dice 07B/MODELO) | — | — |
| Temporal | `MensajeCorreo`/`ResultadoEnvio` (commit `0c29eab`) | Clases vacías | Firma acordada | Compilar en mi rama; el integrador descarta el commit | — |

### Módulo socios y grupos

| Tipo (Cambio/Agregado/Precisión) | Elemento | Qué dice el diseño | Qué hace el código | Motivo | Documentos a actualizar |
|---|---|---|---|---|---|
| Agregado | `Socio.asignarGrupoFamiliar(grupo: GrupoFamiliar): void` | No existe; el grupo solo se restaura en el broker | `GrupoFamiliar.agregarIntegrante` lo llama para fijar el grupo del socio | Que `put(destino)` guarde `socio.grupo_familiar_id` (CU-01, CU-07, CU-09) | 07B (Socio), modelo global, 08 (sec_cu07_p3, sec_cu09_p2) |
| Agregado | `Socio.nombreCompleto(): String` (redefinición) | Solo declarado en `Usuario` | Devuelve «Apellido, Nombre» | Acordado con accesos | 07B (Socio), modelo global |
| Agregado | `GrupoFamiliar.tieneOtrosIntegrantesActivos(socio): boolean`, `GrupoFamiliar.esTitular(socio): boolean` | La condición «titularConOtros» aparece como nota en sec_cu03_p3/sec_cu07_p3 | Métodos públicos del experto | Information Expert, evita repetir la regla RN-06 | 07B, modelo global, 08 (notas) |
| Agregado | `CategoriaSocio.estaActiva(): boolean` | No existe | Consulta sobre `activa` | Comodidad en fachadas y modelos de vista | 07B, modelo global |
| Agregado | Constructores `SocioDesactivadoEvento(idSocio, usuario, fechaHora)`, `PerfilSocio(socio, grupo, cuotaVigente, proximasReservas)`, `DetalleGrupo(grupo, importeProximaCuota)`, `ResumenGrupo(idGrupo, titular, dniTitular, cantidadIntegrantes, vigente)`, `DatosSocio()` | El modelo no los declara (los diagramas sí los dibujan) | Constructores públicos | Indispensables para crear los objetos | Modelo global, 07B (objetos de datos) |
| Agregado | Constructores de los 11 objetos consulta (`SocioPorDni(String)`, `SociosPorCriterio(String, EstadoCuenta)`, `SociosActivosDeCategoria(Long)`, `SocioParaReserva(Long)`, `SociosDeGrupo(Long)`, `CategoriasSocio()`, `CategoriasActivas()`, `CategoriaPorNombre(String)`, `GrupoVigenteDeSocio(Long)`, `GruposVigentesSinCuota(String)`, `GruposPorCriterio(String, Boolean)`) | MODELO §11.8.4 lista los parámetros, el modelo global no los constructores | Constructores con atributos `final` | Regla «parámetros por constructor» | Modelo global |
| Agregado | `DialogoDesactivarSocio.abrir(idSocio, nombre, dni, candidatosTitular)` y `DialogoAsociarSocio.abrir(idSocio, nombre, dni, idGrupoActual, grupoActual, idGrupoDestino)` | El diagrama dibuja «create y abrir()» y luego `D -> P: alAbrir(...)` | Sobrecarga que abre y llama a `presentador.alAbrir` | La vista anfitriona necesita pasarle los datos al diálogo | 07B (socios.ui, grupos.ui), 08 (sec_cu03_p1, sec_cu07_p1) |
| Agregado | `FilaGrupo.comoTexto(): String` | No existe | «Titular (DNI …)» | Texto del resumen en P-12 | 07B (modelos de vista) |
| Agregado | Atributos privados `PresentadorFichaSocio.detalle: DetalleSocio`, `PresentadorGrupoFamiliar.sociosEncontrados: List<FilaSocio>`, `PresentadorAsociarSocio.idGrupoActual: Long`, `VistaFichaSocio/VistaGrupoFamiliar` reciben además los presentadores de los diálogos por constructor | No están | Guardan el estado necesario para abrir P-09/P-12 y excluir el grupo actual | Pasar nombre, DNI y grupo actual a los diálogos | 07B (socios.ui, grupos.ui) |
| Agregado | Atributos privados `BrokerSocio.clavesPendientes`, `BrokerGrupoFamiliar.titularesPendientes` | «el broker guarda la clave foránea leída» | Mapas por identidad de objeto, sincronizados | Resolver asociaciones en `cargarAsociaciones` de forma segura entre transacciones | 07C (brokers) |
| Agregado | Clases anidadas privadas `VistaFormularioSocio.CampoOpcion` (`CustomField<Long>`) y `VistaCategorias.CampoDinero` (`CustomField<Dinero>`) | No existen | Campos para vincular `idCategoria` e `importe` con el `Binder` | El `Binder` no convierte `OpcionSeleccion`→`Long` ni `BigDecimal`→`Dinero` | 07B (socios.ui, requerimientos especiales) |
| Cambio | Orden de CU-01 (`sec_cu01_p3`, `col_cu01` 1.10 `put(s)` antes de 1.11 `crearGrupoUnipersonal`) | `put(s)` y después el grupo | `crearGrupoUnipersonal(s)` → `put(g)`; el broker inserta el grupo sin titular, el socio (en `guardarPartes`) y completa titular/vigente | `socio.grupo_familiar_id NOT NULL` y `ck_grupo_titular_vigente` no diferible | 08 (sec_cu01_p3, col_cu01), 07C (BrokerGrupoFamiliar) |
| Precisión | `BrokerGrupoFamiliar.valoresInsercion/guardarPartes` | `guardarPartes`: put de integrantes cargados | Además: si el titular no tenía id al insertar, inserta `vigente=false, titular_id=NULL` y luego UPDATE | Misma restricción | 07C |
| Precisión | `ServicioSocios.desactivarSocio(…, false)` | 07B: «si hay reservas y no se confirmó devuelve ResultadoBaja(false)»; sec_cu03_p3: siempre con `confirmar=false` | Siempre `ResultadoBaja.pendiente(reservas)` (lista posiblemente vacía) | Coincide con el diagrama y CU-03 paso 5 | 07B (desactivarSocio) |
| Precisión | Orden en `desactivarSocio` confirmado | col_cu03: put(s) 1.6.1, revocar/invalidar 1.7–1.8, publishEvent 1.9 | Sigue `sec_cu03_p4`: cambiarTitular/put(g), desactivar, publishEvent, put(s), revocar, invalidar, auditar | Los dos diagramas difieren; se eligió el de secuencia | 08 (col_cu03) |
| Precisión | `ServicioSocios.consultarSocio` | Llama a `g.tieneCuotaVencida()` (sec_cu04_p2) | No lo llama; carga `g.getCuotas()` (con ítems) y `saldoAFavor()` dentro de la transacción | La ficha muestra la lista de cuotas con su estado | 08 (sec_cu04_p2) |
| Precisión | `FichaSocio` / `DetalleSocio` | 07B: `FichaSocio` con `pagos` y `saldo`; `DetalleSocio` con `pagos` y `saldo` | `FichaSocio` del esqueleto sin pagos ni saldo; `DetalleSocio.pagos = List.of()`, `saldo = grupo.saldoAFavor()` | El esqueleto (modelo global) no tiene esos atributos en `FichaSocio` | 07B (tabla de objetos de datos) o modelo global |
| Precisión | Carga de colecciones | Proxy carga en el primer acceso | Las fachadas fuerzan la carga de integrantes, cuotas (e ítems) y movimientos dentro de la transacción | Fuera de transacción el mapa de identidad no se comparte (recursión socio→grupo→titular) | 07C (reglas de funcionamiento), MODELO §11.8.2 |
| Precisión | `SocioActualSesion` | «id del principal» | `@Component @Transactional(readOnly = true)`; principal = id en texto (como accesos); respaldo por `UsuarioPorUsername` | Materializar con mapa de identidad; robustez | 07B (SocioActualSesion) |
| Precisión | Fechas de alta, creación de grupo y del evento | `Reloj` no figura en las fachadas | `now(RelojSistema.ZONA_CLUB)` | No agregar atributos al diseño | 07B (ServicioSocios, ServicioGruposFamiliares) |
| Precisión | `GruposVigentesSinCuota` | Grupos vigentes sin cuota del período | Además exige al menos un integrante activo | No emitir cuotas de $0 a grupos sin activos | 07C / MODELO §11.8.4 |
| Precisión | `GrupoVigenteDeSocio` | Grupo vigente del socio | `WHERE grupo_familiar.id = (SELECT socio.grupo_familiar_id …)` (sin filtrar `vigente`: el grupo actual del socio siempre es vigente) | Un socio integra exactamente un grupo | 07C |
| Precisión | `CategoriaPorNombre` y control de nombre único | `contar(CategoriaPorNombre(nombre)) > 0` | `buscar(...)` y se ignora la propia categoría en la modificación; comparación sin distinguir mayúsculas | Modificar sin cambiar el nombre no debe fallar | 08 (sec_cu06_p3), 07B |
| Precisión | `ServicioGruposFamiliares.buscarGrupos` | Permiso GESTIONAR_GRUPOS, REGISTRAR_PAGO_MANUAL o CONSULTAR_PAGOS_CLUB | `tienePermiso` de los tres; si ninguno `AccesoDenegadoException` | `verificar` admite un solo permiso | — |
| Precisión | Grupo de origen que queda vacío (CU-07) | Queda no vigente | Conserva el último titular (`titular_id`) como historia | CU-10 FA2 lo muestra para consulta histórica | 07B (GrupoFamiliar.quitarIntegrante) |
| Precisión | `BrokerSocio.tabla()/valoresInsercion/valoresActualizacion` | El esqueleto los redefine | Delegan en `BrokerUsuario` (`super`) | La tabla padre la maneja `BrokerUsuario` | 07C |
| Precisión | Menús | Etiquetas, rutas y permisos de §11.4.1 | Áreas «Mi club»/«Socios» y órdenes 10–30 | El diseño no fija área ni orden | MODELO §11.4.1 |

### Módulo recursos y agenda

| Tipo (Cambio/Agregado/Precisión) | Elemento | Qué dice el diseño | Qué hace el código | Motivo | Documentos a actualizar |
|---|---|---|---|---|---|
| Cambio | `DisponibilidadClub.ID_UNICO`, `ReglaReserva.ID_UNICO` | `Long {static}` = 1 (el esqueleto lo generó como atributo de instancia) | `public static final Long ID_UNICO = 1L`; se conserva `getID_UNICO()` que devuelve la constante | Uso `get(ReglaReserva.ID_UNICO, ...)` de los diagramas; pedido de reservas | modelo global (esqueleto), 07B (marcar público) |
| Agregado | `DeporteDesactivadoEvento(Long idDeporte, Usuario usuario, LocalDateTime fechaHora)`, `CanchaDesactivadaEvento(Long, Usuario, LocalDateTime)` | Solo atributos; «se crea completo» | Constructor público; atributos `final` | Los diagramas crean el evento con `(id, admin, ahora)` | 07B, modelo global |
| Agregado | Constructores de objetos consulta: `Deportes()`, `DeportesActivos()`, `DeportePorNombre(String, Long)`, `CanchasDeDeporte(Long)`, `CanchasActivasDeDeporte(Long)`, `CanchaPorNombre(String, Long)`, `Feriados()`, `FeriadosEntre(LocalDate, LocalDate)`, `DiasAtencion(Long)` | Parámetros listados en 07C / MODELO 11.8; sin constructor en el esqueleto | Constructores públicos con esos parámetros en ese orden | Los parámetros de un Query Object se reciben por constructor | modelo global |
| Agregado | `DiaSemana.numeroIso()`, `DiaSemana.desdeNumeroIso(int)`, `DiaSemana.de(LocalDate)` | Enumeración sin métodos | Métodos públicos de conversión | `dia_atencion.dia` es número ISO (07C); `atiende(fecha)` necesita el día de una fecha | 07B, modelo global |
| Agregado | Constructores de beans: `ServicioRecursos(6 colaboradores)`, `ServicioAgenda(8 colaboradores)`, `CalendarioTurnos(Reloj)`, presentadores (`ServicioRecursos`/`ServicioAgenda`), brokers `(ProveedorConexiones)` | «Inyectada por constructor» | Constructor con los atributos en el orden de la tabla de 07B | Inyección de Spring | — (precisión) |
| Precisión | `CalendarioTurnos` | Servicio de dominio | `@Component` (bean de Spring) | `ServicioAgenda` lo recibe por constructor | 07B |
| Cambio | `TurnoDisponible.ocupadoPor` | Apellido y nombre del socio en OCUPADO (solo admin) | Siempre `null` | `ConsultaTurnosOcupados.turnosOcupados` devuelve `List<Turno>` sin el socio; no hay de dónde sacarlo sin cambiar la interfaz | 07B (o cambiar la interfaz para devolver turno + socio), 07A |
| Precisión | `ServicioRecursos.desactivarDeporte/desactivarCancha` | 07B: «si hay [reservas] y no se confirmó devuelve false…; si se confirma (o no hay reservas afectadas) desactiva» | Con `confirmar = false` devuelve siempre `ResultadoBaja.pendiente(lista)`, aunque esté vacía | sec_cu20_p3 / sec_cu23_p3 y CU-20/23 FA2 («solicita confirmación sin lista») | 07B (texto del método) |
| Precisión | `ServicioRecursos` — momento del evento | Diagrama: `DeporteDesactivadoEvento(id, admin, ahora)`; la fachada no tiene `Reloj` | `LocalDateTime.now(RelojSistema.ZONA_CLUB)` en un auxiliar privado `ahora()` | No agregar un atributo que el diseño no tiene | 07B (agregar `reloj: Reloj` a `ServicioRecursos` si se prefiere) |
| Diferencia con diagrama | `ServicioRecursos.modificarDeporte/modificarCancha` | sec_cu19 / sec_cu22_p2: `alt reactivación → activar()` / `else modificar(...)` | Siempre `modificar(...)` y, si `activo/activa = true` sobre una entidad inactiva, además `activar()` | Descripción de 07B («…; con activo = true invoca activar()»); permite editar y reactivar a la vez | 08 (sec_cu19, sec_cu22_p2) |
| Diferencia con diagrama | `ServicioRecursos.modificarDeporte` | sec_cu19: `contar(DeportePorNombre)` solo `opt cambia el nombre` | Se cuenta siempre con `idExcluido = id` | Más simple y equivalente (excluye al propio deporte) | 08 (sec_cu19), opcional |
| Precisión | `ServicioRecursos.modificarCancha` | — | Si `datos.idDeporte` es null → `ErrorNegocio("idDeporte")`; el chequeo de nombre se hace antes de obtener el deporte | Orden de sec_cu22_p2 | — |
| Diferencia con diagrama | `ServicioAgenda.consultarDisponibilidad` | Atributos de 07B mencionan `CanchasActivasDeDeporte` | Usa `CanchasDeDeporte(idDeporte)` + filtro `estaDisponibleParaReservar()` | Es lo que dibuja sec_cu26_p2 (y considera también el deporte activo) | 07B (atributo `fachadaPersistencia`) |
| Precisión | `ServicioAgenda.consultarDisponibilidad` | — | Falta de fecha → `ErrorNegocio("fecha")`; mensajes de FA2/FA3 con campo `fecha`; FA4 sin campo | Mensajes claros (RNF-16) | — |
| Precisión | `CalendarioTurnos.generarTurnos` | — | Devuelve lista vacía si `!disponibilidad.atiende(fecha)`; OCUPADO tiene prioridad sobre NO_DISPONIBLE | Defensa del servicio de dominio; nota de sec_cu26_p3 | 07B (descripción) |
| Precisión | `ServicioAgenda.registrarFeriado` | «fecha futura» | Fecha estrictamente posterior a hoy (`reloj.hoy()`); fecha nula → `ErrorNegocio("fecha")` | CU-24 FA1 3.2 | — |
| Precisión | `ServicioAgenda.consultarReglas` | Permiso `CONFIGURAR_AGENDA` | Igual (P-17 y P-18 la usan; reservas lee la regla con `FP.get`, no con la fachada) | — | — |
| Agregado | `PresentadorCanchas.idDeporteFiltrado` (privado) | Atributo único `servicioRecursos` | Recuerda el filtro para recargar con el mismo después de guardar/desactivar | El diagrama recarga con `cargar(null)`; se conserva el filtro elegido | — (privado) |
| Precisión | `PresentadorCanchas.alGuardar` | sec_cu21_p1: en FA5 `listarDeportes()` y `mostrarDeportes(opciones)` | Captura el `ErrorNegocio` con campo `idDeporte` dentro de `ejecutar`, recarga los deportes activos y relanza | `PresentadorBase.ejecutar` consume la excepción | — |
| Precisión | `PresentadorCanchas.cargar` | `listarDeportes()` (→ `OpcionSeleccion`) | Solo deportes activos (para el filtro y para el combo del formulario) | 07A: el combo ofrece solo deportes activos | 07A/07B (aclarar) |
| Precisión | `PresentadorDeportes.alEditar(null)` / `PresentadorCanchas.alEditar(null)` | `new DatosDeporte()` / `new DatosCancha()` | Igual | — | — |
| Precisión | `PresentadorDisponibilidadClub.cargar` | Feriados de `d.feriados` | Filtra los feriados con fecha posterior a hoy (`LocalDate.now(ZONA_CLUB)`, el presentador no tiene `Reloj`); rango del calendario = [hoy+1, hoy+anticipaciónMáxima] | 07A: «solo feriados futuros» | 07B (si se quiere `Reloj` en el presentador) |
| Precisión | `PantallaDisponibilidadClub` | 07A muestra «Duración de turno vigente» en P-17 | No se muestra (la interfaz Pantalla no tiene operación para eso); el mensaje de FA4 informa la duración | La interfaz de 07B no la prevé | 07A o 07B |
| Precisión | Vistas P-15/P-16 | Activar «por fila» (07A) | Reactivación con una casilla «Reactivar…» del formulario de edición, visible solo si la entidad está inactiva (vinculada a `activo/activa`) | `TablaDatos` tiene columnas de acción de texto fijo; el flujo FA1 queda en el formulario como en el diagrama | 07A |
| Precisión | `VistaCanchas` / `VistaDisponibilidadClub` | «reenvía alGuardar con datos.confirmar = true» | La vista recuerda los últimos datos enviados (`datosEnviados` / `reenvioConfirmado`) y los reenvía al confirmar | Así lo dibujan sec_cu22_p1 y sec_cu24_p1/p3 | — |
| Precisión | `VistaCanchas` | Combo de deporte con `OpcionSeleccion` | `ComboBox<Long>` (valor = id, etiqueta = nombre de la `OpcionSeleccion`) | `FormularioEntidad.vincular` no admite convertidores; así el Binder vincula `idDeporte` directo | — |
| Precisión | `VistaDisponibilidadClub.marcarCampo` | — | Redefinido para buscar el campo en los dos formularios (horario y feriado) | `VistaBase.formulario()` devuelve uno solo | — |
| Precisión | `BrokerCancha` | «deporte por get» | Guarda `deporte_id` en un `IdentityHashMap` sincronizado entre `crearObjeto` y `cargarAsociaciones` | Convención 5 de implementación | 07C (detalle) |
| Precisión | `BrokerDisponibilidadClub` | `guardarPartes`: dia_atencion | `guardarPartes` borra y reinserta; además `borrarPartes` borra `dia_atencion` | Consistencia del agregado | — |
| Precisión | `BrokerDisponibilidadClub` / `BrokerReglaReserva` `valoresInsercion` | — | Incluyen `id = ID_UNICO` (fila única; en la práctica nunca se inserta) | CHECK `id = 1` | — |
| Precisión | `DeportePorNombre`, `CanchaPorNombre` | Nombre único | `LOWER(col) = LOWER(?)` con el nombre sin espacios sobrantes; la exclusión se agrega solo con `idExcluido` | CU-18 paso 5 «sin distinguir mayúsculas»; convención del WHERE dinámico | 07C |
| Precisión | `CanchasActivasDeDeporte` | `idDeporte [0..1]` | `cancha.activa = true` (no mira el estado del deporte) | El nombre de la consulta | 07C |
| Precisión | Validaciones de dominio | Longitudes en 07A (UI) | `Deporte`, `Cancha`, `Feriado` validan también obligatoriedad y longitud (`ErrorNegocio` con campo); `ReglaReserva.modificar` rechaza además valores > 32767 (SMALLINT) | Defensa en el dominio | 07B (descripciones) |
| Precisión | `Turno` | TP6: objeto de valor | `equals`/`hashCode`/`toString` por valor; constructor lanza `ErrorNegocio("El horario del turno es inválido.")` | TP6 | 07B (TP6 ya lo dice) |
| Precisión | `DisponibilidadClub.getFeriados/getDiasAtencion` | Getters | Devuelven vistas no modificables | Encapsulamiento del agregado | — |
| Precisión | Menús | Etiquetas y rutas de MODELO §11 | Área «Instalaciones», orden 10, 20 (recursos) y 30, 40 (agenda) | El diseño no fija área ni orden | MODELO §11 |
| Precisión | Nombre de la clase | El pedido mencionaba `CalculadoraDisponibilidad` | Se usó `CalendarioTurnos` (nombre del diseño 6.0 y del esqueleto) | Regla 2 de las convenciones | — |

### Módulo reservas y notificaciones

| Tipo (Cambio/Agregado/Precisión) | Elemento | Qué dice el diseño | Qué hace el código | Motivo | Documentos a actualizar |
|---|---|---|---|---|---|
| Agregado | `reservas.aplicacion.ConfiguracionReservas` (`@Bean publicadorEventosReserva()`, `@Bean suscribirObservadoresReserva(...)`) | «Cada observador se suscribe una sola vez al iniciar la aplicación» sin decir quién | Clase de configuración que crea el sujeto y suscribe todos los `ObservadorReserva` al terminar el arranque | El sujeto está en dominio sin Spring; evita el ciclo de dependencias | 07B (reservas.aplicacion), 06 §PublicadorEventosReserva, modelo global |
| Precisión | `NotificadorReservas` | Envía AFTER_COMMIT en transacción nueva | Atributos `fachadaPersistencia`, `servicioCorreo`, `transaccionNueva` (TransactionTemplate REQUIRES_NEW); `alOcurrir` registra `afterCommit`; privados `notificarDespuesDelCommit`, `enviar`, `asunto`, `cuerpo`, `describir` | El modelo no le declaraba atributos | 07B notificaciones.aplicacion, modelo global, sec_comun_notificar (sincronización afterCommit) |
| Agregado | `MensajeCorreo(destinatario, asunto, cuerpo)` + getters; `ResultadoEnvio.exito()`, `fallo(String)`, `isEnviado()`, `getDetalle()` | Clases de datos sin atributos | Atributos y fábricas según la API acordada con accesos | El modelo no los definía | 07B notificaciones.integracion, modelo global |
| Agregado | `CorreoSmtpAdapter(JavaMailSender, @Value remitente)`; `CorreoSimuladoAdapter()`; `@ConditionalOnProperty(club.correo.modo)` | Adaptadores sin atributos; «se elige por configuración» | SMTP adapta `JavaMailSender`; simulado registra en la bitácora | Implementación del Adapter | 07B, pat_adapter.puml |
| Cambio | `BrokerReserva` atributos `proveedor`, `fachada` | Modelo global los lista; TP6 dice «No tiene atributos propios. Hereda…» | Se quitaron (se usan los heredados de `BrokerBaseDatos`); se agregó el mapa privado `pendientes` y el record privado `AsociacionesPendientes` | Duplicaban los del padre | modelo global |
| Precisión | `BrokerReserva.consultaBase()` | JOIN con alias `s_`/`c_` | `SELECT reserva.*, usuario.* y socio.* como s_*, cancha.* como c_* FROM reserva JOIN usuario JOIN socio JOIN cancha` (tablas sin alias) | Compatibilidad con `BrokerSocio`/`BrokerCancha` | 07C §brokers |
| Agregado | Constructores públicos de todos los objetos consulta de reservas y notificaciones (`ReservasPorFiltro(FiltroReservas)`, `ReservasFuturasDeSocio(Long, LocalDateTime)`, …, `NotificacionesDeReserva(Long)`, `NotificacionesFallidas()`) | «Reciben sus parámetros por constructor» (sin firma en el esqueleto) | Constructor con los atributos en el orden declarado; atributos `final` | El esqueleto no los generó | modelo global |
| Agregado | Constructores públicos de los beans (`ServicioReservas(8 dependencias)`, `FabricaCadenaValidacion(fachada, consultaTurnos)`, `CanceladorReservasPorBaja(fachada, publicador, reloj)`, `PlanificadorReservas(servicio)`, `ServicioNotificaciones(fachada, controlAcceso)`, `ConsultaTurnosOcupadosReservas(fachada)`, `ConsultaReservasFuturasReservas(fachada, reloj)`, presentadores, `MenuReservas()`) | Inyección por constructor | Ídem | Regla 2 de las convenciones | modelo global |
| Agregado | `Reserva` privado `Reserva()` y `estadoActual()`; `EstadoReserva` `protected EstadoReserva()`, constante `MENSAJE_NO_CONFIRMADA`, `toString()`; constructores de estados concretos de paquete | — | Instancias únicas creadas solo en `EstadoReserva`; el pseudoestado inicial rechaza transiciones | Patrón State con instancias compartidas | 06 §EstadoReserva |
| Precisión | `Reserva(...)` | Versión 0 al insertar | El constructor asigna `version = 0` (no nula) para que el `actualizar` heredado aplique el control optimista | Requisito de `BrokerBaseDatos` | 06 §Reserva |
| Precisión | `Reserva.confirmar()` / `cancelar` en pseudoestado | Confirmar dos veces → TransicionInvalida | Además, cancelar/modificar/finalizar sin confirmar → `TransicionInvalidaException` | Coherencia del diagrama de estados | est_reserva.puml (nota) |
| Cambio | `FabricaCadenaValidacion.crearCadena` encadenamiento | `v1.enlazar(v2).enlazar(v3)...` | `v1.enlazar(v2); v2.enlazar(v3); ...` | `enlazar` devuelve `ValidadorReserva` (interfaz sin `enlazar`): la forma fluida no compila | sec_cu27_p3.puml, 06 §FabricaCadenaValidacion |
| Precisión | `FabricaCadenaValidacion` en MODIFICACION | Excluye la original de vigentes y su turno de ocupados | La fábrica quita la original de `vigentes` (por id) y `ocupadosSinOriginal` quita su turno solo si la cancha no cambia; el validador de límite también la excluye | Doble protección | — |
| Precisión | `ValidadorReservaEncadenado.validar` | `{final}` | `public final void validar` | — | — |
| Precisión | `SolicitudReserva(...)` | «verifica la coherencia» | Turno nulo → `ErrorNegocio("Elija el turno de la reserva.")`; tipo/reservaOriginal incoherentes → `IllegalArgumentException` | — | 06 §SolicitudReserva |
| Precisión | `ValidadorSocioHabilitado(grupo)` | Grupo vigente no nulo | Si el socio no tiene grupo vigente (`buscarUno` vacío) se omite el control de deuda | Robustez | 06 |
| Precisión | `ValidadorHorarioClub` | Orden: feriado, atiende, horario | Ídem | — | — |
| Precisión | `ServicioReservas.registrarAlta` | Bloquea al socio con `SocioParaReserva` | Usa como titular el socio devuelto por `buscarUno(SocioParaReserva)` (misma instancia del mapa de identidad) | Valida el estado actual del socio | sec_cu27_p2 (nota) |
| Precisión | `ServicioReservas.modificarReserva` | Algoritmo de 14 pasos (TP6) | Implementado en ese orden: verificar, versión, vigente, `verificarPlazo`, `SocioParaReserva`, cancha, solicitud, cadena, anteriores, `modificar`, `put`, evento | sec_cu32_p3 no dibuja el FOR UPDATE ni `verificarPlazo` | sec_cu32_p3.puml |
| Precisión | `ServicioReservas.cancelarReservaAdministrativa` | Motivo obligatorio | `ErrorNegocio("motivo", "Indique el motivo de la cancelación.")` (con campo); motivo con `trim()` | — | — |
| Precisión | `ServicioReservas.finalizarEnTransaccion` | Si falla, revierte y devuelve false | Atrapa `ConcurrenciaException`, `TransicionInvalidaException`, `RecursoNoEncontradoException`, registra en la bitácora y devuelve false (no hubo escritura); otros errores los atrapa el lote | — | 06 |
| Cambio | sec_tmp_finalizar_reservas.puml | Dibuja una sola transacción con el bucle | Una transacción de lectura y una REQUIRES_NEW por reserva (como dice el texto de 07B/TP6) | El diagrama no coincide con el texto | sec_tmp_finalizar_reservas.puml |
| Precisión | `CanceladorReservasPorBaja` | `@EventListener` sincrónico | `@Component @Transactional` (REQUIRED) + `@EventListener` en los tres métodos | Se une a la transacción de la baja | — |
| Precisión | `ConsultaReservasFuturasReservas` / `ConsultaTurnosOcupadosReservas` | Clases de persistencia | `@Component` (beans que inyectan agenda, socios y recursos) | — | 07B |
| Precisión | Objetos consulta de resumen | Proyecciones | `SELECT reserva.id, socio.apellido || ', ' || socio.nombre AS nombre_socio, cancha.nombre AS nombre_cancha, fecha, horas ... WHERE reserva.estado = 'CONFIRMADA' AND ...` | — | 07C §consultas 39–43 |
| Precisión | `ReservasQueSeSuperponen`, `ReservasVigentesDeSocio`, `NotificacionesFallidas` | Definidas en 07C, sin uso en 6.0 | Implementadas pero sin llamadores | — | — |
| Agregado | `DialogoConfirmarReserva(presentador, turno, idSocio)` y `alCerrar(Runnable)` | Diálogo con presentador | Constructor con los datos que pasa a `alAbrir`; `alCerrar` permite a P-19 recargar la grilla al cerrar (FA9) | «al cerrar, la vista anfitriona recarga» | 07B reservas.ui, sec_cu27_p1 |
| Agregado | Vistas: constructores con su presentador (P-19 recibe también `PresentadorConfirmarReserva`); privados `filtro()`, `buscar()`, `elegir()`, `confirmarCancelacion()` | — | Armado de componentes Vaadin | — | — |
| Precisión | `VistaReservasClub` acción «Cancelar» | sec_cu33_p1: la vista crea el diálogo | La acción llama a su propio `pedirMotivoCancelacion(id)` (método de la interfaz) | — | — |
| Precisión | `PresentadorReservasClub.cargar` | «primera vez» muestra filtros | Usa `ultimoFiltro == null` como marca de primera vez | Sin atributo nuevo | — |
| Precisión | `PresentadorDisponibilidadCanchas` | — | Privados `esAdministrativo()`, `opcionesCancha()`, `mostrarRango()`; filtra deportes activos y canchas reservables | — | — |
| Precisión | `PresentadorModificarReserva` | — | Privado `informarSiNoModificable(detalle)` (avisos FA1/FA2) | — | sec_cu32_p1 |
| Precisión | `PresentadorConfirmarReserva.alAbrir` | `mostrarTurno(turno, socio)` | Texto del socio «Socio n.º {id}» | El presentador no tiene `ServicioSocios` | 07B P-20 |
| Precisión | `FilaReserva.nombreSocio(Socio)` (paquete) y `DetalleReserva.nombre(Usuario)` (privado) | — | Auxiliares de formato | — | — |
| Precisión | `ServicioNotificaciones` | Fachada | `@Service @Transactional(readOnly = true)`; sin CLUB exige PROPIAS | — | — |
| Precisión | `Notificacion` | — | Privados `Notificacion()` y constante `LARGO_DETALLE` (500); `marcarFallida` trunca a 500 | Columna VARCHAR(500) | — |
| Precisión | `BrokerNotificacion` | — | Mapa privado `pendientes` (socio_id, reserva_id) | — | — |

### Módulo cuotas y pagos (servidor)

| Tipo | Elemento | Qué dice el diseño | Qué hace el código | Motivo | Documentos a actualizar |
|---|---|---|---|---|---|
| Cambio | `ConfiguracionPasarela.ID_UNICO` | `{static}` (esqueleto: atributo de instancia) | `public static final Long ID_UNICO = 1L` | `get(ConfiguracionPasarela.ID_UNICO, …)` | modelo global |
| Agregado | `Cuota.asignarGrupo(Long)`, `agregarItem(ItemCuota)`, `aplicarCredito(Dinero)` | «la asigna emitirCuota», «agrega ItemCuota», «creditoAplicado = min(saldo, importe)» sin operación | métodos públicos | `GrupoFamiliar` (otro paquete) los necesita | 07B Cuota, modelo global, sec_tmp_emision_p1 |
| Agregado | `ItemCuota(Socio, CategoriaSocio, Dinero)` | solo reconstituir | constructor público | alta en la emisión | 07B, modelo global |
| Agregado | `FechasCuota(emision, vencimiento)`, `delPeriodo(YearMonth)`, `getEmision`, `getVencimiento`, `DIA_EMISION/DIA_VENCIMIENTO` | clase sin atributos | objeto de valor completo | el modelo la dejó vacía | 07B, modelo global |
| Agregado | `MovimientoSaldo.asignarGrupo(Long)` | constructor CREDITO sin grupo | asigna el grupo del crédito | CHECK y FK de grupo | 07B, sec_tmp_aplicar_saldo |
| Precisión | constructores de `MovimientoSaldo` | — | fecha = ahora (zona club); motivo automático; validan tipo/importe | — | 07B |
| Agregado | constructores de `CuotaCubiertaConSaldoEvento`, `DatosPago`, `IntencionPago`, `IntencionSimulada`, `SolicitudPagoOnline`, `ResultadoPasarela`, `Comprobante`, `PagoManual(cuota, importe, medio, admin, fecha)`, `MedioPago(nombre)` | no listados | constructores públicos | objetos de datos / altas | modelo global, 07B |
| Agregado | constructores de las 17 consultas | «reciben sus parámetros por constructor» (no en el esqueleto) | constructores con los parámetros de 11.8.4 | — | modelo global |
| Agregado | `PagoPorReferenciaExterna(UUID, boolean bloquear)` + atributo `bloquear` | siempre FOR UPDATE | sin bloqueo en `consultarPagoOnline` | PostgreSQL no admite FOR UPDATE en read-only | 07C consulta 54, sec_cu35_p9 |
| Agregado | `ResultadoPasarela.motivo`, `APROBADO/RECHAZADO/PENDIENTE`, `esAprobado()`, `esRechazado()` | 4 atributos | + motivo del rechazo y constantes | `rechazar(motivo de la pasarela)` | 07B, modelo global |
| Agregado | `EstadoPago.esFinal()` | — | true salvo Pendiente y Vencido | idempotencia (FA10) | 07B EstadoPago, pat_state_pago |
| Agregado | `Pago()` y `Pago(cuota, importe, fecha, estadoInicial)` protegidos, `restaurarDatos(...)`, `restaurarCuotaYComprobante(...)` protegidos; `asignarMotivo`, `registrarMomento` (paquete) | — | apoyo de subclases y estados | clase abstracta con atributos privados | 07B Pago |
| Precisión | `aprobar/acreditar(ahora)` | «Momento de la aprobación» | actualiza `Pago.fecha`; Vencido borra el motivo | — | 07B |
| Agregado | `PagoOnline.asignarIniciadoPor(Socio)` (paquete) | constructor sin titular | lo usa `ProcesadorPagoOnline` | — | 07B |
| Precisión | `ProcesadorPago.registrar` | método plantilla | `final`; cuota sin pago admitido → `ErrorNegocio("La cuota ya fue pagada.")` | Template Method | 07B |
| Agregado | `Comprobante.esConstanciaAcreditacion()` | — | true si el pago está ACREDITADO | P-29 | 07B |
| Agregado | `MedioPago.cambiarHabilitado(boolean)`, `ConfiguracionPasarela.configurar(modo, habilitada, credenciales)` | «actualiza habilitado/modo» sin operación | métodos públicos | CU-34 | 07B, sec_cu34_p3 |
| Agregado | `ServicioPagos.pasarelaMercadoPago`, `usuarioActual`, `urlBase` | atributos de 07B | + adaptador MP, cuenta de sesión (CU-34 sin parámetro de cuenta) y `club.url-base` | elegir adaptador por modo; permisos de CU-34 | 07B ServicioPagos |
| Cambio | Selección del adaptador | «solo se instancia con el perfil de Spring del modo» | ambos beans; simulado `@Primary`; `pasarelaActiva(config)` según `ConfiguracionPasarela.modo` | el modo se cambia en CU-34 sin reiniciar | 07B PasarelaSimuladaAdapter, pat_adapter |
| Agregado | `MercadoPagoAdapter.tieneCredenciales()` | — | token presente | `credencialesConfiguradas` | 07B |
| Cambio | `PasarelaSimuladaAdapter.resolverPago` | envía POST al webhook | llama en proceso a `ServicioPagos.confirmarResultadoPasarela` (ObjectProvider) | evita HTTP a sí mismo y la clave del webhook en la demo | sec_cu35_p5, 07B |
| Agregado | `PasarelaSimuladaAdapter.resultados`, `resueltas`, `urlBase`, `servicioPagos`, `getUrlWebhook()` | `intenciones`, `urlWebhook` | estado en memoria | — | 07B |
| Agregado | `ServicioCuotas.transaccionPorGrupo` (TransactionTemplate REQUIRES_NEW) y constructor con `PlatformTransactionManager`; `emitirCuotasDelMes` `NOT_SUPPORTED` | «cada grupo en su transacción» | plantilla de transacción por grupo | sin autoinvocación de @Transactional | 07B ServicioCuotas, sec_tmp_emision_p1 |
| Precisión | `consultarCuotasDeGrupo` | — | fuerza la carga del proxy de ítems dentro de la transacción | `FilaCuota.desde` se arma fuera | 07B |
| Precisión | permisos de `consultarCuotasDeGrupo` / `consultarSaldo` / `consultarPagoOnline` / `obtenerComprobante` | «si es Socio» | RN-20 con `GrupoVigenteDeSocio` cuando falta el permiso de administración | sin comparar tipos | 07B |
| Precisión | `confirmarResultadoPasarela` | sec_cu35_p7/p8 | resultado nulo → ANOMALIA_PAGO; rechazo sobre VENCIDO solo guarda la respuesta | — | sec_cu35_p7 |
| Precisión | `vencerPagosPendientes` | `pago.vencer(ahora)` | `vencer("Abandonado")`; sin idPagoPasarela o con error de la pasarela → abandonado | firma de `Pago.vencer(motivo)` | 07B |
| Agregado | `BrokerPago.restaurar(T, Cuota, Comprobante, Long[])` abstracto, `estadoDe(fila)`, `recordarClaves(...)`; mapa privado `pendientes` en los brokers | — | resolver asociaciones a uno | 07C (regla de asociaciones) | 07C BrokerPago |
| Cambio | `BrokerPagoOnline/Manual/ConSaldo` | el esqueleto redefinía `tabla`, `valoresInsercion`, `valoresActualizacion` | se heredan de `BrokerPago` | evitar duplicación (JOINED) | modelo global |
| Precisión | `BrokerConfiguracionPasarela.consultaBase` | `SELECT *` | `CAST(id AS BIGINT)` | clave SMALLINT vs `Long` en el mapa de identidad | 07C |
| Precisión | `BrokerItemCuota` | solo lectura | `valoresInsercion` describe columnas; las inserta `BrokerCuota.guardarPartes` con `ejecutarActualizacion` | el ítem no conoce su cuota | 07C |
| Agregado | `NotificacionPasarelaRequest`: setters, `setData(Map)`, `@JsonAlias("type")`, constructor | 2 atributos | acepta el JSON de Mercado Pago | — | 07B pagos.web |
| Agregado | `WebhookPasarelaController.firmaValida(...)` (paquete) | «verifica la firma» | HMAC de MP; sin clave → 401 | — | 07B |
| Precisión | `ManejadorErroresWebhook.manejarDatosInvalidos` | Exception | `HttpMessageNotReadable`, `MissingRequestHeader`, `MethodArgumentTypeMismatch`, `IllegalArgumentException` | — | 07B |
| Agregado | `ServicioPagos`/`PlanificadorPagos`: constante `MOTIVO_ABANDONADO` | — | «Abandonado» | RN-22 | — |
| Precisión | `MenuCuotas` | opción del 11.4.1 | área «Pagos», orden 79 | el diseño no fija área | MODELO §11.4.1 |
| Precisión | `GeneradorComprobante.generar` | — | si el pago ya tiene comprobante lo devuelve; exige APROBADO o ACREDITADO; `formatear` (paquete) | UNIQUE pago_id | 07B |
| TEMPORAL | `GruposVigentesSinCuota(String)`, `GrupoVigenteDeSocio(Long)` | constructores del 11.8.4 | commit `775062d` en grupos.persistencia | compilar sin el módulo socios | descartar al unir |

### Módulo pagos.ui y reportes

| Tipo (Cambio/Agregado/Precisión) | Elemento | Qué dice el diseño | Qué hace el código | Motivo | Documentos a actualizar |
|---|---|---|---|---|---|
| Agregado | Constructores de `ArchivoExportado`, `Totales`, `ResultadoReporte`, `FilaUsoCancha`, `Indicadores` | Solo atributos (objetos de datos) | Constructor público con todos los atributos | Objetos inmutables de salida | 07B, modelo global |
| Agregado | `FiltroReporte(desde, hasta)` | Constructor vacío + propiedades | Además constructor de conveniencia | Vistas y pruebas | 07B, modelo global |
| Agregado | `FilaCuotaDeudor`: `cuotasCobradas: Integer`, `importeCobrado: Dinero`, `cuotasVencidas: Integer`, `importeVencido: Dinero` (+ getters, constructor de 9 parámetros) | 5 atributos (idGrupo, titular, dniTitular, cuotasAdeudadas, deudaTotal) | 9 atributos; una fila por grupo con cuotas emitidas en el período | Con 5 atributos `calcularTotales` no puede obtener cobradas, pendientes y vencidas con importes (paso 6 de CU-39) | 07B, MODELO 11.6/11.8.4, modelo global, 07C (consulta 65) |
| Agregado | `Reporte`: ganchos `# titulo(): String`, `# columnas(): List<String>`, `# celdas(fila: Object): List<Object>` (abstractos) y constructor protegido | `armarResultado` arma título, columnas y filas sin decir de dónde | Las subclases los implementan; `armarResultado` los usa | Hacer genérico el paso 7 | 07B (Reporte, ReporteUsoCanchas, ReporteCuotasDeudores), pat_reportes, modelo global |
| Precisión | `Reporte.generar` / filtro del resultado | `armarResultado(filas, totales)` | `generar` llama a un auxiliar privado `armarResultado(filas, totales, filtro)` que invoca el redefinible de 2 parámetros y asocia el filtro al `ResultadoReporte` | `ResultadoReporte.filtro` existe pero el paso no lo recibe | 07B, sec_cu38_p3 (nota) |
| Agregado | `ReporteUsoCanchas.consultas`, `ReporteCuotasDeudores.consultas` (constructor) | «Atributo común `- consultas`» en 07B; faltaba en el esqueleto | Atributo final por constructor; ambas `@Component` | Inyección | modelo global |
| Precisión | `Reporte.validarFiltro` | Período incompleto o desde > hasta | Además rechaza períodos de más de 12 meses | 07A P-32 «el período máximo de 12 meses lo verifica la fachada» | 07B |
| Agregado | Constantes públicas `ReporteUsoCanchas.TOTAL_*`, `ReporteCuotasDeudores.CUOTAS_*/IMPORTE_*/GRUPOS_DEUDORES`, `Indicadores.RESERVAS_HOY…CANCHAS_MAS_USADAS`, `ExportadorExcel/ExportadorPdf.TIPO_CONTENIDO`, `DetalleComprobante.COMPROBANTE_PAGO/CONSTANCIA_ACREDITACION` | No se nombran | Claves de totales, nombres de `noDisponibles`, tipos MIME | Evitar textos repetidos | 07B |
| Precisión | `ServicioReportes(...)` constructor | Mapas `reportes` y `exportadores` | Recibe los 2 reportes y los 2 exportadores concretos y arma `EnumMap`s | Inyección de Spring | 07B |
| Agregado | `ConsultasReportes`: atributo `transaccionAnidada: TransactionTemplate` y parámetro de constructor `PlatformTransactionManager` | Solo `fachadaPersistencia` | Cada indicador en `PROPAGATION_NESTED` (punto de guardado) | En PostgreSQL un error anula la transacción y FA1 de CU-40 no funcionaría | 07B, 07C, MODELO 11.8.5, sec_cu40 (nota) |
| Precisión | Consultas 64–71 | Solo nombre, parámetros y resultado | SQL en las clases (ver «Decisiones»); ocupación sobre horas de atención; recaudación con pagos APROBADOS en hora local | El diseño no da el SQL | 07C |
| Agregado | Constructores de las consultas 64–71 | Atributos | Constructor con los atributos | Se crean con `new` | modelo global |
| Agregado | `ResumenIndicadores.noDisponible(nombre): boolean` | Record sin métodos de instancia | Consulta de conveniencia | Vista sin lógica | 07B, MODELO 11.6.1 |
| Agregado | `PresentadorPagoManual.idGrupo: Long` (privado) | Atributos: 4 fachadas | Estado de pantalla para `alElegirGrupo(idGrupo)` tras un error | sec_cu36_p2 lo llama sin decir de dónde sale | 07B, modelo global |
| Precisión | `PresentadorPagoManual.alRegistrar` en error | `mostrarError` + `alElegirGrupo(idGrupo)` | Además `cargar()` (recarga medios) | 07A: «recarga los medios» en FA5 | sec_cu36_p2 |
| Precisión | `PresentadorMediosPago.alGuardar` | La fachada devuelve «configuración (habilitada o motivo)» | `configurarMediosYPasarela` es `void`: se vuelve a llamar a `consultarMediosYPasarela` y se compara | Firma del esqueleto | sec_cu34_p2, 07B |
| Agregado | `PresentadorResultadoPago.getUltimoEstado()`, `getIntentos()`; constantes `ESTADO_PENDIENTE`, `MAXIMO_INTENTOS`, `ESPERA` (paquete) | No existen | Lectura del estado para las pruebas | Pruebas del diagrama de estados | 07B |
| Precisión | `PresentadorResultadoPago.intentos` | Diagrama: `intentos = 0` al entrar e `intentos++` al pasar de Esperando a Consultando | Se incrementa al inicio de cada `consultar()`; con 10 consultas pasa a Sin confirmar | Mismo comportamiento («hasta 10 veces», «en el décimo intento») sin un método extra | est_resultado_pago |
| Precisión | `VistaResultadoPago` | `mostrarEstado` dentro de `UI.access` | También `mostrarEsperaConfirmacion`, `mostrarError`, `mostrarMensaje` (redefinidos) dentro de `UI.access`; la `UI` se guarda en `alEntrar` | Se llaman desde el hilo del planificador | 07B |
| Agregado | `VistaSimuladorPasarela implements BeforeEnterObserver` (`beforeEnter`) | Vista pública `VistaBase` | Lee `idPreferencia` de la ruta | `VistaBase` no tiene `alEntrar` | 07B, modelo global |
| Precisión | `RegistradorRutaSimulador` | `RouteConfiguration` si el adaptador es `PasarelaSimuladaAdapter` | `RouteConfiguration.forRegistry(ApplicationRouteRegistry...)`, `AopUtils.getTargetClass`, `@SpringComponent implements VaadinServiceInitListener` | En `serviceInit` no hay `VaadinService` actual; proxies | 07B |
| Precisión | `PresentadorSimuladorPasarela.cargar` | — | Si `obtenerIntencion` devuelve null → `ErrorNegocio` «La intención de pago no existe o venció» | Caso no descripto | 07A P-27 |
| Precisión | `PresentadorPagosComprobantes.cargar` | Saldo solo para el socio | Administrador: saldo si filtró un grupo; si no, `mostrarSaldo(null)` | 07A «para el administrador, cuando filtra por un grupo» | sec_cu37_p1 |
| Precisión | `PresentadorPagosComprobantes.alVerComprobante(null)` | — | Muestra «Sin comprobante…» (la vista no muestra botón en ese caso) | Robustez | — |
| Precisión | Vistas P-32/P-33/P-28 | Valor inicial «mes en curso» / «últimos 12 meses» | La vista fija las fechas iniciales con `LocalDate.now(ZONA_CLUB)` | Presentación del valor inicial | 07A |
| Precisión | `VistaPagosComprobantes` usa `Grid` (no `TablaDatos`) para pagos | Compone `TablaDatos` | `Grid` con columna de componente condicional («Ver comprobante»/«Ver constancia»/«-») y columna de grupo ocultable | `TablaDatos` no permite ocultar columnas ni acción condicional | 07A |
| Precisión | `MenuReportes`/`MenuPagos` | Etiqueta, ruta, permiso | Áreas «Inicio», «Pagos», «Reportes» y órdenes 1, 80–82, 90–91 | El diseño no fija área ni orden | MODELO 11.4.1 |
| Precisión | `ExportadorExcel` | Apache POI | Ancho de columna fijo; nombre `reporte-<titulo>-<desde>_<hasta>.xlsx/.pdf`; errores → `ErrorNegocio("El archivo no pudo generarse")` | Sin fuentes AWT en Docker; FA3 | 07B |


## Versión 7.0 (29/11/2026)

Cambios del código que pide MODELO §12 a partir de la «Guía de errores de la documentación 6.1»: tipo 5 (el código
no hacía lo que dicen 07A/02D, §12.4) y la dependencia de `ServicioAgenda` hacia `compartido.ui` (§12.3). El ciclo de
dominio se rompió con la opción A de `docs/PROPUESTA_CICLO_DOMINIO_7.0.md` (MODELO §12.1; tabla D7). Los literales que ya
mostraba la app no se cambiaron (§12.5: los copia el documento). Columna «Diagramas»: lo que tienen que actualizar
las sesiones de documentación.

### Núcleo compartido y arquitectura

| # | Tipo | CU | Elemento | Antes (6.1) | Ahora (7.0) | Diagramas |
|---|---|---|---|---|---|---|
| S7-1 | Agregado | — | `compartido.dominio.Formato` (final; `ES_AR`, `fecha`, `hora`, `fechaHora`, `dinero`) | El formateo estaba solo en `compartido.ui.FormatoUI` | Formateo es-AR para las capas de aplicación y dominio | 07B compartido.dominio, modelo global |
| S7-2 | Cambio | CU-26 | `ServicioAgenda` (mensaje de fecha fuera de rango en `consultarDisponibilidad`) | `import compartido.ui.FormatoUI` | Usa `Formato.fecha`; ninguna clase fuera de `ui` depende de `ui` (lo verifica `ArquitecturaCapasTest`) | 07B Figuras 27, 28 y 30 (las notas pasan a ser ciertas), 04B |
| S7-3 | Cambio | todos | `FormatoUI` | Implementaba el formateo | Misma API; delega en `Formato` (`ES_AR = Formato.ES_AR`) | 07B compartido.ui (dependencia `FormatoUI ..> Formato`) |
| S7-4 | Agregado | CU-24 | `compartido.ui.SelectorHora extends TimePicker` (`CONFIGURACION_24_HORAS = es-ES`) | `new TimePicker("Apertura"/"Cierre")` con la configuración es-AR de la sesión: el navegador mostraba 12 h con «p. m.», que el componente no interpreta (22:00 → 10:00) | Todo selector de hora es un `SelectorHora`: HH:MM en 24 h | 07A P-17 (Componentes Vaadin), 07B compartido.ui, modelo global |
| S7-5 | Cambio | CU-24 | `VistaDisponibilidadClub.construir` | `TimePicker` | `SelectorHora` para Apertura y Cierre | 07B agenda.ui |
| S7-6 | Agregado | varios | `TablaDatos.agregarColumnaAccion(texto, accion, visible: Predicate<T>)` | El botón de acción aparecía en todas las filas | Sobrecarga que muestra el botón solo en las filas que cumplen la condición; la de dos parámetros delega con `fila -> true` | 07B compartido.ui, modelo global |
| S7-7 | Cambio | CU-12 | `MenuNavegacion.alCerrarSesion` | `setLocation("inicio-sesion")` y luego `cerrarSesion()` (G-26) | Solo `cierreSesion.cerrarSesion()`; la navegación la hace `RegistroSesionWeb.cerrar(aviso)` antes de invalidar la sesión | sec_cu12 |

### accesos (CU-01, CU-12, CU-14, CU-15, CU-17)

| # | Tipo | CU | Elemento | Antes (6.1) | Ahora (7.0) | Diagramas |
|---|---|---|---|---|---|---|
| A7-1 | Agregado | CU-12, CU-15, CU-17 | `accesos.ui.AvisoInicioSesion` (enum `SESION_CERRADA`, `CUENTA_DESACTIVADA`; `PARAMETRO = "aviso"`, `ruta()`, `texto()`, `desdeCodigo(codigo)`) | — | Aviso que P-01 muestra después de un cierre de sesión; viaja como `inicio-sesion?aviso=<código>` porque la sesión ya no existe | 07B accesos.ui, modelo global |
| A7-2 | Cambio | CU-12, CU-15, CU-17 | `RegistroSesionWeb.cerrar()` → `cerrar(aviso: AvisoInicioSesion)` (y `RegistroSesionVaadin`) | Navegaba a `inicio-sesion` | Navega a `aviso.ruta()` y luego invalida la sesión | 07B, sec_cu12 |
| A7-3 | Cambio | CU-12 | `PresentadorCierreSesion.cerrarSesion` | `registroSesion.cerrar()`; P-01 no mostraba «Sesión cerrada» | `registroSesion.cerrar(SESION_CERRADA)`: P-01 muestra «Sesión cerrada» (07A, paso 5) | sec_cu12 |
| A7-4 | Agregado | CU-12, CU-15, CU-17 | `PresentadorInicioSesion.alEntrar(codigoAviso)`; `VistaInicioSesion implements BeforeEnterObserver` (`beforeEnter` lee el parámetro `aviso`) | — | Muestra el texto del aviso con `mostrarMensaje` | 07B accesos.ui |
| A7-5 | Cambio | CU-17 | `PresentadorCuentasAdministrador.alDesactivar(idUsuario)`; constructor `(servicioAccesos, reloj, registroSesion)` | Tras desactivar la propia cuenta mostraba el éxito, recargaba y la sesión ya invalidada terminaba en un recuadro de error técnico | Si es la cuenta de la sesión (`consultarSesionActual().getIdUsuario()`): `registroSesion.cerrar(CUENTA_DESACTIVADA)` → P-01 con «Su cuenta fue desactivada» (02D CU-17, flujo Desactivación de la propia cuenta) | sec_cu17, 07B |
| A7-6 | Agregado | CU-17 | `PresentadorCuentasAdministrador.alElegirDesactivar(fila)`, `esCuentaDeLaSesion(id)` (privado); `PantallaCuentasAdministrador.pedirConfirmacionDesactivacion(fila, propia)` | La vista abría el diálogo por su cuenta (`confirmarDesactivacion` privado) | El presentador decide si es la propia cuenta y el diálogo agrega «Está por desactivar su propia cuenta: se cerrará su sesión» (07A Observaciones) | sec_cu17, 07B |
| A7-7 | Cambio | CU-14, CU-15, CU-17 | `VistaCuentasAdministrador` (columnas de acción) | «Modificar acceso» y «Desactivar» en todas las filas | «Modificar acceso» solo en cuentas activas, «Ver» en las inactivas, «Desactivar» solo en administradores activos (07A P-13) | 07A Figura 32 |
| A7-8 | Agregado | CU-15, CU-17 | `FilaCuenta.activa()`, `FilaCuenta.esAdministradorActivo()` | — | Condiciones de las acciones por fila | 07B |
| A7-9 | Cambio | CU-15 | `PresentadorCuentasAdministrador.alBuscar(texto)` | Texto vacío listaba todas las cuentas; sin resultados, grilla vacía | Vacío → listado de administradores; 1 o más de 60 caracteres → «Ingrese de 2 a 60 caracteres para buscar.»; sin resultados → «No hay coincidencias» (07A P-13) | sec_cu15_p1 |
| A7-10 | Cambio | CU-15 | `ServicioAccesos.modificarDatosAcceso` | `invalidarSesionesDe` solo si cambiaba la clave | Siempre revoca los tokens e invalida las sesiones de la cuenta (02D CU-15) | sec_cu15_p3 |
| A7-11 | Cambio | CU-15 | `PresentadorFormularioCuenta.alModificar`; constructor `(servicioAccesos, registroSesion)` | Siempre volvía a P-13 | Si modificó su propia cuenta: `registroSesion.cerrar(SESION_CERRADA)` → P-01 (07A P-14, Observaciones) | sec_cu15_p2 |
| A7-12 | Cambio | CU-15 | `VistaFormularioCuenta.mostrarModificacion` | Cuenta inactiva editable y con «Guardar» | Cuenta inactiva: usuario y correo de solo lectura, sin contraseña ni «Guardar» (flujo Cuenta inactiva) | 07A Figura 34 |
| A7-13 | Agregado | CU-01, CU-14 | `Usuario.PATRON_USERNAME`, `Usuario.MENSAJE_USERNAME` (public static final) | El alta del socio no validaba el usuario; la del administrador solo 4–50 sin espacios | Usuario nuevo: 4 a 50 letras, dígitos, punto y guion | 07B accesos.dominio (constantes con «+»), modelo global |
| A7-14 | Cambio | CU-14 | `ServicioAccesos.crearAdministrador`; `VistaFormularioCuenta.mostrarAlta` (validador del usuario) | 4–50 sin espacios | Además `Usuario.PATRON_USERNAME` (07A P-14) | sec_cu14_p2 |

### socios (CU-01, CU-02)

| # | Tipo | CU | Elemento | Antes (6.1) | Ahora (7.0) | Diagramas |
|---|---|---|---|---|---|---|
| SO7-1 | Cambio | CU-01, CU-02 | `Socio.aplicarDatos` (lo usan el constructor y `actualizarDatos`); constantes `PATRON_NOMBRE`, `PATRON_TELEFONO`, `LARGO_MAXIMO_DIRECCION`, `MENSAJE_NOMBRE`, `MENSAJE_TELEFONO`, `MENSAJE_DIRECCION` | Nombre y apellido solo obligatorios («Ana3» se aceptaba); teléfono y dirección sin validar | Nombre y apellido: 1 a 60 letras, espacios, apóstrofo y guion; teléfono: hasta 30 dígitos, espacios, «+» y guion; dirección: hasta 150 (07A P-07) | 07B socios.dominio, modelo global, sec_cu01_p3 / sec_cu02 (sin mensajes nuevos) |
| SO7-2 | Cambio | CU-01 | `ServicioSocios.registrarSocio` (constantes privadas `PATRON_EMAIL`, `LARGO_MAXIMO_EMAIL`) | No validaba el formato del usuario ni el largo del correo; correo tal como se escribió | Recorta el usuario y pasa el correo a minúsculas antes de validar; usuario con `Usuario.PATRON_USERNAME`, correo con formato y hasta 120 (07A P-07: «Se guarda en minúsculas») | sec_cu01_p3 |
| SO7-3 | Cambio | CU-01, CU-02 | `VistaFormularioSocio` (validadores del `Binder`) | Nombre/apellido solo largo; teléfono, dirección, usuario sin validador | Mismas reglas que SO7-1/SO7-2 junto al campo; el del usuario no aplica cuando el campo está oculto (modificación) | 07A P-07 |

### cuotas, pagos, configuración y P-03 (CU-13, CU-35, CU-36, CU-37, CU-41)

| # | Tipo | CU | Elemento | Antes (6.1) | Ahora (7.0) | Diagramas |
|---|---|---|---|---|---|---|
| P7-1 | Cambio | CU-35 | `PresentadorEstadoCuenta.cargar` (constante `MENSAJE_PAGO_DESHABILITADO`) | Con la pasarela deshabilitada el titular no veía botones ni explicación | Titular + pasarela deshabilitada + cuota pagable → «El pago puede realizarse en la administración del club» (flujo Pago online deshabilitado) | sec_cu35_p1 |
| P7-2 | Cambio | CU-35 | `VistaEstadoCuenta.acciones` | «Pagar online» seguía habilitado mientras se creaba la intención | `setDisableOnClick(true)`; la recarga tras un error lo vuelve a crear habilitado | 07A P-25 |
| P7-3 | Cambio | CU-35 | `PasarelaSimuladaAdapter`: constructor `(urlBase, servicioPagos, reloj)`, `obtenerIntencion`, `resolverPago`, `vencida(intencion)` (privado) | Una intención vencida seguía ofreciendo Aprobar/Rechazar | Intención inexistente o vencida (`venceEn` anterior a `reloj.ahora()`): `obtenerIntencion` devuelve `null` (P-27 no ofrece botones) y `resolverPago` lanza `ErrorNegocio` sin notificar | 07B pagos.integracion, sec_cu35 (P-27) |
| P7-4 | Agregado | CU-37 | `PresentadorPagosComprobantes.cargarInicial(filtro)` y `cargar(filtro, inicial)` (privado); `VistaPagosComprobantes.leerFiltro()` (privado) | Sin pagos, la primera carga mostraba «Ningún pago cumple el filtro» por el rango inicial | Carga inicial sin pagos → «No hay pagos registrados» (flujo Sin pagos); «Filtrar» conserva su mensaje | sec_cu37 |
| P7-5 | Cambio | CU-36 | `PresentadorPagoManual.alBuscarGrupo`; `VistaPagoManual.marcarCampo` | Búsqueda vacía o de 1 carácter listaba grupos | 2 a 60 caracteres; si no, marca el campo «Buscar grupo» con «Ingrese entre 2 y 60 caracteres» sin llamar a la fachada | sec_cu36_p1 |
| P7-6 | Agregado | CU-41 | `DisposicionPrincipal.actualizarNombreClub()`; `PantallaConfiguracionClub.actualizarNombreClub()` (implementada en `VistaConfiguracionClub`); `PresentadorConfiguracionClub.alGuardar` la llama | El encabezado seguía con el nombre anterior hasta recargar | Después de guardar, el encabezado muestra el nombre nuevo (07A P-34) | sec_cu41, 07B |
| P7-7 | Cambio | CU-13 | `VistaRestablecerClave.beforeEnter` (constante `RUTA`) | El token quedaba en la barra de direcciones | Después de leerlo, `history.replaceState(null, "restablecer-clave")` antes de responder (07A P-03) | 07A P-03 |

### recursos, agenda y reservas (CU-20, CU-23, CU-26 a CU-33)

| # | Tipo | CU | Elemento | Antes (6.1) | Ahora (7.0) | Diagramas |
|---|---|---|---|---|---|---|
| R7-1 | Agregado | CU-20, CU-23 | `PresentadorDeportes.alConflicto`, `PresentadorCanchas.alConflicto` (atributos `idDeporteEnBaja`, `idCanchaEnBaja`) | Un conflicto al confirmar la baja solo mostraba el mensaje | Si ocurre en el segundo paso de la baja: mensaje por omisión, recarga la grilla y repite `alDesactivar(id)` con la lista actualizada (02D «Vuelve al paso 3») | sec_cu20, sec_cu23 |
| R7-2 | Cambio | CU-23 | `VistaCanchas` (columna «Desactivar») | En todas las filas | Solo en canchas activas (`FilaCancha::activa`, 07A P-16) | 07A P-16 |
| R7-3 | Cambio | CU-26 | `PresentadorDisponibilidadCanchas.cargar`, `alCambiarDeporte`, `alConsultar`, `mostrarRangoCalendario` | Deporte opcional (sin deporte se listaban turnos de todos), canchas de todos los deportes, calendario desde ahora + anticipación mínima | Deporte obligatorio («Elija el deporte.»), primer deporte activo por omisión y canchas de ese deporte; calendario de hoy a hoy + `anticipacionMaximaDias`, valor inicial hoy (07A P-19) | sec_cu26_p1/p2 |
| R7-4 | Agregado | CU-26 | `PantallaDisponibilidadCanchas.mostrarSinDeportes(mensaje)` | Sin deportes activos los filtros seguían habilitados | Deshabilita filtros y «Consultar» y reemplaza la grilla por el mensaje (flujo Sin deportes activos) | sec_cu26_p1, 07B |
| R7-5 | Cambio | CU-26, CU-27, CU-28 | `VistaDisponibilidadCanchas` (columna «Reservar») | En todos los turnos | Solo en turnos LIBRE (07A P-19) | 07A P-19 |
| R7-6 | Cambio | CU-31, CU-32, CU-33 | `VistaReservasClub` (columnas «Modificar»/«Cancelar», predicado privado `confirmada`) | En todas las filas | Solo en reservas CONFIRMADA (07A P-22) | 07A P-22 |
| R7-7 | Cambio | CU-33 | `ServicioReservas.cancelarReservaAdministrativa` (constantes `MOTIVO_MINIMO`, `MOTIVO_MAXIMO`) | Motivo solo obligatorio | 3 a 200 caracteres: `ErrorNegocio("motivo", "El motivo debe tener entre 3 y 200 caracteres.")` (07A diálogo de cancelación) | sec_cu33 |
| R7-8 | Agregado | CU-30, CU-33 | `PresentadorMisReservas.recargarConDetalle`, `PresentadorReservasClub.recargarConDetalle` (privados; atributo `idReservaEnCurso`) | Tras cancelar o ante un conflicto se vaciaba el detalle | Recarga la grilla y vuelve a mostrar el detalle de la reserva (07A P-21/P-22) | sec_cu30, sec_cu33 |
| R7-9 | Agregado | CU-29 | `PresentadorMisReservas.cargarInicial()`; `PantallaMisReservas.mostrarFiltro(desde, hasta, estado)` | Primera carga sin filtro (todos los estados y fechas) | Estado «Vigentes» (CONFIRMADA) y de hoy a hoy + 30 (07A P-21) | sec_cu29 |
| R7-10 | Cambio | CU-29, CU-31 | `FiltroReservas.validar()` (constante `AMPLITUD_MAXIMA_DIAS = 366`) | Sin tope | `hasta − desde` de hasta 366 días; si no, `ErrorNegocio("hasta", …)` (07A P-21, P-22) | sec_cu29, sec_cu31 |
| R7-11 | Cambio | CU-27, CU-28 | `DialogoConfirmarReserva` («Confirmar» con `setDisableOnClick`); `PantallaConfirmarReserva.habilitarConfirmacion(habilitado)`; `PresentadorConfirmarReserva.alConfirmar` | El botón seguía habilitado mientras se procesaba | Se deshabilita y vuelve a habilitarse si la fachada rechaza (07A P-20) | sec_cu27, sec_cu28 |
| R7-12 | Cambio | CU-28 | `PantallaDisponibilidadCanchas.abrirConfirmacion(turno, idSocio, socio)`, `DialogoConfirmarReserva(presentador, turno, idSocio, socio)`, `PresentadorConfirmarReserva.alAbrir(turno, idSocio, socio)` | P-20 mostraba «Socio n.º id» | Muestra «apellido, nombre (DNI)» del socio elegido (07A P-20) | sec_cu28, 07B |
| R7-13 | Cambio | CU-28 | `PresentadorDisponibilidadCanchas.alBuscarSocio` | Texto libre (vacío listaba a todos) y socios inactivos | 2 a 60 caracteres; solo socios ACTIVA (`CriterioBusquedaSocio` con `EstadoCuenta.ACTIVA`) (07A P-19 modo administrador) | sec_cu28 |
| R7-14 | Cambio | CU-32 | `PresentadorModificarReserva.alGuardar` (atributo `ultimoFiltroTurnos`); constante `ValidadorTurnoLibre.MENSAJE_TURNO_OCUPADO` | Tras «turno ocupado» la grilla quedaba vieja | Vuelve a consultar los turnos con el último filtro (02D 13.2, 07A P-23). Reconoce el caso por el texto del `ErrorNegocio`, igual en `ValidadorTurnoLibre` y en la traducción de 23P01 de `BrokerBaseDatos` | sec_cu32 |

### socios y grupos (CU-02 a CU-10)

| # | Tipo | CU | Elemento | Antes (6.1) | Ahora (7.0) | Diagramas |
|---|---|---|---|---|---|---|
| G7-1 | Agregado | CU-02, CU-04 | `PresentadorListadoSocios.alEntrar()` (atributo `ultimoCriterio`); `PantallaListadoSocios.mostrarCriterio(criterio)` | Al entrar buscaba sin estado (activos e inactivos) y olvidaba la búsqueda | Estado inicial ACTIVA y se conserva el último criterio al volver de la ficha (07A P-06) | sec_cu02/sec_cu04 (P-06) |
| G7-2 | Cambio | CU-02 | `PresentadorFormularioSocio.alGuardar` (atributo `categoriaActual`, `detectarCategoria` privado) | Un error en `idCategoria` solo marcaba el campo | Marca el campo y recarga las categorías activas, conservando la actual del socio (02D FA5) | sec_cu02 |
| G7-3 | Cambio | CU-02 | `VistaFormularioSocio.mostrarFormulario` | Correo visible de solo lectura en la modificación | Correo oculto; sus validadores no aplican mientras está oculto (07A P-07) | 07A P-07 |
| G7-4 | Cambio | CU-02, CU-03, CU-07 | `VistaFichaSocio.mostrarFicha` | Con el socio inactivo solo se ocultaba «Desactivar» | También «Modificar», «Modificar acceso» y «Asociar»; agrega «Socio dado de baja» (07A P-08) | 07A P-08 |
| G7-5 | Cambio | CU-03 | `PresentadorDesactivarSocio.alAbrir` (`consultarAfectadas` privado) | Socio ya inactivo: el diálogo quedaba abierto | Muestra el motivo, cierra el diálogo y recarga P-08 (FA1) | sec_cu03_p1 |
| G7-6 | Cambio | CU-03 | `PresentadorDesactivarSocio.alConfirmar` (`registrandoError` privado) | Titular inválido: solo el mensaje | Quita el candidato rechazado y repite el primer paso (FA6, 02D «Vuelve al paso 3») | sec_cu03_p2 |
| G7-7 | Cambio | CU-05 | `ResumenPerfil.desde` (`MAXIMO_PROXIMAS_RESERVAS = 5`); `PresentadorInicioSocio.cargar`; `VistaInicioSocio` | Todas las próximas reservas; sin aviso de cuota vencida | Hasta 5, por fecha y hora; con la cuota VENCIDA muestra «Su grupo tiene una cuota vencida: no podrá registrar reservas nuevas hasta pagarla» (07A P-05) | sec_cu05 |
| G7-8 | Agregado | CU-08, CU-09, CU-10 | `FichaGrupo.admiteDesignarTitular(fila)`, `FichaGrupo.admiteQuitar(fila)`; `VistaGrupoFamiliar` | Acciones en todas las filas (se podía designar al mismo titular) | «Designar titular» solo en integrantes activos no titulares de un grupo vigente; «Quitar» solo en no titulares de un grupo vigente con más de un integrante; sin «Asociar» si el grupo no es vigente (07A P-11) | 07A P-11, 07B |
| G7-9 | Cambio | CU-08, CU-09, CU-10 | `PresentadorGrupoFamiliar.alCambiarTitular`, `alQuitar`, `alBuscarGrupo` | Sin recarga tras un error; con un resultado solo listaba | Recarga el grupo si la fachada rechaza; con un único resultado abre el detalle (07A P-11) | sec_cu08, sec_cu09, sec_cu10 |
| G7-10 | Cambio | CU-07 | `PresentadorAsociarSocio.alBuscar` (`MENSAJE_TEXTO`); `DialogoAsociarSocio` | Texto vacío listaba todos; «Confirmar» siempre habilitado | 2 a 60 caracteres en el campo `texto`; «Confirmar» se habilita al elegir un grupo (07A P-12) | sec_cu07 |
| G7-11 | Agregado | CU-06 | `PantallaCategorias.marcarActiva()`; `PresentadorCategorias.alGuardar`; `VistaCategorias` (validadores `hastaDosDecimales`, `noSuperaMaximo`, `CampoDinero.montoIngresado()`) | «Categoría en uso» no volvía a marcar «Activa»; el importe se redondeaba y no tenía tope | Vuelve a marcar «Activa» y muestra el motivo; importe con hasta 2 decimales y hasta 9.999.999.999,99 (07A P-10) | sec_cu06 |

### Ciclo de dominio: opción A (C1 + S1), decidida por el usuario (MODELO §12.1)

Antes: el grafo de dominio tenía la componente {cuotas, pagos, socios, grupos} con cuatro ciclos (cuotas ↔ pagos,
socios ↔ grupos, cuotas → socios → grupos → cuotas y cuotas → pagos → socios → grupos → cuotas). Ahora es acíclico:
`accesos ← socios ← cuotas ← grupos`, `pagos → cuotas, socios, accesos` y el resto como antes. Lo verifican
`ArquitecturaCapasTest.elDominioNoTieneCiclosEntreModulos` y `herramientas/grafo_dominio.py` (imprime el grafo de
cualquier revisión: `python herramientas/grafo_dominio.py implementacion-6.0 HEAD`). Sin cambios de base de datos.

| # | Tipo | CU | Elemento | Antes (6.1) | Ahora (7.0) | Diagramas |
|---|---|---|---|---|---|---|
| D7-1 | Cambio | CU-35, CU-36, emisión con saldo | `Cuota.registrarPagoAprobado()` | `registrarPagoAprobado(pago: Pago)` | Sin parámetro (C1): el `Pago` no lo leía ningún estado; desaparece `cuotas ..> pagos` | 07B cuotas.dominio, modelo global, est_cuota (Fig. 153), pat_state_cuota (Fig. 139), sec_cu35_p7/p8, sec_cu36_p3, col_cu35_webhook, col_cu36, col_emision, 04B Figura 2 |
| D7-2 | Cambio | ídem | `EstadoCuota.registrarPagoAprobado(cuota)`, `EstadoCuotaPendiente`, `EstadoCuotaVencida` | `registrarPagoAprobado(cuota: Cuota, pago: Pago)` | `registrarPagoAprobado(cuota: Cuota)` | pat_state_cuota, 07B |
| D7-3 | Cambio | ídem | Llamadores `ServicioPagos` (aprobación del webhook y pago manual), `RegistradorPagoConSaldo.alCubrirCuotaConSaldo` | `cuota.registrarPagoAprobado(pago)` | `cuota.registrarPagoAprobado()` | sec_cu35_p7/p8, sec_cu36_p3, pat_observer_dominio |
| D7-4 | Cambio | todos los de socios y grupos | `Socio.idGrupoFamiliar: Long`, `getIdGrupoFamiliar()`, `asignarGrupoFamiliar(idGrupo: Long)`, `restaurarAsociaciones(categoria, idGrupoFamiliar: Long)` | `grupoFamiliar: GrupoFamiliar`, `getGrupoFamiliar()`, `asignarGrupoFamiliar(grupo)` | S1: el socio guarda solo el identificador; la asociación queda unidireccional `GrupoFamiliar → Socio` (`titular`, `integrantes`); desaparece `socios ..> grupos` | 07B socios.dominio, modelo global (asociación Socio–GrupoFamiliar unidireccional + atributo `idGrupoFamiliar`), 04B Figura 2, col_cu01 (Fig. 127) |
| D7-5 | Cambio | CU-01, CU-07, CU-09 | `GrupoFamiliar.agregarIntegrante` | `socio.asignarGrupoFamiliar(this)` | `socio.asignarGrupoFamiliar(getId())` | sec_cu01_p3, sec_cu07, col_cu01 |
| D7-6 | Cambio | CU-01 | `BrokerGrupoFamiliar.guardarPartes` | `put` de cada integrante | Antes del `put`, a los integrantes sin `idGrupoFamiliar` (alta de un grupo nuevo) les asigna el id recién generado | sec_cu01_p3 (1.10.x), col_cu01, 07C (sin cambios de tablas) |
| D7-7 | Cambio | todos | `BrokerSocio.cargarAsociaciones`, `valoresInsercion` | Materializaba el `GrupoFamiliar` con `fachada().get` | Restaura el id leído de `socio.grupo_familiar_id`; escribe `getIdGrupoFamiliar()` | 07C, pat_broker |
| D7-8 | Cambio | CU-03, CU-04, CU-07 | `ServicioSocios.grupoDe` (privado), `ServicioGruposFamiliares.asociarSocio` | `buscarUno(GrupoVigenteDeSocio).orElse(socio.getGrupoFamiliar())` | `…orElseGet(get(socio.getIdGrupoFamiliar(), GrupoFamiliar))` | sec_cu03, sec_cu04, sec_cu07, col_cu03 |
| D7-9 | Agregado | CU-02, CU-04 | `ServicioSocios.titularesEntre(socios): Set<Long>` (permiso GESTIONAR_SOCIOS) | La columna «Titular» de P-06 se calculaba con `socio.grupoFamiliar.esTitular(socio)` | La fachada obtiene el grupo de cada socio por id y devuelve los ids de los titulares | 07B socios.aplicacion, sec_cu02/sec_cu04 (P-06) |
| D7-10 | Cambio | CU-02, CU-04, CU-07, CU-10, CU-28 | `FilaSocio.desde(socio)` y nueva `FilaSocio.desde(socio, esTitular)`; `PresentadorListadoSocios.alBuscar` usa `titularesEntre` | `desde(socio)` navegaba al grupo | `desde(socio)` sin marca de titular (P-11 y P-19 no la muestran); `idGrupo` = `socio.getIdGrupoFamiliar()` | 07B socios.ui |

### Segunda ronda tipo 5 (registros 02D_7.0, 07A_7.0, 08A_7.0, 08B_7.0)

| # | Tipo | CU | Elemento | Antes | Ahora (7.0) | Diagramas |
|---|---|---|---|---|---|---|
| X7-1 | Cambio | CU-04 | `PresentadorFichaSocio`: constructor `(servicioSocios, servicioPagos, usuarioActual)`; `cargar(idSocio)` | P-08 no mostraba pagos (`DetalleSocio` con `List.of()`) | Pide `ServicioPagos.consultarPagos(usuario, filtro)` con `FiltroPagos.idGrupo` = grupo de la ficha (02D CU-04 paso 8, RF-04, 02D_7.0 T5-1) | sec_cu04, 07B socios.ui |
| X7-2 | Cambio | CU-04 | `DetalleSocio.desde(ficha, pagos: List<Pago>)` (antes `desde(ficha)`); `VistaFichaSocio` (sección «Pagos del grupo»: Fecha, Cuota, Importe, Origen, Medio, Estado; vacía: «Sin registros») | — | Usa `pagos.ui.FilaPago.desde` | 07A P-08 (agregar la sección), 07B |
| X7-3 | Agregado | CU-10 | `PresentadorGrupoFamiliar.alVerFicha(idSocio)`; `VistaGrupoFamiliar` (acción «Ver ficha» en la grilla de integrantes) | No había forma de ir de P-11 a P-08 | `navegarA("socios/ficha/" + id)` (CU-10 pasos 7-8) | sec_cu10, 07A P-11 (botón, no `RouterLink`) |
| X7-4 | Agregado | todos | `DisposicionPrincipal.tituloPara(ruta, opciones)` (estático, de paquete); `afterNavigation` | Título = primera opción cuya ruta es prefijo («Pagos y comprobantes» en P-30 y P-31) | Coincidencia exacta y, si no, el prefijo más largo (07A_7.0 A-T5-01) | 07B compartido.ui |
| X7-5 | Agregado | CU-35 | `PasarelaPago.obtenerResultadoPorReferencia(referencia: UUID)`; `PasarelaSimuladaAdapter`, `MercadoPagoAdapter` (`elegirPago(lista)` estático de paquete, `resultadoDe(id, mapa)` privado) | — | Consulta la pasarela por la referencia externa del pago (Mercado Pago: `GET /v1/payments/search?external_reference=…`) | 07B pagos.integracion, modelo global, 07C / 09 (puerto) |
| X7-6 | Cambio | CU-35 (tarea de 24 h) | `ServicioPagos.consultarSinFallar(pago: PagoOnline)` (privado; antes recibía `idPagoPasarela`), `vencerPagosPendientes` | El pago pendiente nunca tenía `idPagoPasarela`: vencía sin consultar y el FA8 no podía ocurrir | Con id consulta `obtenerResultado(id)`; sin id, `obtenerResultadoPorReferencia(referenciaExterna)` (02D CU-35 restricción, FA7 13.3, FA8) | sec_tmp_vencer_pagos, 06 Figuras 6/8/9 |
| X7-7 | Agregado | CU-26, CU-28, CU-32 | `FilaTurno.conOcupantes(turnos, reservas)` (y `ocupa` privado); `PresentadorDisponibilidadCanchas`: constructor `(servicioRecursos, servicioAgenda, servicioSocios, servicioReservas, usuarioActual, controlAcceso)`, `reservasDelDia(filtro)` privado; `PresentadorModificarReserva.reservasDelDia` privado | «Ocupado por» siempre vacío | El administrador ve «Apellido, Nombre» del socio en los turnos OCUPADO (reservas CONFIRMADA del día por cancha y horario); el socio no (RN-20, 02D CU-26; P-67). `TurnoDisponible.ocupadoPor` sigue en null | sec_cu26_p2, sec_cu28, sec_cu32, 07A P-19/P-23 |
| X7-8 | Cambio | CU-27, CU-28 | `DialogoConfirmarReserva` (párrafo «Costo: Sin costo»; `getConfirmacion()`) | Sin indicación de costo | Muestra «Costo: Sin costo» (RN-10, 02D CU-27 paso 2 y CU-28 paso 8) | 07A P-20 |
| X7-9 | Cambio | CU-27, CU-28 | `PantallaConfirmarReserva.cerrarConExito(confirmacion)` (antes sin parámetro); `PresentadorConfirmarReserva.confirmacion(reserva)` privado; `VistaDisponibilidadCanchas.abrirConfirmacion` | «La reserva quedó confirmada.» | CU-27: «Reserva confirmada para el dd/mm/aaaa de HH:MM a HH:MM en <cancha>»; CU-28: «Reserva registrada para Apellido, Nombre» (P-32) | sec_cu27, sec_cu28, 07A P-19/P-20 |
| X7-10 | Cambio | CU-30 | `VistaMisReservas.confirmarCancelacion` (constante `ACLARACION_CANCELACION`) | Solo la pregunta | Agrega «La cancelación no genera cargos ni reintegros. El turno quedará libre» (RN-10) | 07A diálogo de CU-30 |
| X7-11 | Agregado | CU-31 | `PantallaReservasClub.mostrarCanchas(opciones)`; `PresentadorReservasClub.alCambiarDeporte(idDeporte)`, `opcionesCancha` privado; `VistaReservasClub` (combo «Cancha», «Todas») | Sin filtro de cancha | Filtro «Cancha» acotado al deporte elegido; `FiltroReservas.idCancha` (RF-33) | sec_cu31, 07A P-22 |
| X7-12 | Cambio | CU-32 | `AuditorReservas.alOcurrir` (`agregarValores` privado) | Solo `fechaHora` | En la modificación registra `idCancha`, `cancha`, `fecha`, `horaInicio`, `horaFin` con sufijo `Anterior` y `Nuevo` (02D CU-32 paso 15) | sec_cu32, pat_observer |
| X7-13 | Cambio | CU-30, CU-33 | `ServicioReservas.cancelarReservaPropia(socio, idReserva, version)`, `cancelarReservaAdministrativa(administrador, idReserva, version, motivo)`, `verificarVersion(reserva, version)` privado (también lo usa `modificarReserva`); `PresentadorMisReservas.alCancelar(id, version)`, `PresentadorReservasClub.alCancelar(id, version, motivo)` | No recibían la versión mostrada | Si la versión cambió lanzan `ConcurrenciaException` → recarga con detalle (CU-30 FA5, CU-33 FA4) | sec_cu30, sec_cu33 |
| X7-14 | Cambio | CU-33 | `PantallaReservasClub.pedirMotivoCancelacion(fila: FilaReserva)` (antes `(idReserva)`); `DetalleReserva.aFila()` | Diálogo con texto fijo | Muestra «Reserva: socio · cancha · dd/mm/aaaa · HH:MM a HH:MM» antes del motivo (CU-33 paso 3) | sec_cu33, 07A diálogo de CU-33 |

### Recomendaciones aceptadas de `PREGUNTAS_7.0.md` (MODELO §12.2) que cambian el código

| # | P | CU | Elemento | Antes | Ahora (7.0) | Diagramas |
|---|---|---|---|---|---|---|
| Q7-1 | P-03 | CU-01, CU-02 | `DatosSocio`: `socios.aplicacion` → `socios.dominio` (mismo nombre) | `Socio` dependía de aplicación | Objeto de comando del dominio; imports en `ServicioSocios`, `PantallaFormularioSocio`, `PresentadorFormularioSocio`, `VistaFormularioSocio` | 07B (socios.dominio), modelo global, 04B Figura 27/regla 1 |
| Q7-2 | P-03 | CU-25 | `DatosReglaReserva`: `agenda.aplicacion` → `agenda.dominio` | `ReglaReserva` dependía de aplicación | Imports en `ServicioAgenda`, `PantallaReglasReserva`, `PresentadorReglasReserva`, `VistaReglasReserva` | 07B (agenda.dominio), modelo global |
| Q7-3 | P-03 | CU-35 | `ResultadoPasarela`: `pagos.integracion` → `pagos.dominio` | `PagoOnline` dependía de integración | Imports en `ServicioPagos`, `PasarelaPago`, `PasarelaSimuladaAdapter`, `MercadoPagoAdapter` | 07B (pagos.dominio / integracion), modelo global |
| Q7-4 | P-14 | CU-04 | `VistaFichaSocio` | Sin enlace | `RouterLink` «Volver al listado» a P-06 (`socios`); la sección de pagos es X7-1/X7-2 | 07A P-08 |
| Q7-5 | P-29 | CU-15 | `ServicioAccesos.modificarDatosAcceso`; `VistaFormularioCuenta.formatoSiCambia(actual)` (estático de paquete) | Al modificar: 4–50 sin espacios | Si el usuario cambia, además `Usuario.PATRON_USERNAME` (servidor y `Binder`) | sec_cu15_p3, 07A P-14 |
| Q7-6 | P-30 | CU-01 | `ServicioSocios.registrarSocio` | El rechazo de `PoliticaContrasenas.validar` salía sin campo | Se relanza como `ErrorNegocio("claveInicial", …)` | sec_cu01_p3 |
| Q7-7 | P-35 | CU-11, CU-15, CU-16 | `VistaInicioSesion` (ayuda de la casilla); `VistaFormularioCuenta.mostrarModificacion` (ícono informativo del tipo de cuenta y párrafo) | Sin textos de ayuda | «Solo para cuentas de socio, durante 30 días. No usar en equipos compartidos»; ícono con «El tipo de cuenta no se modifica. Si la persona necesita otro tipo de cuenta, se crea una cuenta nueva (CU-01 o CU-14)»; «Al guardar se cierran las sesiones abiertas de la cuenta» (solo cuentas activas). Literales del 07A 6.x | 07A P-01, P-14 |
| Q7-8 | P-39 | CU-03, CU-07, CU-27, CU-28 | `DialogoBase` (constructor protegido nuevo que agrega su `MensajeEstado`) | El `MensajeEstado` del diálogo no estaba en la pantalla | Primer hijo del diálogo, región `aria-live` en P-09, P-12 y P-20 (RNF-14) | 07B compartido.ui |
| Q7-9 | P-40 | CU-37 | `src/main/frontend/themes/club/styles.css` (`@media print`) | Sin CSS de impresión | Imprime solo `.comprobante-imprimible`; oculta `.no-imprimir`, la barra y el menú | 07A P-29 |
| Q7-10 | P-46 | todos | `orden` de las `OpcionMenu` en todos los `Menu*`; Javadoc de `OpcionMenu` y `MenuNavegacion.opcionesVisibles` | «Turnos disponibles» e «Inicio» con orden 10 | Valores únicos por área: Inicio 1, Instalaciones 10–13, Reservas 20–22, Mi club 30–31, Socios 40–42, Pagos 50–54, Administración 60–61, Reportes 70–71 (orden visible igual al de hoy) | 07A Fig. 29, 07B |
| Q7-11 | P-47 | CU-01, CU-03, CU-09, CU-20, CU-23, CU-36 | `Reloj` inyectado (último parámetro del constructor) en `ServicioSocios` (`desactivarSocio`), `ServicioGruposFamiliares` (`crearGrupoUnipersonal`), `ServicioRecursos` (`ahora()` de instancia), `PresentadorPagoManual` (`ahora()` nuevo; `VistaPagoManual.confirmar` lo usa) | `now(RelojSistema.ZONA_CLUB)` / `LocalDateTime.now()` | Hora del club desde `Reloj` | sec_cu03, sec_cu01_p3, sec_cu20, sec_cu23, sec_cu36 (participante `:Reloj`) |
| Q7-12 | P-48 | tarea de 24 h (CU-35) | `ServicioPagos.vencerPagosPendientes` (`@Transactional(readOnly = true)`), `vencerEnTransaccion(referencia, resultado, ahora)` privado; constructor con `TransactionTemplate` (`REQUIRES_NEW`) | Una transacción para todo el lote | Una transacción por pago (como `finalizarReservasCumplidas`); un error se registra y el lote sigue. Además relee el pago con bloqueo (`PagoPorReferenciaExterna(ref, true)`) y no lo toca si ya no está PENDIENTE | 06 Figuras 6/8/9 («transacciones propias»), sec_tmp_vencer_pagos |
| Q7-13 | P-49 | CU-38, CU-39 | `ServicioReportes(reportes: List<Reporte>, exportadores: List<ExportadorReporte>, controlAcceso, usuarioActual)`; `Reporte.tipo()` y `ExportadorReporte.formato()` abstractos | Recibía las clases concretas | Mapas por `tipo()`/`formato()`; un tipo o formato repetido → `IllegalStateException` | pat_reportes, 07B reportes |
| Q7-14 | P-50 | CU-37 | `ServicioPagos.obtenerComprobante` | Leía antes de verificar el permiso | Verifica `CONSULTAR_PAGOS_CLUB` o `CONSULTAR_PAGOS_PROPIOS` antes de leer | sec_cu37_p3 |
| Q7-15 | P-51 | CU-34 | `ServicioPagos.consultarMediosYPasarela` | Admitía `REGISTRAR_PAGO_MANUAL` | Solo `CONFIGURAR_PAGOS` | sec_cu34, 06 |
| Q7-16 | P-24 | CU-36 | `PresentadorPagoManual.alConflicto`; constante `ServicioPagos.MENSAJE_CUOTA_PAGADA` | Conflicto con el mensaje genérico | «La cuota ya fue pagada.» (la violación de `ux_pago_aprobado_por_cuota` ya daba ese texto) | sec_cu36_p3 |
| Q7-17 | P-21 | CU-28 | `PresentadorDisponibilidadCanchas.alElegirSocio` | Mostraba la última cuota emitida | Si `grupo.tieneCuotaVencida()`, muestra la cuota vencida más reciente (el mismo criterio que rechaza la reserva) | sec_cu28_p1, 07A P-19 |
| Q7-18 | P-22 | CU-30, CU-33 | `FilaReserva.desde(reserva, ahora)` y `DetalleReserva.desde(reserva, notificaciones, regla, ahora)` (componente nuevo `cancelable`); `Reloj` en `PresentadorMisReservas` y `PresentadorReservasClub`; `VistaMisReservas`, `VistaReservasClub` | «Cancelar» en reservas que ya comenzaron | Solo si `Reserva.esVigente(ahora)` (confirmada y sin comenzar) | 07A P-21/P-22, est_reserva |
| Q7-19 | P-27 | CU-32 | `PantallaModificarReserva.volverConDetalle(idReserva)`; `PresentadorReservasClub.cargarConDetalle(filtro, idReserva)`; `VistaReservasClub.PARAMETRO_RESERVA` | Volvía a P-22 sin detalle | Vuelve a P-22 con `?reserva=<id>` y muestra el detalle de la reserva modificada (paso 16) | sec_cu32 |
| Q7-20 | P-43 | CU-26 | `FilaTurno.estadoTexto()`; columna Estado de P-19 | «LIBRE», «OCUPADO», «NO_DISPONIBLE» | «Libre», «Ocupado», «No disponible» | 07A P-19 |
| Q7-21 | P-53 | CU-26 | `ServicioAgenda.consultarDisponibilidad` | Con `idDeporte` nulo consultaba todas las canchas | `ErrorNegocio("idDeporte", "Elija el deporte.")` | sec_cu26_p2 |
| Q7-22 | P-56 | CU-18, CU-19 | `Deporte.validarDatos(nombre, descripcion)` (estático, público); `ServicioRecursos.registrarDeporte`, `modificarDeporte` | La validación estaba en el constructor/`modificar` de `Deporte` (el Javadoc de la fachada ya era cierto) | La fachada valida primero (antes de buscar el nombre repetido); la regla queda en un solo lugar | sec_cu18, sec_cu19 |
| Q7-23 | P-63 | CU-03 | `PresentadorDesactivarSocio.consultarAfectadas` (privado, lo usa `alAbrir`) | Rama `realizada = true` imposible | Eliminada | est_dialogo_baja |
| Q7-24 | — (coordinación) | CU-40 | Javadoc de `ConsultasReportes.indicadores` | Decía «Pendiente» | Cita `CuotasEnEstado(EstadoCuotaPendiente.codigo())` (el verificador de Javadoc rechaza la palabra en mayúsculas) | — |
| Q7-25 | — (encontrado) | CU-31, CU-32 | `PresentadorReservasClub.vincular` (redefinido) | El presentador es de UI: desde la segunda visita a P-22 (por ejemplo al volver de P-23) los combos de deporte y cancha quedaban vacíos | Al vincular una vista nueva olvida el último filtro y vuelve a llenar los combos | — |

**P-52** se implementó según la decisión del usuario (tabla U7). P-01, P-02, P-04 a P-13, P-15 a P-20, P-23, P-25, P-26, P-28, P-31, P-33, P-34,
P-36 a P-38, P-41, P-42, P-44, P-45, P-54, P-55, P-57 a P-62 y P-64 a P-66, P-68 y P-69 solo cambian documentos.

### Decisiones del usuario sobre las preguntas abiertas (MODELO §12.3)

| # | Origen | CU | Elemento | Antes | Ahora (7.0) | Diagramas |
|---|---|---|---|---|---|---|
| U7-1 | P-52 | CU-35 | `ServicioPagos.simuladorActivo()` (sin permiso, nuevo); `PresentadorSimuladorPasarela`: constructor `(pasarelaSimulada, servicioPagos)`, `disponible()` nuevo; `VistaSimuladorPasarela.beforeEnter` | La ruta P-27 respondía en cualquier modo | La ruta sigue registrada, pero si el modo no es SIMULADA responde «no encontrado» (`rerouteToError(NotFoundException)`) | sec_cu35_p5, 07B pagos.ui/aplicacion, 07A P-27 |
| U7-2 | P-35 | CU-16 | `VistaFormularioCuenta.AYUDA_TIPO_CUENTA` | «… se crea una cuenta nueva (CU-01 o CU-14)» | «El tipo de cuenta no se modifica. Si la persona necesita otro tipo de cuenta, se crea una cuenta nueva.» | 07A P-14 |
| U7-3 | Q7-17 | CU-28 | `PresentadorDisponibilidadCanchas.alElegirSocio` | Con varias vencidas, la más reciente | La vencida **más antigua** | sec_cu28_p1, 07A P-19 |
| U7-4 | Q7-12, Q7-13 | — | — | — | Se conservan la relectura con bloqueo (P-48) y el rechazo de tipos repetidos (P-49) | — |
| U7-5 | verificación | CU-05, CU-37 (y toda navegación con consulta) | `VistaBase.navegarA` → `VistaBase.navegar(ruta)` y `VistaBase.destino(ruta): Location` (estáticos de paquete, nuevos); `DialogoBase.navegarA` usa `navegar` | **Defecto confirmado** (bytecode de Vaadin 24.9 y `NavegacionConConsultaTest`): `UI.navigate(String)` arma `Location(ruta, QueryParameters.empty())`, el «?periodo=…» quedaba en el camino y P-25 → P-28 no filtraba por período | Separa camino y consulta y navega con `navigate(camino, QueryParameters)` | sec_cu05 (P-25 → P-28), sec_cu37_p1, 07B compartido.ui |
| U7-6 | P-35 (alcance) | CU-02, CU-06, CU-07, CU-09, CU-36 | Literales visibles: `ServicioGruposFamiliares.asociarSocio` y `quitarSocio`, `GrupoFamiliar.quitarIntegrante`, `PresentadorPagoManual.cargar`, `ServicioSocios.modificarCategoria`, `PresentadorFormularioSocio.cargar`; prueba `ArquitecturaCapasTest.ningunTextoVisibleMuestraCodigosDeCasoDeUso` | Seis mensajes nombraban el caso de uso («… con CU-08.», «(CU-08)», «(CU-34)», «(CU-02)», «(CU-06)») | «… primero designe otro titular en Grupos familiares.» · «El socio es el titular del grupo: primero designe otro titular.» · «… primero debe designarse otro titular del grupo.» · «Debe habilitarse un medio de pago manual en Medios de pago y pasarela.» · «… socio(s) activo(s): primero cambie la categoría de esos socios.» · «Primero debe configurarse una categoría de socio activa en Categorías.» | 07A P-08/P-12, P-11, P-30, P-10, P-07 |

### Preguntas nuevas de las sesiones 08 (MODELO §12.4) y pendientes del 02D_7.0

| # | Origen | CU | Elemento | Antes | Ahora (7.0) | Diagramas |
|---|---|---|---|---|---|---|
| V7-1 | §12.4.1 | CU-06 | `PresentadorCategorias.alGuardar` | `ejecutar` | `consultar` (`registrarCategoria`/`modificarCategoria` devuelven `CategoriaSocio`; criterio P-55) | sec_cu06 |
| V7-2 | §12.4.2 | CU-10 | `PresentadorGrupoFamiliar.alBuscarGrupo` | Cualquier texto | De 2 a 60 caracteres; si no, `marcarCampo("texto", PresentadorAsociarSocio.MENSAJE_TEXTO)` sin llamar a la fachada | sec_cu10, 07A P-11 |
| V7-3 | §12.4.6 | CU-20 | `VistaDeportes` (columna «Desactivar», predicado `FilaDeporte::activo`) | En todas las filas | Solo en deportes activos | 07A P-15 |
| V7-4 | §12.4.8 | CU-01, CU-02 | — | — | Sin cambio de código: se mantiene el orden de validación del código | — |
| V7-5 | §12.4.9 | CU-14 | `VistaFormularioCuenta.mostrarAlta` | Expresión regular copiada | `Usuario.PATRON_USERNAME` | 07B accesos.ui |
| V7-6 | §12.4.10 | CU-24 | `PresentadorDisponibilidadClub(servicioAgenda, reloj)`; `cargar` | `LocalDate.now(ZONA_CLUB)` | `reloj.hoy()` | sec_cu24 (`:Reloj`), 07B |
| V7-7 | §12.4.10 | CU-26, CU-27, CU-28 | `PresentadorDisponibilidadCanchas(servicioRecursos, servicioAgenda, servicioSocios, servicioReservas, usuarioActual, controlAcceso, reloj)`; `mostrarRango` | `now(ZONA_CLUB)` | `reloj.hoy()` | sec_cu26_p1, 07B |
| V7-8 | §12.4.10 | CU-29 | `PresentadorMisReservas.cargarInicial` | `now(ZONA_CLUB)` | `reloj.hoy()` | sec_cu29 |
| V7-9 | §12.4.10 | CU-32 | `PresentadorModificarReserva(servicioReservas, servicioRecursos, servicioAgenda, usuarioActual, reloj)`; `cargar`, `informarSiNoModificable` | `now(ZONA_CLUB)` | `reloj.ahora()` | sec_cu32, 07B |
| V7-10 | §12.4.10 | CU-05, CU-37 | `PresentadorPagosComprobantes(…, controlAcceso, reloj)`, `hoy()` nuevo; `VistaPagosComprobantes` lo usa | La vista usaba `now(ZONA_CLUB)` | Rango inicial desde `presentador.hoy()` | sec_cu37_p1, 07B |
| V7-11 | §12.4.10 | CU-39 | `PresentadorReporteCuotas(servicioReportes, reloj)`, `hoy()` nuevo; `VistaReporteCuotas` | ídem | ídem | sec_cu39, 07B |
| V7-12 | §12.4.10 | CU-38 | `PresentadorReporteUsoCanchas(servicioRecursos, servicioReportes, reloj)`, `hoy()` nuevo; `VistaReporteUsoCanchas` | ídem | ídem | sec_cu38, 07B |
| V7-13 | §12.4.10 | CU-31 | `PresentadorReservasClub.hoy()` nuevo; `VistaReservasClub.alEntrar` | `LocalDate.now()` **sin zona** (fecha del servidor) | Fecha del club | sec_cu31 |
| V7-14 | §12.4.11 | CU-33 | `DialogoConfirmacion.confirmar` (privado), `largoValido(texto)` estático de paquete; constantes `LARGO_MINIMO_MOTIVO`, `LARGO_MAXIMO_MOTIVO`, `MENSAJE_MOTIVO` | Solo verificaba que el motivo no estuviera vacío; el largo lo rechazaba la fachada con el diálogo ya cerrado | Con motivo obligatorio exige de 3 a 200 caracteres y deja el diálogo abierto con «El motivo debe tener entre 3 y 200 caracteres.» | sec_cu33, 07A diálogo de CU-33 |
| V7-15 | 02D_7.0 D-2 / P-32 | CU-28 | `PresentadorConfirmarReserva.confirmacion` (privado) | «Reserva registrada para Apellido, Nombre» | «Reserva registrada para Apellido, Nombre el dd/mm/aaaa de HH:MM a HH:MM en <cancha>» | sec_cu28, 07A P-20 |
| V7-16 | 02D_7.0 D-5 | CU-03 | `PresentadorDesactivarSocio.alConflicto` (redefinido) | Mostraba «… Se vuelven a cargar.» sin recargar | Repite el primer paso (reservas afectadas y candidatos; cierra si el socio ya está inactivo). `PresentadorDeportes` y `PresentadorCanchas` ya lo hacían (R7-1) | sec_cu03, est_dialogo_baja |

La única lectura del reloj del sistema que queda en `ui` es `Instant.now()` en `PresentadorResultadoPago`: programa el
reintento de la consulta de P-26 cada 3 segundos y no es hora del club.

### Estado de las listas «A decidir» y «Defectos NO corregidos» de la primera ronda

Todas se resolvieron con `PREGUNTAS_7.0.md` (MODELO §12.2) o con la segunda ronda tipo 5: las que cambian el código
están en las tablas X7 y Q7 (P-14, P-21, P-22, P-24, P-27, P-29, P-32, P-35, P-43, P-53, P-67 y los tipo 5 de
02D_7.0/07A_7.0); el resto se resolvió documentando lo que hace el código (lo aplican las sesiones de cada
documento). Siguen sin implementar en el código, por decisión documentada en PREGUNTAS: los elementos de P-05/P-24
(P-15), el diálogo «Cambiar titular» con combo (P-16), el historial de reservas en P-08 (P-13), la grilla horario ×
cancha de P-19 (P-43), la fecha de cancelación en `Reserva` (P-28) y los detalles de P-45.

### Preguntas abiertas para el usuario

Resueltas por el usuario (MODELO §12.3): ver la tabla U7.

### Listas de la primera ronda (histórico; ver «Estado de las listas» arriba)

#### A decidir (primera ronda)

Diferencias entre 07A/02D y el código donde no está claro que el código esté mal. El detalle con líneas está en la
nota `impl7_auditoria_tipo5.md` de la carpeta compartida.

- CU-02 P-07: la fachada acepta guardar un socio cuya categoría (sin cambiar) quedó inactiva; 07A dice que la rechaza, 02D dice «si cambió, esté activa».
- CU-02: el código exige fecha de nacimiento anterior a `fechaAlta`; 07A dice «anterior a la fecha actual».
- CU-02/04 P-06: no existen la columna «Grupo» ni el enlace «Categorías» del 07A (hay opción de menú).
- CU-03 P-08: 07A muestra las reservas canceladas «Cancelada / Baja de socio»; la ficha solo lista las futuras confirmadas.
- CU-05 P-05: un solo botón «Ver estado de cuenta y pagar» en lugar de «Pagar cuota» condicional más el enlace; P-25 dice «No hay cuotas pendientes de pago.» y 07A «Sin cuotas emitidas».
- CU-08: 07A describe un diálogo «Cambiar titular» con combo; el código confirma por fila.
- CU-12: cerrar sesión revoca todos los tokens persistentes de la cuenta, no solo el del navegador (02D).
- CU-13 P-03: la vista no valida 15–64 antes de llamar (lo hace el servidor), limpia los dos campos tras un rechazo y no tiene el contador «N de 15 a 64».
- CU-11/CU-13: sin largo máximo en `LoginForm` ni en el correo de P-02.
- CU-11/CU-15/CU-16: faltan textos de ayuda del 07A (casilla «Mantener la sesión iniciada», ícono del tipo de cuenta, aviso «Al guardar se cierran las sesiones»).
- CU-15 P-14 modificación: 07A no repite la regla de caracteres del usuario; se dejó 4–50 sin espacios.
- CU-20: falta la etiqueta «Efecto de la baja» del diálogo (07A).
- CU-24: el tope superior del feriado solo se controla en la interfaz (02D solo pide fecha futura).
- CU-26 P-19: 07A dibuja una grilla horario × cancha con leyenda y el código muestra una lista. La columna «Ocupado por» está siempre vacía, y 07A y 02D se contradicen sobre si el administrador la ve.
- CU-26: la fachada `consultarDisponibilidad` no rechaza un `idDeporte` nulo (ahora lo impide P-19).
- CU-26: «No hay turnos libres para la fecha elegida.» frente a 07A «No hay turnos libres para la selección» (literal: lo copia el documento).
- CU-28: el estado de cuota del socio elegido usa la última cuota emitida, no «alguna vencida».
- CU-30/33: «Cancelar» visible en reservas confirmadas que ya comenzaron; 07A se contradice (619/2483 frente a 2305/2381).
- CU-31: la paginación de P-22 no es diferida; Socio sin tope de 60; sin tooltip del plazo de modificación; P-21 sin `registradaPor`/`fechaCreacion`; notificación FALLIDA sin rojo.
- CU-32: «Guardar modificación» siempre habilitado; P-23 se abre aunque la reserva no sea modificable.
- CU-34: una sola entrada de auditoría por la configuración, no una por cada medio nuevo (02D).
- CU-35 P-26: no informa qué cuotas canceló el saldo ni el número de comprobante; la ruta P-27 se registra aunque el modo sea MERCADO_PAGO.
- CU-36: un conflicto muestra el mensaje genérico en lugar de «La cuota ya fue pagada»; «Volver» de P-29 va a P-28 (07A se contradice).
- CU-38: los totales están debajo de la grilla, no como fila en negrita.

#### Defectos encontrados y NO corregidos (agregan elementos de pantalla; los decide el usuario)

- CU-04 P-08: pestaña «Pagos» y enlace «Volver al listado».
- CU-05 P-24: pestaña «Mis reservas» y texto «El titular del grupo es …».
- CU-10 P-11: acción «Ver ficha» por integrante y enlace «Volver».
- CU-07 P-12: enlace a P-11 en el error de titular.
- CU-03/CU-09: foco inicial en «Cancelar» de los diálogos (`DialogoConfirmacion` es común).
- CU-11/CU-41: P-01, P-02 y P-03 no muestran el nombre del club.
- CU-40: P-04 no muestra la fecha del panel.
- CU-15: volver a P-08 cuando se llegó desde la ficha.
- CU-27 a CU-33: enlace «Registrar reserva manual» a P-19; filtro «Cancha» en P-22; datos de la reserva en el diálogo de cancelación; botón «Consultar disponibilidad» sin reservas; aviso «La cancelación no genera cargos ni reintegros»; «Sin costo» y aviso de correo en P-20; enlaces a P-25/P-30 al rechazar por cuota vencida; marca «Actual» y combo «Deporte» en P-23.
