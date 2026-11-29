# Propuesta 7.0: romper el ciclo de dominio cuotas → pagos → socios → grupos → cuotas

Estado: **implementada la opción A (C1 + S1)**, elegida por el usuario (MODELO §12.1). Cambios: tabla D7 de `docs/CAMBIOS_AL_DISENO.md`. El grafo de dominio queda sin ciclos (`ArquitecturaCapasTest`, `herramientas/grafo_dominio.py`). Rama `implementacion-7.0`.
Detalle de todas las dependencias con archivo y línea: nota `impl7_dependencias_dominio.md` de la carpeta de notas
compartida de las sesiones.

## 1. Qué hay hoy

Dependencias entre módulos en la capa de dominio (sin `compartido`, al que todos usan y que no usa a nadie):

| Desde | Hacia | Por qué (archivo:línea) |
|---|---|---|
| cuotas | pagos | `Cuota.registrarPagoAprobado(Pago)` :90 y `EstadoCuota` / `EstadoCuotaPendiente` / `EstadoCuotaVencida.registrarPagoAprobado(Cuota, Pago)`: el `Pago` se pasa pero **ningún estado lo lee** |
| cuotas | socios | `ItemCuota.socio` :18 y `ItemCuota.categoria` (`CategoriaSocio`) :21 |
| grupos | cuotas | `GrupoFamiliar.cuotas` :45, `movimientos` :48, `emitirCuota` (`new Cuota`, `new ItemCuota`, `FechasCuota`) |
| grupos | socios | `GrupoFamiliar.titular` :39, `integrantes` :42, `agregarIntegrante` → `socio.asignarGrupoFamiliar(this)` :90 |
| socios | grupos | `Socio.grupoFamiliar` :78, `asignarGrupoFamiliar` :178, `restaurarAsociaciones`, `getGrupoFamiliar` :376 (el socio solo guarda la referencia; ningún método de `Socio` la usa) |
| pagos | cuotas | `Pago.cuota` :23, constructores de `Pago*`, `ProcesadorPago*.registrar/crearPago(Cuota)` |
| pagos | socios | `DatosPago.iniciadoPor`, `PagoOnline.iniciadoPor` |
| pagos, reservas, recursos, auditoria, socios | accesos | `Usuario` / `Administrador` (no forman ciclos) |
| reservas | agenda, recursos, socios, grupos | `Reserva`, validadores (no forman ciclos) |
| notificaciones | reservas, socios | `Notificacion` (no forma ciclos) |

Hay **una** componente fuertemente conexa, {cuotas, pagos, socios, grupos}, con **cuatro** ciclos elementales (no
solo el que cita la guía):

1. cuotas ↔ pagos (`Cuota.registrarPagoAprobado(Pago)` ↔ `Pago.cuota`).
2. socios ↔ grupos (`Socio.grupoFamiliar` ↔ `GrupoFamiliar.integrantes/titular`).
3. cuotas → socios → grupos → cuotas (`ItemCuota.socio`, `Socio.grupoFamiliar`, `GrupoFamiliar.cuotas`).
4. cuotas → pagos → socios → grupos → cuotas (el de la guía).

Para que la regla 5 del 04B se cumpla hay que cortar **dos** dependencias: una de cuotas → pagos (ciclos 1 y 4) y
una de socios → grupos (ciclos 2, 3 y 4). Con las dos cortadas el grafo de dominio queda en capas:

```
accesos ← socios ← cuotas ← grupos
             ↑        ↑
             └─ pagos ┘        (más agenda, recursos, reservas, notificaciones, auditoria como hoy)
```

Capa de aplicación: entre fachadas (`Servicio*` → `Servicio*`) no hay ciclos. Si se cuentan también los usos de
clases de dominio de otro módulo desde la aplicación, sí los hay (por ejemplo `ServicioCuotas` usa
`pagos.dominio.ConfiguracionPasarela` :200 y `ServicioPagos` usa `ServicioCuotas`; `ServicioAccesos` usa
`ServicioAuditoria` y `ServicioAuditoria` usa `Usuario`). **A decidir:** qué lectura dibuja la Figura 3 del 04B. Si
es «fachada → fachada», hoy se cumple; si es «cualquier uso», la regla 5 tampoco se cumple en aplicación y es otro
trabajo.

## 2. Corte de cuotas → pagos

**C1. Quitar el parámetro que nadie usa: `Cuota.registrarPagoAprobado()`.**
- Cambia: `Cuota.registrarPagoAprobado()`, `EstadoCuota/EstadoCuotaPendiente/EstadoCuotaVencida/EstadoCuotaPagada.registrarPagoAprobado(Cuota)`;
  llamadores `ServicioPagos` :392 y :506, `RegistradorPagoConSaldo` :60; pruebas `CuotaTest`, `ProcesadorPagoTest`.
- A favor: una línea por clase; la cuota no necesita conocer el pago para pasar a Pagada (el estado no lo lee);
  la dependencia queda en el sentido del dominio: el pago conoce la cuota que paga, la cuota no conoce cómo se pagó.
- En contra: si algún día la cuota debe registrar qué pago la canceló, hay que volver a pasarle algo (ver C2).
- Argumento para el profesor: Bajo Acoplamiento y Experto en Información (GRASP): la transición la decide el
  estado de la cuota con sus propios datos; el pago es el experto en «qué cuota pago» y la referencia va solo de
  `Pago` a `Cuota`. El patrón State no cambia.

**C2. Interfaz separada en cuotas: `cuotas.dominio.PagoDeCuota` (Separated Interface / Inversión de Dependencias).**
- `Cuota.registrarPagoAprobado(PagoDeCuota pago)`; `Pago implements PagoDeCuota` (por ejemplo `getId()`,
  `getFechaAprobacion()`, `getImporte()`). La flecha `pagos ..> cuotas` ya existe; la de `cuotas ..> pagos`
  desaparece.
- A favor: conserva el dato del pago en la transición, por si se quiere guardar o auditar; ejemplo claro de DIP
  (la abstracción la define el módulo que la usa).
- En contra: una interfaz nueva que hoy no aporta comportamiento (el estado no la lee); hay que dibujarla
  (realización `Pago ..|> PagoDeCuota`) en el 07B, el modelo global y el 04B.

**C3. Observer: `PagoAprobadoEvento` (como `CuotaCubiertaConSaldoEvento` de la 5.0).**
- `ServicioPagos` publica `PagoAprobadoEvento(idCuota, idPago)` y un oyente de `cuotas.aplicacion`
  (`@EventListener`) hace `cuota.registrarPagoAprobado()`.
- A favor: el mismo mecanismo que ya se defendió en la 5.0; desacopla también las fachadas.
- En contra: el oyente de cuotas depende de la clase del evento de pagos (aplicación cuotas → dominio pagos), y
  hoy ya existe la dependencia inversa por `CuotaCubiertaConSaldoEvento`: se pasa el ciclo de dominio a la capa de
  aplicación si la Figura 3 cuenta cualquier uso. Además separa en dos pasos una transición que hoy es atómica en la
  misma transacción (con `@EventListener` síncrono sigue siendo la misma transacción, pero el SD de CU-35 y CU-36
  cambia). Es la más cara de las tres.

## 3. Corte de socios → grupos

**S1. El socio guarda solo el identificador: `Socio.idGrupoFamiliar: Long`.**
- Igual que `Cuota.idGrupo` (ya es así en el código). La navegación socio → grupo se hace con el objeto consulta
  `GrupoVigenteDeSocio`, que `ServicioSocios` :450 y `ServicioGruposFamiliares` :87 ya usan como primera opción.
- Cambia: `Socio` (atributo, `asignarGrupoFamiliar(Long)`, `restaurarAsociaciones(categoria, idGrupo)`,
  `getIdGrupoFamiliar()`); `GrupoFamiliar.agregarIntegrante` (pasa `getId()`; en el alta el grupo se inserta antes
  que el socio, ver G-12); `BrokerSocio` (deja de pedir el `GrupoFamiliar` a la fachada); `FilaSocio.desde` (necesita
  el grupo para «es titular»: el presentador lo obtiene con la fachada de grupos o la fachada de socios devuelve la
  marca); los `.orElse(socio.getGrupoFamiliar())` de las dos fachadas; `GrupoFamiliarTest`.
- A favor: patrón ya usado en el proyecto; la asociación pasa a ser unidireccional `GrupoFamiliar → Socio`
  (multiplicidad igual); la columna `socio.grupo_familiar_id` no cambia (07C sin cambios).
- En contra: el socio ya no navega a su grupo en memoria; se agrega una consulta en P-06/P-11 (listado de socios).
- Argumento: navegabilidad unidireccional (Larman: reducir asociaciones bidireccionales) y Bajo Acoplamiento; el
  agregado es el grupo familiar, que conoce a sus integrantes; el integrante lo referencia por identidad, como en el
  diseño por agregados.

**S2. Interfaz separada en socios: `socios.dominio.GrupoDelSocio` (DIP).**
- `Socio.grupoFamiliar: GrupoDelSocio`; `GrupoFamiliar implements GrupoDelSocio` (`getId()`, `esTitular(Socio)`).
- A favor: el socio sigue navegando a su grupo; cambios casi solo de tipos (`Socio`, `FilaSocio`, `BrokerSocio`).
- En contra: las fachadas que necesitan el `GrupoFamiliar` completo desde un socio tienen que pedirlo por consulta o
  hacer un *cast*; una interfaz solo para cortar una flecha; hay que dibujar `GrupoFamiliar ..|> GrupoDelSocio`.

## 4. Combinaciones propuestas

| Opción | Cortes | Esfuerzo | Lo que se defiende |
|---|---|---|---|
| **A (recomendación de la sesión de código)** | C1 + S1 | Bajo: ~10 clases, sin cambios de base de datos | Bajo Acoplamiento, Experto, asociaciones unidireccionales; mismo criterio que `Cuota.idGrupo` |
| B | C2 + S2 | Medio: 2 interfaces nuevas + tipos | Inversión de Dependencias / Interfaz Separada en los dos cortes (patrón explícito para el TP8) |
| C | C3 + S1 | Alto: evento, oyente, SD de CU-35/CU-36 | Observer, continuidad con `CuotaCubiertaConSaldoEvento` de la 5.0 (ojo con la capa de aplicación) |

## 5. Casos de uso y diagramas afectados

- Corte cuotas → pagos: CU-35 (webhook/aprobación), CU-36 (pago manual), tarea programada de emisión con saldo a
  favor (`RegistradorPagoConSaldo`). Diagramas: estados de Cuota (08, mensaje `registrarPagoAprobado`), SD de CU-35,
  CU-36 y `sec_tmp_emision`, 07B (cuotas.dominio y, en B, pagos.dominio), modelo global, 04B Figura 2 (desaparece
  `cuotas ..> pagos`).
- Corte socios → grupos: CU-01 (alta: `asignarGrupoFamiliar`), CU-07, CU-08, CU-09 (asociar, cambiar titular,
  quitar), CU-02/CU-04/CU-10 (listados con `FilaSocio`), CU-03 (baja, `GrupoVigenteDeSocio`). Diagramas: 07B
  (socios.dominio, grupos.dominio), modelo global (asociación Socio–GrupoFamiliar unidireccional o realización en
  B), SD de CU-01 y CU-07/08/09, 04B Figura 2 (desaparece `socios ..> grupos`). 07C sin cambios.
