# 📈 YooFinans

💹 Plataforma para simular carteras de inversión en ETF y fondos indexados con precios reales de mercado.

YooFinans permite construir carteras virtuales, simular compras y ventas, programar aportaciones periódicas, comparar estrategias y estimar la fiscalidad española de las ganancias, todo sin arriesgar dinero real. 🔍📊

> ⚠️ YooFinans no es un broker, no ejecuta órdenes en mercados financieros y no ofrece asesoramiento financiero ni fiscal. Todas las operaciones son simuladas y las estimaciones fiscales son orientativas.

🌐 Dirección prevista: `yoofinans.noemmang.com`

## 🧭 Más que un simulador

Una hoja de cálculo sirve para apuntar compras y calcular una rentabilidad. YooFinans va más allá:

- 📡 Usa **precios reales** descargados automáticamente cada día, sin datos inventados.
- 🧮 Calcula **comisiones configurables** y **fiscalidad española** por ejercicio, con ventas parciales y compensación de pérdidas.
- 🔁 Distingue entre **simulación de cartera** y **backtesting** con datos históricos.
- 📈 Ofrece **dashboards** con evolución, distribución y rentabilidad por instrumento y por periodo.
- 🔔 Avisa mediante **alertas de precio** comprobadas por tareas programadas.
- 🏦 Trata igual ETF y fondos tradicionales, con reglas de ejecución propias para cada uno.

## 🎓 Finalidad del proyecto

Es un proyecto personal publicado con fines didácticos y educativos. Sirve para aprender y probar:

- 🏛️ **Arquitectura hexagonal** dentro de un monolito modular.
- ☕ **Backend Java** con Spring Boot, JPA y PostgreSQL.
- 💶 **Cálculo financiero preciso** con `BigDecimal`.
- 🧪 **Pruebas** de reglas de negocio y de arquitectura.
- 🔐 **Autenticación** con JWT y refresh token.
- ⏱️ **Tareas programadas** independientes del backend.
- 🅰️ **Frontend Angular** con soporte bilingüe.
- ☁️ **Despliegue en la nube** con escalado a cero y coste mínimo.
- 🔄 **CI/CD** con GitHub Actions.

## 🏗️ Arquitectura

YooFinans es un **monolito modular** con **arquitectura hexagonal**. No usa microservicios: para un proyecto de este tamaño añadirían complejidad sin aportar nada.

```
            Navegador
                │
                ▼
     Angular (frontend estático)
                │  REST + JWT
                ▼
  ┌───────────────────────────────┐
  │  Backend Spring Boot          │
  │  (monolito modular)           │
  └───────────────┬───────────────┘
                  │
                  ▼
        PostgreSQL (Neon)
                  ▲
                  │
  Job de ingestión ───► Fuente de precios
```

El **Job de ingestión** usa el mismo código y la misma imagen que el backend, arrancado con otro perfil. Descarga los precios, los valida, los guarda y termina.

### 🧩 Módulos

| Módulo | Responsabilidad |
|---|---|
| `identity` | Usuarios y autenticación |
| `portfolio` | Carteras y posiciones |
| `trading` | Compras, ventas y órdenes |
| `instruments` | Catálogo de ETF y fondos |
| `marketdata` | Proveedores, precios e histórico |
| `analytics` | Rentabilidad y estadísticas |
| `investmentplans` | Aportaciones periódicas |
| `tax` | Reglas fiscales y estimaciones |
| `alerts` | Alertas de precio |
| `simulation` | Simulaciones y backtesting |

### ⬡ Capas de cada módulo

```
modulo/
├── domain/        entidades y reglas de negocio (Java puro)
├── application/   casos de uso y puertos
└── adapter/
    ├── in/        controladores REST y tareas programadas
    └── out/       persistencia y clientes externos
```

El dominio no depende de Spring ni de JPA. Las reglas de dependencia entre capas se verifican con tests de arquitectura.

## 🛠️ Stack tecnológico

### ⚙️ Backend
- ☕ Java 25 (LTS)
- 🌱 Spring Boot 4.2
- 📦 Maven
- 🗄️ Spring Data JPA / Hibernate
- 🔀 Flyway (migraciones de base de datos)
- 🔐 Spring Security con JWT
- 💶 `BigDecimal` para importes y cantidades

### 🎨 Frontend
- 🅰️ Angular (componentes standalone y signals)
- 🧱 Angular Material
- 📊 Apache ECharts
- 🌍 Transloco (español e inglés)

### 🗃️ Datos
- 🐘 PostgreSQL
- ☁️ Neon (PostgreSQL gestionado con suspensión automática)

### 🧪 Calidad
- ✅ JUnit 5 y Mockito
- 🐳 Testcontainers
- 🏛️ ArchUnit

### ☁️ Infraestructura y DevOps
- 🐳 Docker
- 🔄 GitHub Actions
- 🤖 Dependabot
- 🚀 Azure Container Apps y Azure Container Apps Jobs
- 🌐 Azure Static Web Apps

## ✨ Funcionalidades principales

- 💼 Carteras virtuales sin límite de dinero, con posiciones, ganancias e historial de operaciones.
- 🛒 Compras y ventas simuladas, incluidas ventas parciales.
- 💸 Comisiones fijas, porcentuales o combinadas.
- 🇪🇸 Estimación de la fiscalidad española, versionada por ejercicio.
- 📊 Dashboard con patrimonio, rentabilidad, evolución y distribución.
- 🔁 Planes de inversión periódica.
- ⏪ Simulaciones históricas y backtesting.
- 🔔 Alertas de precio.
- 🎯 Objetivos de inversión.
- 🧾 Informe fiscal anual orientativo.
- 🌍 Interfaz en español e inglés.

## 📚 Fuentes de datos

La aplicación trabaja con **precios diarios reales** de ETF UCITS. Los instrumentos iniciales son dos ETF de iShares:

- 🌎 iShares Core S&P 500 UCITS ETF (acumulación)
- 🌐 iShares Core MSCI World UCITS ETF (acumulación)

La primera fuente de precios es **Alpha Vantage** (cierres diarios de Xetra en euros, con el histórico limitado que permite su plan gratuito). El acceso se hace a través de un puerto con adaptadores intercambiables, de modo que el proveedor puede cambiarse sin tocar el motor de inversión. Los datos nunca se inventan: si faltan, se registra el hueco. Si la fuente corrige un cierre ya guardado, la corrección pasa a ser el precio vigente y el anterior se conserva, nunca se sobrescribe en silencio.

## 🔌 API

API REST con errores devueltos como código (`{"code": "..."}`) que el frontend traduce. Las rutas marcadas con 🔒 exigen la cabecera `Authorization: Bearer <access token>`.

| Método y ruta | Descripción |
|---|---|
| `POST /api/auth/register` | Crea una cuenta con correo y contraseña |
| `POST /api/auth/login` | Devuelve un access token (15 minutos) y un refresh token |
| `POST /api/auth/refresh` | Cambia un refresh token por un par nuevo; los tokens se rotan en cada uso |
| `POST /api/auth/logout` | Revoca el refresh token |
| `GET /api/users/me` 🔒 | Perfil del usuario autenticado |
| `PUT /api/users/me/profile` 🔒 | Nombre de usuario y foto de perfil |
| `POST /api/portfolios` 🔒 | Crea una cartera |
| `DELETE /api/portfolios/{id}` 🔒 | Elimina una cartera propia con su historial, posiciones y planes |
| `POST /api/simulations/periodic` 🔒 | Simulación histórica de aportaciones periódicas |
| `GET/POST /api/simulations/saved`, `DELETE .../{id}` 🔒 | Simulaciones guardadas del usuario |
| `GET/POST /api/portfolios/{id}/plans`, `DELETE .../{planId}` 🔒 | Planes periódicos de compra |
| `GET /api/portfolios` 🔒 | Carteras del usuario |
| `GET /api/portfolios/{id}` 🔒 | Una cartera propia (404 si no existe o es de otro usuario) |
| `PUT /api/portfolios/{id}/fees` 🔒 | Comisiones de la cartera: fijo y porcentaje de compra y de venta |
| `POST /api/portfolios/{id}/transactions/buy` 🔒 | Compra por importe al cierre de una sesión; cobra importe más comisión |
| `POST /api/portfolios/{id}/transactions/sell` 🔒 | Venta total o parcial por participaciones; cobra importe menos comisión |
| `GET /api/portfolios/{id}/transactions` 🔒 | Historial de operaciones, de la más reciente a la más antigua |
| `GET /api/portfolios/{id}/holdings` 🔒 | Posiciones actuales de la cartera |
| `GET /api/portfolios/{id}/summary` 🔒 | Patrimonio, rentabilidad, ganancias, comisiones y distribución |
| `GET /api/portfolios/{id}/evolution` 🔒 | Patrimonio sesión a sesión desde la primera operación |
| `GET /api/instruments` | Catálogo de instrumentos |
| `GET /api/instruments/market` | Mercado: cada instrumento con su último cierre y su variación a un día, un mes y tres meses |
| `GET /api/instruments/{id}` | Un instrumento (404 `INSTRUMENT_NOT_FOUND` si no existe) |
| `GET /api/instruments/{id}/prices?from=&to=` | Cierres diarios vigentes ordenados por fecha, con rango opcional |
| `GET /actuator/health` | Estado de la aplicación |

La documentación con OpenAPI (Swagger UI) está pendiente.

## 🔄 CI/CD

- 🔨 **CI** (GitHub Actions): en cada push a `main` y en cada pull request compila y ejecuta los tests del backend (con PostgreSQL real en un contenedor desechable, mediante Testcontainers) y del frontend.
- 🐳 **Imagen**: cuando la CI pasa en `main`, un workflow construye la imagen Docker del backend y la publica en GitHub Container Registry.
- 🚀 **Despliegue**: el mismo workflow apunta el Job de ingestión de Azure a la nueva imagen, con un acceso sin contraseñas guardadas (OIDC).
- 🤖 **Dependabot**: propone cada semana las actualizaciones de Maven, npm, Docker, Docker Compose y GitHub Actions; las de tipo patch y minor se fusionan solas si la CI está en verde.

## ☁️ Despliegue en Azure

El objetivo es un coste mensual de unos 10 € como máximo, con escalado a cero:

| Componente | Servicio | Estado |
|---|---|---|
| Actualización diaria de precios | Azure Container Apps Jobs (cada día laborable a las 18:30 UTC) | ✅ Desplegado |
| Base de datos | Neon (Frankfurt) | ✅ En uso |
| Imágenes de contenedor | GitHub Container Registry | ✅ En uso |
| Backend | Azure Container Apps (puede bajar a cero réplicas) | 🚧 Previsto |
| Frontend | Azure Static Web Apps | 🚧 Previsto |

Se aceptan arranques en frío del backend a cambio de mantener el gasto muy bajo.

## 🚧 Estado del proyecto

🟡 **En desarrollo activo.** Se construye por fases y la arquitectura puede cambiar por el camino.

| Fase | Contenido | Estado |
|---|---|---|
| 0 | Repositorio y estructura base | ✅ Hecha |
| 1 | Datos de mercado y actualización diaria | ✅ Hecha: catálogo, ingestión, API de consulta, gráfico y Job diario en Azure |
| 2 | Usuarios y carteras | ✅ Hecha: registro, login con JWT y refresh token, perfil, carteras y su frontend |
| 3 | Compras y ventas | ✅ Hecha: compras, ventas, comisiones, posiciones, historial y su frontend |
| 4 | Dashboard y análisis | ✅ Hecha: patrimonio, rentabilidad, ganancias, comisiones, evolución y distribución |
| 5 | Planes periódicos y simulaciones | ✅ Hecha: planes ejecutados por el Job, simulación histórica, comparación de repartos y simulaciones guardadas |
| 6 | Alertas | ✅ Hecha: alertas de precio y notificaciones dentro de la app |
| 7 | Fiscalidad | ✅ Hecha: estimación por cartera y ejercicio, regla de recompra y compensación de pérdidas |
| 8 | Fondos indexados tradicionales | 🟡 En curso: fondos reales con su valor liquidativo diario |
| 9 | Objetivos y ampliaciones | ⬜ Pendiente |

## 📂 Estructura del repositorio

```
yoofinans/
├── backend/     API Spring Boot
├── frontend/    aplicación Angular
├── infra/       Docker y notas de Azure
└── .github/     workflows de GitHub Actions
```

## 📄 Licencia

Este proyecto no tiene una licencia de uso abierto: todos los derechos están reservados. El código es público y puede consultarse y revisarse con fines educativos y de evaluación. No se autoriza su uso comercial ni su redistribución sin permiso del autor.

## 👨‍💻 Autor

**Noe Mmang Obono**

🐙 GitHub: [@noemmang](https://github.com/noemmang)

Proyecto publicado con fines didácticos y educativos. 🎓📚