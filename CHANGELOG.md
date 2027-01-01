

# Changelog

Todos los cambios notables en este proyecto serán documentados en este archivo.

El formato está basado en [Keep a Changelog](https://keepachangelog.com/es-ES/1.0.0/),
y este proyecto adhiere a [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [0.9.0] - 2027-01-01

### Added

- **feat(security)**: autenticación JWT en `SecurityConfiguration` (`spring-security-oauth2-jose`) con `NimbusJwtDecoder` contra `app.security.jwk-set-uri`, validación de `issuer` (`app.security.issuer`) y audiencias (`app.security.audiences`, default `tesoreria,tesoreria-facturador-service`); `JwtAuthenticationFilter` valida `Authorization: Bearer`, carga `roles`/`authorities` y responde `401` JSON `{"error":"Unauthorized","message":"Token requerido o inválido"}`.
- **feat(security)**: autorización por permiso con `@RequierePermiso`, `PermisoInterceptor` y `PermisoEvaluator` (consulta `GET /permisoEfectivo/usuario/{userId}` en core con caché de 60 s por usuario); `ROLE_SERVICE` puede omitir el permiso cuando `permitirServicio` es `true`.
- **feat(emision)**: permisos aplicados en `EmisionController`: `facturador.procesar` en `GET /facturaPendientes` y `GET /facturaOne/{chequeraPagoId}`, `facturador.emitir` en `POST /emitir` y `facturador.consultar` en `GET /consultar/{tipoAfip}/{puntoVenta}/{numeroComprobante}`.
- **feat(security)**: `FeignAuthorizationConfig` propaga el `Authorization` del request HTTP a las llamadas Feign; sin request (workers/jobs) obtiene un JWT de servicio desde core (`POST /auth/service-token`, client credentials) mediante `ServiceTokenClient`, con caché por audiencia y sólo para servicios internos conocidos.
- **feat(config)**: `bootstrap.yml` permite controlar logging con `APP_LOGGING` (default `info`) y Swagger/OpenAPI con `APP_SWAGGER_ENABLED` (default `false`).

### Changed

- **chore(actuator)**: `management.endpoints.web.exposure.include` pasa a `health,info`; se habilitan probes de health y `show-details: never`.
- **chore(config)**: se retira el bloque explícito `tesoreria.facturacion-electronica.envio` de `bootstrap.yml`; los defaults siguen definidos en `FacturacionEnvioProperties` y el worker conserva su fallback `5000` ms.
- **chore(test)**: `src/test/resources/application.yml` desactiva `app.security.enabled` para los tests.

### Documentación

- `README.md` documenta seguridad JWT/permisos, propagación de identidad a Feign, configuración de Swagger/Actuator y variables de entorno.
- `docs/diagrams/arquitectura-general.mmd` y `docs/diagrams/flujo-facturacion.mmd` incorporan el filtro JWT, el interceptor de permisos y la propagación de tokens en Feign.

### Fuente

- Basado en `git diff HEAD` en `pom.xml`, `src/main/java/um/tesoreria/facturador/configuration`, `EmisionController.java`, `src/main/resources/bootstrap.yml` y `src/test/resources/application.yml`; versión anterior tomada de `pom.xml` (`0.8.1`).
- Fecha de release tomada de la fecha del entorno de trabajo.

## [0.8.1] - 2026-12-28

### Changed

- **chore(docker)**: `Dockerfile` pasa a ser runtime-only sobre `eclipse-temurin:25-jre-alpine`; ya no compila con Maven dentro de la imagen y copia `target/um.tesoreria.facturador-service.jar` generado fuera de Docker.
- **chore(ci)**: los workflows `maven.yml`, `deploy-develop.yml` y `deploy-staging.yml` suben el JAR como artefacto `tesoreria-facturador-jar` tras `verify` y el job `build-image` lo descarga en `target/` antes de hacer `docker build`; en `maven.yml` el job `build-image` ahora depende de `build-and-analyze`.
- **chore(docker)**: nuevo `.dockerignore` que excluye fuentes, documentación y configuración del repositorio del contexto de build y conserva únicamente el JAR en `target/`.
- **chore(test)**: `pom.xml` define la propiedad `surefire.forkCount` (default `1` en local) y configura `maven-surefire-plugin` con `forkCount=${surefire.forkCount}` y `reuseForks=true`; en CI `verify` se ejecuta con `-Dsurefire.forkCount=2`.

### Documentación

- `README.md` aclara que el `docker build` local requiere el JAR previamente compilado.
- `docs/diagrams/despliegue.mmd` incorpora el pipeline CI/CD que construye el JAR, publica la imagen y la despliega en el contenedor.

### Fuente

- Basado en `git diff HEAD` en `.dockerignore`, `Dockerfile`, `.github/workflows/deploy-develop.yml`, `.github/workflows/deploy-staging.yml`, `.github/workflows/maven.yml` y `pom.xml`; versión anterior tomada de `pom.xml` (`0.8.0`).
- Fecha de release tomada de la fecha del entorno de trabajo.

## [0.8.0] - 2026-12-17

### Added

- **feat(envio)**: worker `EnvioFacturacionWorker` con `fixedDelay` configurable (`tesoreria.facturacion-electronica.envio.*`, defaults: 5 s, lote 50, concurrencia 4, máximo 120 envíos/minuto, lease 300 s, 8 intentos y backoff `1,5,15,60,360,720,1440` minutos).
- **feat(envio)**: `DespacharEnviosUseCaseImpl` reclama lotes FIFO al core (`POST .../envio/reclamar`), envía de forma síncrona al sender (`POST /api/tesoreria/sender/recibo/enviar/{id}`) y registra el resultado con el `leaseToken`; distingue error transitorio (backoff), permanente y agotamiento de intentos (`REINTENTOS_AGOTADOS`); `LimitadorTasa` espacia los envíos.
- **feat(envio)**: clientes Feign `EnvioFacturacionCoreClient` y `ReciboEnvioClient` con DTOs de reclamo/resultado.

### Changed

- **feat(config)**: nueva configuración `tesoreria.facturacion-electronica.envio` en `bootstrap.yml` con variables `APP_FACTURACION_ENVIO_*` para habilitar el worker, `worker-delay-ms`, `lote`, `concurrencia`, `max-por-minuto`, `lease-segundos`, `max-intentos` y lista de `backoff-minutos`.
- **refactor(wire)**: `FacturacionElectronica` y su DTO/API dejan de exponer los campos `enviada` y `retries`; el estado de envío pasa a gestionarse en el core.

### Removed

- **refactor(envio)**: se eliminan `EnvioScheduler` (cron de 5 minutos con top 10 más nuevos), `EnvioService`, los use cases de envío por pago/recibo, `EnvioController` (endpoints `GET /api/tesoreria/facturador/sendOne/pago/{chequeraPagoId}` y `GET /api/tesoreria/facturador/sendOne/recibo/{facturacionElectronicaId}`) y el gateway legacy al sender; `FacturacionElectronica` deja de consultar `/facturacionElectronica/pendientes`.

### Tests

- `DespacharEnviosUseCaseImplTest` (éxito, permanente, backoff, agotamiento, excepción del sender, core caído, fallo al registrar); contratos HTTP/Feign/scheduling actualizados.

### Fuente

- Basado en `git diff HEAD` en `src/main/java`, `src/test/java`, `src/main/resources/bootstrap.yml` y `pom.xml`; versión anterior tomada de `pom.xml` (`0.7.0`).
- Fecha de release tomada de la fecha del entorno de trabajo.

## [0.7.0] - 2026-12-16

### Added
- feat(emision): nuevo endpoint `POST /api/tesoreria/facturador/emitir` que recibe `EmitirFacturaRequestDto` (`tipo_documento`, `documento`, `tipo_afip`, `punto_venta`, `total`, `neto`, `id_condicion_iva`) y devuelve `EmitirFacturaResponseDto` (`resultado`, `cae`, `vencimiento_cae`, `numero_comprobante`, `mensaje`) tras emitir la factura en AFIP.
- feat(consulta): nuevo endpoint `GET /api/tesoreria/facturador/consultar/{tipoAfip}/{puntoVenta}/{numeroComprobante}` que consulta un comprobante en AFIP y normaliza la respuesta en `ConsultarFacturaResponseDto` (`encontrado`, `mensaje`, `numeroComprobante`, `cae`, `vencimientoCae`, `resultado`, `importe`, `documento`), tomando el número de `cbte_nro`, `cbt_desde` o `cbt_hasta` y el importe de `imp_total`.
- feat(emision): ambos endpoints traducen fallos a códigos HTTP: `504` ante timeout de socket, `503` ante error de conexión o host desconocido, `400` ante `FeignException` 4xx y `502` para el resto de los errores.

### Changed
- refactor(emision): `EmisionService` expone `emitir` y `consultar` delegando en `FacturacionAfipService`; se agrega el puerto `ConsultarAfipUseCase` con su implementación `ConsultarAfipUseCaseImpl` sobre `FacturacionAfipRepository.consultar`.
- feat(afip): `FacturacionAfipClient` incorpora `GET /consulta_comprobante?tipo_cbte=...&punto_vta=...&cbte_nro=...` y `FacturacionAfipMapper` traduce `ConsultaAfipResponse` al modelo de dominio `RespuestaConsultaAfip`.
- chore(ci): `actions/upload-pages-artifact` se actualiza de `v3` a `v5` en `generate-docs.yml`.
- test(contract): los contratos HTTP, Feign y de scheduling cubren los nuevos endpoints y verifican la ausencia de `EmisionScheduler`.

### Removed
- refactor(emision): se elimina `EmisionScheduler`; la emisión automática nocturna deja de ejecutarse en este servicio. Los endpoints legacy `/facturaPendientes` y `/facturaOne` se conservan temporalmente.

### Fuente
- Basado en `git diff HEAD` en `src/main/java`, `src/test/java` y `.github/workflows/generate-docs.yml`; versión anterior tomada de `pom.xml` (`0.6.1`).
- Fecha de release tomada de la fecha del entorno de trabajo.

## [0.6.1] - 2026-12-14

### Changed
- chore(deps): actualización del parent Spring Boot de 4.1.2 a 4.2.0 y de Spring Cloud de 2025.1.4 a 2026.0.0, que gestionan Spring Framework 7.1.0, Jackson 3.1.8 y Caffeine 3.3.1.
- chore(deps): `springdoc-openapi-starter-webmvc-ui` de 3.1.1 a 3.3.0 y `jacoco-maven-plugin` de 0.8.15 a 0.8.16.
- chore(deps): se eliminan los overrides de `dependencyManagement` de `commons-lang3` 3.21.0 y `commons-fileupload` 1.6.0, sin uso en el código del servicio.
- refactor(json): `Jsonifier` migra de Jackson 2 (`com.fasterxml.jackson.databind`) a Jackson 3 (`tools.jackson.databind`), captura `JacksonException` y desactiva `FAIL_ON_NULL_FOR_PRIMITIVES` para conservar el comportamiento de serialización previo. Los tests de contrato `FeignClientsContractTest` y `WireFormatContractTest` usan el mismo `ObjectMapper`.

### Fuente
- Basado en `git diff HEAD` en `pom.xml`, `Jsonifier.java`, `FeignClientsContractTest.java` y `WireFormatContractTest.java`.
- Versiones gestionadas (Spring Framework, Jackson, Caffeine) verificadas en `spring-boot-dependencies-4.2.0.pom`.
- Fecha de release tomada de la fecha del entorno de trabajo.

## [0.6.0] - 2026-12-10

### Added
- feat(emision): emisión masiva en lote. `FacturarPendientesUseCaseImpl` consulta los pagos pendientes en una sola llamada por rango (`POST /pendientesFactura/rango`), emite los CAE en AFIP y registra las facturas en lotes mediante el nuevo alta masiva de core (`POST /facturacionElectronica/lote`), con reintento factura por factura si el lote falla para no perder ningún CAE ya emitido.
- feat(emision): caché por corrida de los datos fiscales (`ChequeraFacturacionElectronica`) por chequera, incluyendo los "no existe", para no repetir el `GET` en alumnos con varias cuotas del período.
- feat(config): nueva configuración `app.facturacion` (`FacturacionProperties`) con `emision-cron`, `dias-atras` (90), `dias-adelante` (2) y `lote-size` (50), sobreescribible por variables de entorno `APP_FACTURACION_*`. El cron de la emisión nocturna deja de estar fijo en 02:00 y pasa a ser configurable sin deploy.
- feat(emision): exclusión mutua con `AtomicBoolean` entre el cron y el disparo manual (o dos disparos manuales); una ejecución concurrente responde `"Proceso en curso"` sin emitir.

### Changed
- refactor(emision): `FacturarCuotaUseCase` separa la emisión AFIP (`emitir`, devuelve la factura sin persistir) del alta individual (`facturarCuota`), de modo que el proceso masivo acumule y registre en lote. La resolución de `Comprobante` se hace una vez por corrida y se omiten los pagos sin comprobante electrónico.
- chore(emision): se elimina la llamada de diagnóstico `facturacionAfipService.test()` de cada emisión y se agregan logs de resumen (emitidas, registradas, no facturadas).

### Fixed
- fix(emision): la idempotencia de `FacturarPagoUseCaseImpl` usa `GET /pago/{chequeraPagoId}/existe` en lugar de interpretar cualquier excepción de core como "no facturado", evitando reemitir un CAE por un error de red o del servicio.
- fix(emision): `razonSocial`, `cuit` y `condicionIva` nulos o vacíos ya no provocan `NullPointerException`; se aplican valores por defecto (`DU`, `CONDICION_IVA_DEFAULT`).
- fix(emision): los fallos al facturar un pago individual se registran y continúan con el resto del proceso, en lugar de cortar toda la corrida.

### Fuente
- Basado en análisis de cambios staged (`git diff HEAD`) en `src/main/java`, `src/test/java`, `src/main/resources/bootstrap.yml` y `pom.xml`.
- Fecha de release tomada de la fecha del entorno de trabajo.

## [0.5.2] - 2026-10-23

### Changed
- chore(deps): actualización del parent Spring Boot de 4.1.1 a 4.1.2 y de Spring Cloud de 2025.1.3 a 2025.1.4.
- chore(deps): actualización de `springdoc-openapi-starter-webmvc-ui` de 3.0.3 a 3.1.1, `commons-lang3` de 3.20.0 a 3.21.0 y `jacoco-maven-plugin` de 0.8.13 a 0.8.15.

### Fixed
- fix(config): `spring.cloud.consul.discovery.query-passing: true` para que Feign/LoadBalancer resuelvan únicamente instancias de Consul con sus checks en estado passing, evitando enrutar tráfico a instancias no saludables.

### Fuente
- Basado en análisis de cambios staged (`git diff HEAD`) en `pom.xml` y `src/main/resources/bootstrap.yml`.
- Fecha de release tomada de la fecha del entorno de trabajo.

## [0.5.1] - 2026-10-21

### Fixed
- fix(config): Consul ahora verifica el estado del servicio contra la ruta de readiness (`/actuator/health/readiness`) mediante `spring.cloud.consul.discovery.health-check-path`, en lugar del health agregado por defecto. Además se configura `health-check-critical-timeout: 5m` para que Consul elimine del catálogo una instancia que permanezca en estado crítico durante cinco minutos.

### Fuente
- Basado en análisis de cambios staged (`git diff HEAD`) en `src/main/resources/bootstrap.yml`.

## [0.5.0] - 2026-10-20

### Added
- feat(test): Nueva suite de pruebas con `ArquitecturaHexagonalTest`, contratos HTTP, Feign, scheduling y wire format, más tests unitarios de casos de uso y del mapper de `ChequeraPago`.
- ci: Nuevos workflows `deploy-develop.yml` y `deploy-staging.yml` con verificación (`mvn -B verify`), build y publicación de imagen Docker y despliegue por rama (`develop` y `staging`).

### Changed
- refactor: Reestructuración completa a arquitectura hexagonal (puertos y adaptadores) bajo `um.tesoreria.facturador.hexagonal.facturacion`:
  - Slices de datos `chequeraCuota`, `chequeraFacturacionElectronica`, `chequeraPago`, `comprobante` y `facturacionElectronica`, cada uno con modelo de dominio, puertos `in`/`out`, servicios, casos de uso, adaptadores, DTOs de cliente y mappers.
  - Gateways `afip` y `recibo` con el mismo patrón de puertos y adaptadores.
  - Procesos `emision` (`EmisionController`, `EmisionScheduler` y casos de uso de facturación) y `envio` (`EnvioController`, `EnvioScheduler` y casos de uso de envío).
  - Los clientes Feign y los DTOs de integración se mueven dentro de la infraestructura de cada slice.
  - Se conserva sin cambios el contrato HTTP: mismas cuatro rutas `GET` bajo `/api/tesoreria/facturador` y mismos cuerpos de respuesta.
- refactor: `Jsonifier` y `Jsonifyable` se trasladan a `hexagonal.facturacion.infrastructure.client.support`.
- chore: Actualización de Spring Boot parent de 4.1.0 a 4.1.1.
- chore: Actualización de Spring Cloud de 2025.1.2 a 2025.1.3.

### Removed
- remove: `FacturadorController`, `FacturadorService`, `model.dto.*` y `client.tesoreria.*` reemplazados por la nueva estructura hexagonal.

### Fuente
- Basado en análisis de cambios staged (`git diff HEAD`) en `pom.xml`, `src/main/java`, `src/test/java`, `.github/workflows/` y `git show HEAD` de las clases eliminadas.
- Fecha de release tomada de la fecha del entorno de trabajo.

## [0.4.4] - 2026-07-27

### Changed
- chore(config): Configuración de timeouts de OpenFeign en `bootstrap.yml`. Se establece `connectTimeout` en 15 segundos y `readTimeout` en 300 segundos (5 minutos) para mejorar la resiliencia en comunicaciones síncronas con servicios externos.

### Fuente
- Basado en análisis de cambios staged (`git diff HEAD`) en `src/main/resources/bootstrap.yml`.

## [0.4.3] - 2026-07-10

### Changed
- refactor: Extracción de la interfaz `Jsonifyable` para unificar el método `jsonify()` en DTOs. `FacturacionElectronicaDto` ahora implementa `Jsonifyable` en lugar de duplicar la lógica de serialización JSON.
- chore: Mejora del logging en `FacturadorService.sendOneByChequeraPagoId` con mensajes más descriptivos y formato mejorado para facilitar debugging.

### Fuente
- Basado en análisis de cambios locales (`git diff HEAD`) en `Jsonifyable.java`, `FacturacionElectronicaDto.java` y `FacturadorService.java`.

## [0.4.2] - 2026-06-19

### Fixed
- fix: Corregido formato de serialización ISO 8601 para OffsetDateTime en DTOs. Cambio del patrón de timezone `Z` (ej. `+0000`) a `XX` (ej. `+00:00`) para cumplir con el estándar ISO 8601. Afecta a: ChequeraCuotaDto, ChequeraPagoDto, ChequeraSerieDto, DomicilioDto, FacturacionElectronicaDto, LectivoDto.

### Changed
- chore: Mejorado logging de errores en `FacturadorService.sendOneByFacturacionElectronicaId` al fallar el envío de recibos.
- chore: Limpieza cosmética del archivo `banner.txt`.

### Fuente
- Basado en análisis de cambios locales (`git diff HEAD`) en DTOs, FacturadorService.java y banner.txt.

## [0.4.1] - 2026-06-16

### Changed
- chore: Actualización de Spring Boot parent de 4.0.5 a 4.1.0.
- chore: Actualización de Spring Cloud de 2025.1.0 a 2025.1.3.
- chore: Actualización de springdoc-openapi-starter-webmvc-ui de 3.0.2 a 3.0.3.

### Fuente
- Basado en análisis de dependencias en `pom.xml` (`git diff HEAD`) y documentación.

## [0.4.0] - 2026-04-04

### Changed
- refactor: Migración completa de Kotlin a Java puro en todos los DTOs del proyecto.
  - Los DTOs en `kotlin.tesoreria.*` fueron reescritos en Java en `model.dto.*`
  - Se eliminaron las dependencias de Kotlin (`kotlin-test`, `kotlin-stdlib`, `jackson-module-kotlin`)
  - Se eliminó el plugin `kotlin-maven-plugin` de la configuración de Maven
  - Los clientes Feign ahora referencian los nuevos paquetes Java

### Changed
- chore: Actualización de Spring Boot parent de 4.0.2 a 4.0.5.
- chore: Actualización de springdoc-openapi-starter-webmvc-ui de 3.0.1 a 3.0.2.
- chore: Actualización de JDK de 24 a 25 en configuración de proyecto y workflows.
- chore: Actualización de acciones de GitHub a últimas versiones:
  - `actions/checkout@v4` -> `v6`
  - `actions/setup-java@v4` -> `v5`
  - `actions/cache@v4` -> `v5`
  - `actions/deploy-pages@v4` -> `v5`
  - `docker/login-action@v3` -> `v4`
  - `docker/metadata-action@v5` -> `v6`
  - `docker/setup-buildx-action@v3` -> `v4`
  - `docker/build-push-action@v6` -> `v7`

### Added
- feat: Agregada dependencia `commons-fileupload` versión 1.6.0.

### Removed
- remove: Eliminación total del soporte para Kotlin.
- remove: Eliminación de todas las dependencias de Kotlin.

### Fuente
- Basado en análisis profundo de cambios locales (`git diff HEAD`) y código fuente.
- Actualización verificada en `pom.xml` y archivos de DTOs.

## [0.3.1] - 2026-02-03

### Changed
- chore: Actualización de Spring Boot parent de 4.0.1 a 4.0.2 para incorporar correcciones de seguridad y bug fixes.

### Fuente
- Basado en análisis de cambios locales (`git diff HEAD`) y actualización de dependencias en `pom.xml`.

## [0.3.0] - 2025-08-10

### Changed
- refactor(controller): Uso de `ResponseEntity.ok(...)` en todos los endpoints para mayor claridad y modernización del código.
- feat(service): Se amplía el rango de procesamiento de facturas pendientes de 60 a 90 días.

### Fuente
- Basado en análisis de código (`git diff HEAD`) y revisión de lógica en `FacturadorController` y `FacturadorService`.

## [0.2.0] - 2025-08-07

### Added
- feat: Se agrega el campo `idCondicionIva` en el DTO de facturación y su propagación en el builder y en el servicio principal para mayor compatibilidad con AFIP.

### Changed
- chore: Actualización de Spring Boot a 3.5.4.
- chore: Dockerfile ahora ajusta permisos de la aplicación para el usuario no privilegiado.

### Fuente
- Basado en análisis de código (`git diff HEAD`), historial de commits y actualización de dependencias en `pom.xml`.

## [0.1.0] - 2025-07-20

### Added
- Soporte para Java 24
- Integración con SonarCloud y análisis de código
- Análisis de cobertura con JaCoCo
- Método `jsonify()` en DTOs para logging estructurado
- Nuevo sistema de generación de documentación con Mermaid
- Integración mejorada con GitHub Pages
- Nueva configuración de Docker multi-stage build
- Integración con Spring Cloud 2025.0.0
- Implementación de caché con Caffeine
- Documentación automática con OpenAPI 2.8.9
- Soporte para Kotlin 2.2.0
- Integración con Eureka para registro de servicios
- Sistema de monitoreo con Spring Actuator
- Validación de datos con Spring Validation
- Endpoints de monitoreo y métricas
- Nuevo cliente Feign para integración con tesoreria-sender-service
- Implementación de envío programado de facturas pendientes cada hora
- Procesamiento automático de lotes de hasta 100 facturas

### Changed
- Optimización del procesamiento de facturas pendientes
  - Reducción del lote de procesamiento
  - Ajuste de la frecuencia de procesamiento
  - Mejora en el logging
- Migración de RabbitMQ a comunicación síncrona
  - Implementación de cliente Feign para comunicación directa
  - Actualización de servicios para comunicación síncrona
  - Mejora en el manejo de respuestas
- Actualización de dependencias
  - Spring Boot a 3.5.0
  - Spring Cloud a 2025.0.0
  - Kotlin a 2.1.21
  - OpenAPI a 2.8.8
- Actualización a Spring Boot 3.4.4
- Optimización del rendimiento con caché distribuido
- Reestructuración del código para mejor mantenibilidad
- Mejora en la documentación del proyecto
- Actualización de dependencias a sus últimas versiones estables

### Removed
- Eliminación de la configuración de RabbitMQ (RabbitMQConfig.java)
- Eliminación de los servicios de cola (ReciboQueueService.java)
- Eliminación de la comunicación asíncrona
- Eliminación de dependencias de RabbitMQ y Spring AMQP
- Eliminación de endpoints de prueba de colas
- Eliminación del endpoint manual de envío de recibos pendientes
- Eliminación de la configuración de RabbitMQ
- Eliminación de los servicios de cola

### Fixed
- Mejora en la gestión de transacciones
- Optimización del proceso de facturación
- Mejora en el sistema de logging
- Corrección en el manejo de errores en la comunicación síncrona
- Corrección en el manejo de mensajes asíncronos
- Mejora en la gestión de errores
- Optimización de la memoria con mejor manejo de recursos
- Mejora en la comunicación entre servicios

### Security
- Mejora en la validación de datos
- Actualización de dependencias de seguridad
- Implementación de validaciones en la comunicación entre servicios
- Implementación de validaciones de seguridad
- Mejora en el manejo de datos sensibles
- Mejora en la seguridad de la comunicación entre servicios

## [0.0.1-SNAPSHOT] - 2024-03-29

### Added
- Versión inicial del proyecto
- Configuración básica de Spring Boot
- Endpoints básicos para facturación
- Estructura base del proyecto
- Integración inicial con AFIP
- Sistema básico de logging

### Changed
- N/A

### Deprecated
- N/A

### Removed
- N/A

### Fixed
- N/A

### Security
- N/A 