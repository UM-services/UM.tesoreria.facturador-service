# UM.tesoreria.facturador-service

![Java](https://img.shields.io/badge/Java-25-red?style=for-the-badge&logo=openjdk)
![Spring Boot](https://img.shields.io/badge/Spring_Boot-4.2.0-green?style=for-the-badge&logo=spring-boot)
![Spring Cloud](https://img.shields.io/badge/Spring_Cloud-2026.0.0-green?style=for-the-badge&logo=spring-cloud)
![Caffeine](https://img.shields.io/badge/Caffeine_Cache-3.3.1-blue?style=for-the-badge)
![Maven](https://img.shields.io/badge/Maven-3.9+-blue?style=for-the-badge&logo=apache-maven)
![Docker](https://img.shields.io/badge/Docker-24.0+-blue?style=for-the-badge&logo=docker)
![SonarCloud](https://img.shields.io/badge/SonarCloud-latest-blue?style=for-the-badge&logo=sonarcloud)
![Spring WebFlux](https://img.shields.io/badge/Spring_WebFlux-7.1.x-green?style=for-the-badge&logo=spring)
![Spring Actuator](https://img.shields.io/badge/Spring_Actuator-4.2.x-green?style=for-the-badge&logo=spring)
![Jackson](https://img.shields.io/badge/Jackson-3.1.8?style=for-the-badge)
![Lombok](https://img.shields.io/badge/Lombok-1.18.48-pink?style=for-the-badge)
![OpenFeign](https://img.shields.io/badge/OpenFeign-declarative_clients-green?style=for-the-badge)
![Consul](https://img.shields.io/badge/Consul-service_discovery-F24C53?style=for-the-badge&logo=consul)
![OpenAPI](https://img.shields.io/badge/OpenAPI-3.3.0-blue?style=for-the-badge&logo=openapi)
![JUnit](https://img.shields.io/badge/JUnit-tests-green?style=for-the-badge&logo=junit5&logoColor=white)
[![UM.tesoreria.facturador-service CI](https://github.com/UM-services/UM.tesoreria.facturador-service/actions/workflows/maven.yml/badge.svg)](https://github.com/UM-services/UM.tesoreria.facturador-service/actions/workflows/maven.yml)
[![Quality Gate Status](https://sonarcloud.io/api/project_badges/measure?project=UM-services_UM.tesoreria.facturador-service&metric=alert_status)](https://sonarcloud.io/summary/new_code?id=UM-services_UM.tesoreria.facturador-service)
[![Coverage](https://sonarcloud.io/api/project_badges/measure?project=UM-services_UM.tesoreria.facturador-service&metric=coverage)](https://sonarcloud.io/summary/new_code?id=UM-services_UM.tesoreria.facturador-service)
[![GitHub Pages](https://github.com/UM-services/UM.tesoreria.facturador-service/actions/workflows/pages/pages-build-deployment/badge.svg)](https://um-services.github.io/UM.tesoreria.facturador-service/)

## 📋 Descripción

Microservicio de facturación electrónica para UM Tesorería. Se encarga de:
- Generación y gestión de facturas electrónicas
- Integración con AFIP para validación de comprobantes
- Procesamiento de pagos y recibos
- Gestión de transacciones y estados de facturación
- Caché de datos para optimización de rendimiento
- Comunicación síncrona con tesoreria-sender-service
- Despacho programado de envíos reclamados al core

## 🏗️ Arquitectura

El servicio sigue una arquitectura hexagonal (puertos y adaptadores) organizada por slices
bajo `um.tesoreria.facturador.hexagonal.facturacion`:

- **Datos** (`datos`): slices `chequeraCuota`, `chequeraFacturacionElectronica`, `chequeraPago`, `comprobante` y `facturacionElectronica`. Cada uno contiene modelo de dominio, puertos `in`/`out`, servicios de aplicación, casos de uso, adaptadores, DTOs de cliente y mappers.
- **Gateways** (`gateways`): integración externa `afip` (facturación electrónica), con el mismo patrón de puertos y adaptadores.
- **Procesos** (`procesos`): `emision` (facturación de cuotas y pendientes) y `envio` (despacho de envíos reclamados al core y envío al sender). `emision` expone su controlador REST sin scheduler automático; `envio` no expone controlador REST y utiliza el worker `EnvioFacturacionWorker`.
- **Soporte** (`infrastructure.client.support`): `Jsonifier` y `Jsonifyable` para logging estructurado.
- **Configuration**: configuración de Spring, OpenFeign, Consul y propiedades de envío (`FacturacionEnvioProperties`).

### Flujo de Datos
1. `EmisionController` recibe las peticiones HTTP de emisión y consulta; el `EnvioFacturacionWorker` dispara periódicamente el despacho de envíos.
2. El servicio de aplicación o el caso de uso de despacho delega en los casos de uso del proceso.
3. Los casos de uso obtienen datos a través de los slices de datos, del gateway AFIP y de los clientes de envío (`EnvioFacturacionCoreClient` y `ReciboEnvioClient`).
4. Los adaptadores de salida traducen entre el modelo de dominio y los DTOs de los servicios externos.

## 🚀 Stack Tecnológico

### Backend
- Java 25
- Spring Boot 4.2.0
- Spring Cloud 2026.0.0
- Maven 3.9+

### Herramientas y Utilidades
- SpringDoc OpenAPI 3.3.0
- Spring AOP
- Spring Validation
- Feign Client para comunicación síncrona
- SonarCloud para análisis de código
- JaCoCo para cobertura de pruebas

## 📚 Documentación

- [Documentación Técnica](https://um-services.github.io/UM.tesoreria.facturador-service/)
- [Wiki del Proyecto](https://github.com/UM-services/UM.tesoreria.facturador-service/wiki)
- [CHANGELOG.md](CHANGELOG.md)

## 🔄 API Endpoints

### Facturación
- `POST /api/tesoreria/facturador/emitir`: Emite una factura en AFIP. Recibe `tipo_documento`, `documento`, `tipo_afip`, `punto_venta`, `total`, `neto` e `id_condicion_iva`, y devuelve `resultado`, `cae`, `vencimiento_cae`, `numero_comprobante` y `mensaje`.
- `GET /api/tesoreria/facturador/consultar/{tipoAfip}/{puntoVenta}/{numeroComprobante}`: Consulta un comprobante en AFIP y devuelve sus datos normalizados (`encontrado`, `mensaje`, `numeroComprobante`, `cae`, `vencimientoCae`, `resultado`, `importe`, `documento`).
- `GET /api/tesoreria/facturador/facturaPendientes`: Procesa facturas pendientes (endpoint legacy conservado temporalmente)
- `GET /api/tesoreria/facturador/facturaOne/{chequeraPagoId}`: Procesa una factura específica (endpoint legacy conservado temporalmente)

### Características Principales
- Integración con Consul para registro de servicios
- Caché en memoria con Caffeine
- Validación de datos con Spring Validation
- Documentación automática con OpenAPI
- Monitoreo con Spring Actuator
- Comunicación síncrona con tesoreria-sender-service mediante `POST /api/tesoreria/sender/recibo/enviar/{id}`
- Worker de envío (`EnvioFacturacionWorker`) con `fixedDelay` configurable (5 segundos por defecto): reclama lotes FIFO al core con lease, despacha con concurrencia y límite de tasa, y registra resultado/backoff; distingue error transitorio, definitivo y `REINTENTOS_AGOTADOS`
- Emisión automática nocturna eliminada del facturador (`EmisionScheduler` ya no existe); la emisión de pendientes se dispara por el endpoint legacy `/facturaPendientes`
- Emisión masiva en lotes configurables (50 facturas por defecto) con alta masiva en core
- Verificación de idempotencia previa a emitir (`/pago/{chequeraPagoId}/existe`) para no duplicar CAE
- Exclusión mutua entre disparos concurrentes de la emisión de pendientes

#### Configuración de la emisión (`app.facturacion`)

| Propiedad | Variable de entorno | Default | Descripción |
|---|---|---|---|
| `emision-cron` | `APP_FACTURACION_EMISION_CRON` | `0 0 2 * * *` | Propiedad conservada en `bootstrap.yml`; no agenda la emisión porque `EmisionScheduler` fue eliminado. |
| `dias-atras` | `APP_FACTURACION_DIAS_ATRAS` | `90` | Días hacia atrás de pagos sin factura a revisar. |
| `dias-adelante` | `APP_FACTURACION_DIAS_ADELANTE` | `2` | Días hacia adelante incluidos en la ventana. |
| `lote-size` | `APP_FACTURACION_LOTE_SIZE` | `50` | Facturas por request al alta masiva de core (máximo 500 en core). |

#### Configuración del envío (`tesoreria.facturacion-electronica.envio`)

| Propiedad | Variable de entorno | Default | Descripción |
|---|---|---|---|
| `enabled` | `APP_FACTURACION_ENVIO_ENABLED` | `true` | Habilita el despacho de envíos. |
| `worker-delay-ms` | `APP_FACTURACION_ENVIO_WORKER_DELAY_MS` | `5000` | `fixedDelay` del worker en milisegundos. |
| `lote` | `APP_FACTURACION_ENVIO_LOTE` | `50` | Cantidad de envíos reclamados por lote al core. |
| `concurrencia` | `APP_FACTURACION_ENVIO_CONCURRENCIA` | `4` | Hilos concurrentes de envío dentro del lote. |
| `max-por-minuto` | `APP_FACTURACION_ENVIO_MAX_POR_MINUTO` | `120` | Ritmo máximo de envíos por minuto (`LimitadorTasa`). |
| `lease-segundos` | `APP_FACTURACION_ENVIO_LEASE_SEGUNDOS` | `300` | Duración del lease solicitado al core al reclamar. |
| `max-intentos` | `APP_FACTURACION_ENVIO_MAX_INTENTOS` | `8` | Intentos máximos antes de convertir un error transitorio en `ERROR_DEFINITIVO` (`REINTENTOS_AGOTADOS`). |
| `backoff-minutos` | — | `[1, 5, 15, 60, 360, 720, 1440]` | Minutos de espera por intento para errores transitorios (configurado en `bootstrap.yml`). |

## 🛠️ Desarrollo

### Requisitos
- JDK 25
- Docker 24.0+
- Maven 3.9+

### Configuración del Entorno Local

1. **Clonar el Repositorio**
```bash
git clone https://github.com/UM-services/UM.tesoreria.facturador-service.git
cd UM.tesoreria.facturador-service
```

2. **Compilar el Proyecto**
```bash
mvn clean package
```

3. **Ejecutar con Docker**
El `Dockerfile` es runtime-only: usa el JAR generado en el paso anterior (`target/um.tesoreria.facturador-service.jar`), por lo que hay que compilar antes de construir la imagen.
```bash
docker build -t um-tesoreria-facturador-service .
docker run -p 8080:8080 um-tesoreria-facturador-service
```

### Herramientas de Calidad

El proyecto utiliza varias herramientas para mantener la calidad del código:

1. **SonarCloud**
   - Análisis automático en cada PR
   - Dashboard público en [SonarCloud](https://sonarcloud.io/project/overview?id=UM-services_UM.tesoreria.facturador-service)

2. **JaCoCo**
   - Generación de informes de cobertura
   - Integración con SonarCloud

3. **GitHub Actions**
   - CI/CD automatizado
   - Generación de documentación
   - Análisis de calidad

## ✍️ Autor
- Universidad de Mendoza - Ing. Daniel Quinteros
