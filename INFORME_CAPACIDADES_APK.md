# INFORME_CAPACIDADES_APK

**Proyecto:** Proyecto Lince (Equipo 5 - Sección 3D)
**Rama:** `Vicente/Coordinador`
**Fecha:** 2026-12-03
**Ámbito:** Análisis estático de código, metadatos del APK, compilación y conectividad de red. Sin ejecución de pruebas nuevas ni modificaciones al código ni configuración.

---

## 1. Acceso y confirmación inicial

- Repositorio local: `C:\Users\vicen\Proyecto-Lince`
- Rama actual: `Vicente/Coordinador` (working tree limpio)
- Archivos de APK detectados:
  - `app/build/outputs/apk/debug/app-debug.apk`
  - `app/build/outputs/apk/release/app-release.apk`
- `local.properties`: presente en raíz; contiene `SOUTHBOUND_API_KEY` (no se imprime ni se expone su valor)
- `.gitignore`: incluye `local.properties` (ignorado por Git)

No se modificó código ni configuración. No se ejecutaron pruebas nuevas.

---

## 2. Qué puede hacer actualmente la app (por rol y flujo)

### 2.1 Flujo común (todos los roles)

| Flujo | Estado | Evidencia |
|-------|--------|-----------|
| Inicio de sesión demo con validación de rol | Implementado | `LoginScreen.kt`, `LinceViewModel.kt` |
| Selección de idioma ES/EN | Implementado | `IdiomaApp.kt`, `PreferenciaIdioma.kt`, DataStore |
| Tema claro/oscuro/sistema | Implementado | `PreferenciaTema.kt`, `TemaLince.kt` |
| Consulta de conectividad y banner de red | Implementado | `MonitorConexion.kt`, `EstadoConexion.kt` |
| Sincronización automática al recuperar red | Implementado | `ColaSincronizacion.kt`, `SincronizadorBackend.kt`, `WorkManager` |

### 2.2 Rol Conductor / `TRANSPORTISTA`

| Flujo | Estado | Evidencia |
|-------|--------|-----------|
| Ver asignaciones (servicios asignados) | Implementado | `ServiciosScreen.kt`, `LinceViewModel.kt` |
| Confirmar o rechazar asignación pendiente | Implementado | `LinceViewModel.kt` (`confirmar`, `rechazar`) |
| Registrar check-in con ubicación | Implementado | `EjecucionScreen.kt`, `UbicacionGps.kt`, geocerca |
| Registrar check-out | Implementado | `EjecucionScreen.kt` |
| Calificar servicio completado | Implementado (promedio en ficha persona) | `LinceViewModel.kt`, `PersonaDetalleScreen.kt` |
| Editar disponibilidad y perfil | Implementado | `DisponibilidadScreen.kt`, `PerfilScreen.kt` |

### 2.3 Rol Guía / `GUIA`

| Flujo | Estado | Evidencia |
|-------|--------|-----------|
| Ver servicios asignados como guía | Implementado | `ServiciosScreen.kt`, `MapeoSouthbound.kt` |
| Responder asignaciones | Implementado | `LinceViewModel.kt` |
| Ejecutar servicios asignados (check-in/out) | Implementado | `EjecucionScreen.kt` |
| Ver bloque "Comisiones" con monto acumulado en CLP | Implementado | `PerfilScreen.kt` (tarjeta condicional a `Rol.GUIA`), `IdiomaApp.kt` (`commissionsTitle`, `commissionsHint`) |
| Guía interactiva con pasos por rol | Implementado | `GuiaContenido.kt`, `GuiaController.kt` (3-4 pasos por rol, incluido `PASAJERO`) |

### 2.4 Rol Coordinador / `COORDINADOR`

| Flujo | Estado | Evidencia |
|-------|--------|-----------|
| Ver resumen operativo (pendientes, confirmadas, rechazadas) | Implementado | `ResumenCoordinacionScreen.kt`, `ResumenCoordinador` |
| Ver equipo y disponibilidad | Implementado | `ResumenCoordinacionScreen.kt`, `EquipoScreen.kt` |
| Badges dinámicos en servicios (`Confirmado`, `Tarde`, `Equipo`) | Implementado | `ResumenCoordinacionScreen.kt` (`calcularBadgesCoordinador`) |
| Revisar llegadas en revisión (check-in resiliente) | Implementado | `ResumenCoordinacionScreen.kt` (`llegadasEnRevision`, `MotivoRevision`) |
| Forzar sincronización manual | Implementado | `ResumenCoordinacionScreen.kt` (botón Sincronizar ahora) |

### 2.5 Rol Pasajero / `PASAJERO`

| Flujo | Estado | Evidencia |
|-------|--------|-----------|
| Existe el rol en el modelo de dominio | Implementado | `Usuario.kt` (`Rol.PASAJERO`) |
| Guía interactiva con pasos específicos para pasajero | Implementado | `GuiaContenido.kt` (rama `Rol.PASAJERO` en ES/EN) |
| Cuenta de prueba `pasajero.demo` | Implementado | `DatosPrueba.kt` |

---

## 3. Separación por nivel de implementación

### 3.1 Implementado (código funcional)

- Arquitectura MVVM con `StateFlow` único (`LinceUiState`).
- Navegación con Jetpack Compose Navigation.
- Persistencia local con Room (`lince.db`) y Preferences DataStore.
- Cola de operaciones pendientes (`operaciones_pendientes`) con reintento automático.
- Integración Southbound de solo lectura (catálogos, servicios, guias, transportistas, clientes, resumen, health).
- Cache Room de respuestas Southbound como respaldo ante falta de conexión.
- Check-in resiliente con `eventoClienteId`, `estadoRevision`, motivos GPS y cola offline.
- Importación única de JSON de datos anteriores (`AtomicFile`).
- Badges coordinador (`Confirmado`, `Tarde`, `Equipo`) con función pura `calcularBadgesCoordinador`.
- Tarjeta de comisiones para `Rol.GUIA` en perfil.
- Rol `PASAJERO` completo con datos de prueba y guiones ES/EN.
- Pruebas unitarias registradas en repositorio (dominio y app).

### 3.2 Parcialmente implementado

- **Backend Ktor:** existe como módulo separado (`:backend`) con rutas de auth, hitos, disponibilidad e incidencias, pero la app no envía confirmaciones/rechazos/ejecución a Southbound (README indica que la API es solo lectura y las acciones no se envían).
- **Check-in/out:** implementado en app, pero sincronizado con Southbound solo como lectura de datos; no hay evidencia de escritura de check-in hacia el servidor en el alcance actual.
- **Calificación de servicios:** implementada localmente y mostrada en ficha de persona; no hay evidencia de envío de calificaciones a Southbound.
- **Disponibilidad/bloqueo de días:** implementado localmente con 7 días de anticipación; no hay evidencia de sincronización con backend de disponibilidad.

### 3.3 Solo en documentación o diseño

- Pantalla "Equipo" y "Ficha de persona" listadas en README; existen `EquipoScreen.kt` y `PersonaDetalleScreen.kt` en el árbol de fuentes, pero no se verificó renderizado visual.
- Galería de interfaces PNG/SVG en `docs/diseno/interfaces/` como referencia de diseño, no como código ejecutable.
- Diagrama de actividad UML en `docs/diseno/flujo-usuario-uml.png` y `flujo-usuario.mmd`.
- Documento de diseño y evidencias de clase en `docs/evidencias/`.
- Backend definido como "puede reemplazarse por cliente HTTP cuando exista un backend definitivo" (actualmente es Ktor propio).

---

## 4. Integración con Southbound, modo offline y backend

### 4.1 Southbound (API externa de solo lectura)

- Base URL: `https://ws.southbound.travel/lince-api`
- Endpoints usados: `/health`, `/api/v1/catalogos`, `/api/v1/resumen`, `/api/v1/servicios`, `/api/v1/guias`, `/api/v1/transportistas`, `/api/v1/clientes`
- Autenticación: header `X-API-Key` con `SOUTHBOUND_API_KEY` inyectada desde `local.properties` a `BuildConfig`
- Comportamiento: si la API no responde o falta la clave, la app mantiene catálogo demo local y muestra aviso
- La app **no envía** confirmaciones, rechazos, ejecución ni disponibilidad a Southbound

### 4.2 Modo offline

- Room es fuente de verdad; servicios, historial, equipo y resumen disponibles sin Internet
- `MonitorConexion` observa red con `ConnectivityManager`
- Operaciones sin red quedan en `operaciones_pendientes` y se envían automáticamente al recuperar conectividad validada
- Si el envío falla, el registro queda en estado `ERROR` y se reintenta en la siguiente sincronización

### 4.3 Backend propio (`:backend`)

- Ktor + Netty, SQLite, JWT
- Rutas: autenticación, hitos, disponibilidad, incidencias, revisiones (`APROBADO`/`OBSERVADO`/`RECHAZADO`)
- Requiere `JWT_SECRET`
- Repositorios SQL con esquema y migraciones (`Esquema.kt`)

---

## 5. Evidencia revisada y verificaciones realizadas

### 5.1 Qué OpenCode pudo verificar en este entorno

| Ítem | Resultado | Evidencia |
|------|-----------|-----------|
| Rama y estado de Git | `Vicente/Coordinador`, working tree limpio | `git branch --show-current`, `git status --short` |
| `SOUTHBOUND_API_KEY` en `local.properties` | Configurada (valor no mostrado) | Lectura de `local.properties` |
| Compilación debug | BUILD SUCCESSFUL | `gradlew.bat :app:assembleDebug --console=plain` |
| Compilación release | BUILD SUCCESSFUL | `gradlew.bat :app:assembleRelease --console=plain` |
| `BuildConfig.SOUTHBOUND_API_KEY` no vacía (debug y release) | Confirmado (valor no mostrado) | `app/build/generated/source/buildConfig/{debug,release}/.../BuildConfig.java` |
| Conectividad a Southbound (solo códigos HTTP) | `/health`: 200; `/api/v1/servicios` autenticado: 200 | `curl` con `X-API-Key` desde este entorno |
| Existencia de APK debug | Sí | `app/build/outputs/apk/debug/app-debug.apk` |
| Existencia de APK release | Sí | `app/build/outputs/apk/release/app-release.apk` |

### 5.2 Qué NO se pudo verificar (limitación del entorno)

Este entorno no tiene interfaz gráfica ni acceso a `LOCALAPPDATA\Android\Sdk`, por lo que **no se pudo**:

- Abrir Android Studio ni iniciar el emulador `Medium_Phone_API_37.0` en ventana visible.
- Ejecutar prueba visual de inicio de sesión demo como Guía.
- Navegar visualmente a Servicios ni a un detalle de servicio.
- Confirmar que no aparece el aviso "No se pudo consultar la API de Southbound" en pantalla.
- Instalar el APK release en el emulador (`adb install -r ...`). Solo se compiló; no se instaló.
- Ejecutar `:app:testDebugUnitTest` en esta sesión.
- Abrir la app con `monkey` ni dejar el emulador con la app visible.

**Nota importante:** no se afirmó que los datos mostrados en pantalla provengan de Southbound solo por la apariencia de la UI. La única confirmación de origen remoto fue la respuesta HTTP 200 a `/api/v1/servicios` con `X-API-Key` desde este entorno de desarrollo, no desde la app instalada en un emulador.

### 5.3 Pruebas ya registradas (no re-ejecutadas)

Existen suites en `app/src/test` y `backend/src/test`. Conteos previos reportados en esta conversación (no re-verificados en esta sesión): backend 14/14, app 67/70 antes de `AlineacionDemoTest`. No se ejecutaron pruebas nuevas.

---

## 6. Límites y funciones no verificadas

- No se ejecutaron las suites de tests en esta sesión; no se afirma que todos los tests pasen actualmente.
- No se instaló ni se abrió la app en un emulador; no hay verificación visual de pantallas.
- No se revisó el contenido interno del APK firmado (manifiesto, permisos, firmas).
- No se verificó comportamiento real del backend Ktor en ejecución.
- No se confirmó que la clave de Southbound permita llamadas más allá de `/health` y `/api/v1/servicios` en el contexto de la app instalada.
- No se probó sincronización real de cola offline con red variable.
- No se verificó importación del JSON de datos anteriores en dispositivos reales.

---

## 7. Mejoras propuestas para fluidez del uso de la API

### 7.1 Cambios posibles en esta app (sin acceso al servidor)

| Mejora | Impacto | Esfuerzo | Evidencia base |
|--------|---------|----------|----------------|
| Manejo más granular de errores Southbound (distinguir 401 vs 404 vs 500 en UI) | Medio | Bajo | `ClienteSouthbound.obtener()` ya clasifica códigos; solo falta mapeo a mensajes UI |
| Indicador visual de "última carga exitosa de Southbound" en pantalla | Medio | Bajo | `ultimaSincronizacion` ya existe en DataStore y UI state |
| Reintento automático con backoff en llamadas Southbound fallidas | Medio | Medio | `obtener()` usa `copia()` con caché; se podría agregar reintento en red |
| Mostrar aviso persistente cuando `SOUTHBOUND_API_KEY` falta o es inválida | Alto | Bajo | `ProveedorDatosApiSouthbound.cargar()` retorna null si clave en blanco; ya existe `msgApiUnavailable` |
| Prefetch de catálogos (`/api/v1/catalogos`) al inicio de sesión | Bajo | Bajo | Endpoint ya está en el contrato Southbound |

### 7.2 Cambios que requerirían acceso al servidor Southbound

| Mejora | Impacto | Esfuerzo | Evidencia base |
|--------|---------|----------|----------------|
| Enviar confirmaciones/rechazos de asignaciones a Southbound | Alto | Alto | README declara API solo lectura; requiere endpoints de escritura no confirmados |
| Sincronizar check-in/check-out con Southbound (`eventoClienteId`) | Alto | Alto | Backend tiene rutas de hitos/revisiones, pero no se confirmó contrato de escritura desde app |
| Enviar calificaciones de servicios a Southbound | Medio | Alto | No hay evidencia de endpoint de calificaciones en la app actual |
| Sincronizar disponibilidad/bloqueo de días con servidor | Medio | Alto | `Reglas.kt` y `Repositorios.kt` en backend tienen lógica, pero no se verificó integración con app |

### Priorización sugerida

1. **Alto impacto, bajo esfuerzo:** Aviso persistente de falta/invalidez de `SOUTHBOUND_API_KEY` y manejar errores HTTP granularmente en UI.
2. **Medio impacto, bajo esfuerzo:** Indicador de última carga exitosa y prefetch de catálogos.
3. **Alto impacto, alto esfuerzo:** Escritura de confirmaciones/check-in hacia Southbound (requiere coordinación con equipo de backend/API).

---

## 8. Conclusión

La app tiene un MVP funcional con roles bien diferenciados, modo offline robusto y guías interactivas por rol. La integración con Southbound está implementada como capa de lectura con caché, pero depende críticamente de `SOUTHBOUND_API_KEY` configurada en `local.properties`. Las verificaciones visuales en emulador (inicio de sesión como Guía, navegación a Servicios/detalle, ausencia del aviso de API no disponible, instalación de APK release y ejecución de tests) **no se pudieron realizar en este entorno** por falta de GUI y acceso a Android SDK/emulator; quedaron pendientes para el usuario. No se incluyó ninguna clave, token ni dato personal de servicios en este informe.