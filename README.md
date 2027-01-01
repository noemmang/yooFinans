# 📈 YooFinans

💹 Plataforma para simular carteras de inversión en ETF y fondos indexados con precios reales de mercado.

YooFinans permite construir carteras virtuales, simular compras y ventas, programar aportaciones periódicas, comparar estrategias y estimar la fiscalidad española de las ganancias, todo sin arriesgar dinero real. 🔍📊

> ⚠️ YooFinans no es un broker, no ejecuta órdenes en mercados financieros y no ofrece asesoramiento financiero ni fiscal. Todas las operaciones son simuladas y las estimaciones fiscales son orientativas.

🌐 Aplicación: [yoofinans.noemmang.com](https://yoofinans.noemmang.com). El registro es abierto. El primer acceso tras un rato sin uso puede tardar unos segundos.

## 🧭 Más que un simulador

Una hoja de cálculo sirve para apuntar compras y calcular una rentabilidad. YooFinans va más allá:

- 📡 Usa **precios reales** descargados automáticamente cada día, sin datos inventados.
- 🧮 Aplica **comisiones configurables** y estima la **fiscalidad española** por ejercicio, con ventas parciales y compensación de pérdidas.
- 🔁 Distingue entre la **cartera simulada** con precios reales y las **simulaciones a futuro** con supuestos propios.
- 📈 Ofrece **dashboards** con evolución, distribución y rentabilidad por instrumento.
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
| `trading` | Compras, ventas, traspasos y órdenes de fondos |
| `instruments` | Catálogo de ETF y fondos |
| `marketdata` | Proveedores, precios e histórico |
| `analytics` | Rentabilidad y estadísticas |
| `investmentplans` | Aportaciones periódicas |
| `tax` | Reglas fiscales y estimaciones |
| `alerts` | Alertas de precio |
| `simulation` | Simulaciones a futuro |
| `notifications` | Avisos dentro de la aplicación |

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
- 🛒 Compras y ventas simuladas, incluidas ventas parciales por participaciones o porcentaje.
- 🏦 Órdenes de fondos con hora límite y traspasos entre fondos.
- 💸 Comisiones fijas, porcentuales o combinadas.
- 🇪🇸 Estimación orientativa de la fiscalidad española.
- 📊 Dashboard con valor, ganancias, rentabilidad, evolución y distribución.
- 🔁 Planes de inversión periódica.
- 🔭 Simulaciones a futuro: jubilación, interés compuesto, vivienda e hipoteca, y comparación de dos planes de ahorro.
- 🔔 Alertas de precio y notificaciones.
- 🔎 Mercado público con la ficha de cada instrumento.
- 🌍 Interfaz en español e inglés.

## 📚 Fuentes de datos

La aplicación trabaja con **precios diarios reales**, no en tiempo real.

| Instrumentos | Fuente |
|---|---|
| ETF iShares Core S&P 500 y MSCI World | Alpha Vantage (cierres de Xetra en euros) |
| ETF de emergentes y de renta fija | EODHD (cierres de Xetra en euros) |
| Fondos indexados Vanguard (global y EE. UU.) | EODHD (valor liquidativo) |

Cada fuente es un adaptador de un mismo puerto, por lo que puede cambiarse sin tocar el motor de inversión. Los datos nunca se inventan ni se rellenan huecos. Si una fuente corrige un cierre, el nuevo pasa a ser el vigente y el anterior se conserva.

## 🔌 API

API REST con errores devueltos como código (`{"code": "..."}`) que el frontend traduce. Las rutas marcadas con 🔒 exigen la cabecera `Authorization: Bearer <access token>`.

| Método y ruta | Descripción |
|---|---|
| `POST /api/auth/register` | Crea una cuenta con correo y contraseña |
| `POST /api/auth/login` | Devuelve un access token (15 minutos) y un refresh token |
| `POST /api/auth/refresh` | Cambia un refresh token por un par nuevo; los tokens se rotan en cada uso |
| `POST /api/auth/logout` | Revoca el refresh token |
| `POST /api/auth/password/forgot` | Envía por correo un enlace para restablecer la contraseña |
| `POST /api/auth/password/reset` | Guarda la contraseña nueva con ese enlace y cierra las sesiones |
| `GET /api/users/me` 🔒 | Perfil del usuario autenticado |
| `PUT /api/users/me/profile` 🔒 | Nombre de usuario y foto de perfil |
| `POST /api/users/me/password` 🔒 | Cambia la contraseña y cierra las demás sesiones |
| `POST /api/users/me/delete` 🔒 | Elimina la cuenta y todos sus datos |
| `GET/PUT /api/users/me/email-notifications` 🔒 | Avisos por correo (desactivados por defecto) |
| `POST /api/portfolios` 🔒 | Crea una cartera |
| `DELETE /api/portfolios/{id}` 🔒 | Elimina una cartera propia con su historial, posiciones y planes |
| `POST /api/simulations/calculate` 🔒 | Calcula una simulación a futuro |
| `GET/POST /api/simulations`, `DELETE .../{id}` 🔒 | Simulaciones guardadas del usuario |
| `PUT /api/simulations/{id}/name` 🔒 | Cambia el nombre de una simulación guardada |
| `GET /api/portfolios/{id}/tax` 🔒 | Estimación fiscal de la cartera |
| `POST /api/portfolios/{id}/transactions/transfer` 🔒 | Traspaso entre fondos con fecha |
| `POST /api/portfolios/{id}/orders/buy`, `/sell`, `/transfer` 🔒 | Órdenes de fondos pendientes de valoración |
| `GET /api/portfolios/{id}/orders`, `DELETE .../{orderId}` 🔒 | Consulta y anulación de órdenes |
| `GET/POST /api/alerts`, `DELETE .../{id}` 🔒 | Alertas de precio |
| `GET/DELETE /api/notifications`, `GET .../unread-count` 🔒 | Notificaciones |
| `POST /api/notifications/{id}/read`, `/read-all`, `DELETE .../{id}` 🔒 | Lectura y borrado de notificaciones |
| `GET/POST /api/portfolios/{id}/plans`, `DELETE .../{planId}` 🔒 | Planes periódicos de compra |
| `GET /api/portfolios` 🔒 | Carteras del usuario |
| `GET /api/portfolios/{id}` 🔒 | Una cartera propia (404 si no existe o es de otro usuario) |
| `PUT /api/portfolios/{id}/name` 🔒 | Cambia el nombre de una cartera propia |
| `PUT /api/portfolios/{id}/fees` 🔒 | Comisiones de la cartera: fijo y porcentaje de compra y de venta |
| `POST /api/portfolios/{id}/transactions/buy` 🔒 | Compra por importe al cierre de una sesión; cobra importe más comisión |
| `POST /api/portfolios/{id}/transactions/sell` 🔒 | Venta total o parcial por participaciones o porcentaje; cobra importe menos comisión |
| `GET /api/portfolios/{id}/transactions` 🔒 | Historial paginado y con filtros, de la más reciente a la más antigua |
| `GET /api/portfolios/{id}/holdings` 🔒 | Posiciones actuales de la cartera |
| `GET /api/portfolios/{id}/summary` 🔒 | Valor, rentabilidad, ganancias, comisiones y distribución |
| `GET /api/portfolios/{id}/evolution` 🔒 | Evolución sesión a sesión desde la primera operación |
| `GET /api/instruments` | Catálogo de instrumentos |
| `GET /api/instruments/market` | Mercado: cada instrumento con su último cierre y su variación a un día, un mes y tres meses |
| `GET /api/instruments/{id}` | Un instrumento (404 `INSTRUMENT_NOT_FOUND` si no existe) |
| `GET /api/instruments/{id}/prices?from=&to=` | Cierres diarios vigentes ordenados por fecha, con rango opcional |
| `GET /actuator/health` | Estado de la aplicación |

La documentación con OpenAPI (Swagger UI) está pendiente.

## 🔄 CI/CD

- 🔨 **CI** (GitHub Actions): en cada push a `main` y en cada pull request compila y ejecuta los tests del backend (con PostgreSQL real en un contenedor desechable, mediante Testcontainers) y del frontend.
- 🐳 **Imagen**: cuando la CI pasa en `main`, un workflow construye la imagen Docker del backend y la publica en GitHub Container Registry.
- 🚀 **Despliegue**: el mismo workflow actualiza el Job de ingestión y la API con la nueva imagen y publica el frontend, con un acceso a Azure sin contraseñas guardadas (OIDC).
- 🤖 **Dependabot**: propone cada semana las actualizaciones de Maven, npm, Docker, Docker Compose y GitHub Actions; las de tipo patch y minor se fusionan solas si la CI está en verde.

## ☁️ Despliegue en Azure

El objetivo es un coste mensual de unos 10 € como máximo, con escalado a cero:

| Componente | Servicio | Estado |
|---|---|---|
| Actualización diaria de precios | Azure Container Apps Jobs (cada día laborable a las 18:30 UTC) | ✅ Desplegado |
| Base de datos | Neon (Frankfurt) | ✅ En uso |
| Imágenes de contenedor | GitHub Container Registry | ✅ En uso |
| Backend | Azure Container Apps (de cero a una réplica) | ✅ Desplegado |
| Frontend | Azure Static Web Apps | ✅ Desplegado |

Se aceptan arranques en frío del backend a cambio de mantener el gasto muy bajo.

## 🔐 Seguridad

- Contraseñas guardadas solo como hash y refresh tokens rotados en cada uso.
- CORS limitado al dominio del frontend y cabeceras CSP.
- Límite de registros, intentos de login y correos de recuperación por IP.
- Los enlaces de recuperación caducan a los 30 minutos, sirven una vez y se guardan solo como hash.
- Cada usuario solo accede a sus propios datos.

## 🚧 Estado del proyecto

🟡 **En desarrollo activo.** Se construye por fases y la arquitectura puede cambiar por el camino.

| Fase | Contenido | Estado |
|---|---|---|
| 0 | Repositorio y estructura base | ✅ Hecha |
| 1 | Datos de mercado y actualización diaria | ✅ Hecha: catálogo, ingestión, API de consulta, gráfico y Job diario en Azure |
| 2 | Usuarios y carteras | ✅ Hecha: registro, login con JWT y refresh token, perfil, carteras y su frontend |
| 3 | Compras y ventas | ✅ Hecha: compras, ventas, comisiones, posiciones, historial y su frontend |
| 4 | Dashboard y análisis | ✅ Hecha: patrimonio, rentabilidad, ganancias, comisiones, evolución y distribución |
| 5 | Planes periódicos y simulaciones | ✅ Hecha: planes ejecutados por el Job y simulaciones a futuro por tipos, que se pueden guardar |
| 6 | Alertas | ✅ Hecha: alertas de precio y notificaciones dentro de la app |
| 7 | Fiscalidad | ✅ Hecha: estimación por cartera y ejercicio, regla de recompra y compensación de pérdidas |
| 8 | Fondos indexados tradicionales | 🟡 En pruebas: fondos reales, órdenes y traspasos |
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