# GorillaCMF — Punto de Venta (Java 21 + JavaFX + SQLite / SQL Server)

Sistema de Punto de Venta de escritorio desarrollado en **Java 21** y **JavaFX 21** con **arquitectura en capas** (una clase por archivo). Funciona listo para usar con **SQLite embebido** (cero instalación), incluye **Facturación Electrónica ARCA 100% gratuita vía SOAP directo**, **Promociones / Combos con costo y stock automáticos**, y soporta **Microsoft SQL Server** como modo opcional para entornos multi-caja en red.

---

## Características Principales (v2.6.0)

- **Punto de Venta (POS):**
  - Búsqueda rápida por ID, código de barras o nombre (incluye productos y `[PROMO]`) con **pestañas múltiples de carrito** para atender varios clientes a la vez.
  - Productos por unidad, kilo, gramo o litro, monto manual (`F4`), consulta de precios (`F8`), ventas en espera (`F9`), atajos de teclado (`F2`, `F4`, `F6`, `F8`, `F9`, `Esc`).
  - Buscador de clientes en vivo + consulta directa por **CUIT en Padrón ARCA** para autocompletar Factura A.
  - Cálculo de vuelto en efectivo, pago mixto (2 medios), descuentos, recargos automáticos por método de pago (editables en caja), e impresión/envío de tickets con **QR oficial ARCA** o WhatsApp.
- **Promociones y Combos (Productos Compuestos):**
  - Creación de combos compuestos por múltiples productos reales y sus cantidades (ej. *Promo Fernet + 2 Cocas*).
  - **Costo 100% automático:** se recalcula en vivo sumando el costo actual de sus componentes para mantener exactas las métricas de ganancia neta, con alerta visual si se vende por debajo del costo.
  - **Dos modos de precio de venta:**
    1. **Precio fijo ($):** precio redondo de cartel con cálculo en vivo de ahorro para el cliente, ganancia neta y margen `%`.
    2. **Descuento automático (% OFF):** porcentaje de descuento sobre la suma de componentes con redondeo configurable (`$10`, `$50`, `$100` o exacto). Si suben los componentes (por ejemplo con un ajuste masivo por marca), el precio de la promo se actualiza automáticamente.
  - **Stock dinámico y trazabilidad:** calcula en vivo cuántos combos alcanzan con el stock actual; al vender descuenta el stock real de cada componente y al cancelar/anular la venta repone exactamente lo descontado.
- **Productos, Categorías y Marcas:**
  - Base limpia desde cero en cada PC (sin categorías de ejemplo precargadas); cada comercio gestiona sus propias **Categorías y Marcas**.
  - ID automático, campos obligatorios marcados con asterisco rojo (`*`) y auto-selección de campos numéricos al hacer clic.
  - Alertas de stock mínimo, importación desde Excel (`.xlsx`), **Ajuste Masivo de Precios por Marca y/o Categoría** con vista previa de productos afectados y redondeo, y exportación a CSV.
- **Facturación Electrónica ARCA (100% gratuita vía SOAP directo):**
  - Integración directa con los Web Services oficiales `WSAA` (renovación automática cada 12 h con caché local), `WSFEv1` (Facturas A/B/C y Notas de Crédito A/B/C vinculadas con `CbtesAsoc` + `CondicionIVAReceptorId`) y `ws_sr_padron_a5` (autocompletado de clientes por CUIT).
  - Generador integrado de clave privada (`.key`) y pedido de certificado (`.csr`) con Bouncy Castle, soporte de `.crt + .key` o `.p12`, modo **Homologación (pruebas gratis)** / **Producción**, código **QR oficial ARCA** con ZXing y **cola de contingencia offline** con ticket provisorio y reintentos automáticos cada 3 minutos.
  - Guía paso a paso detallada dentro de **Ajustes → Facturación ARCA**.
- **Compras y Proveedores:** gestión de proveedores, productos sugeridos según historial, cantidades decimales, egreso automático en caja cuando se paga en efectivo e impacto en métricas para otros medios.
- **Caja Diaria y Arqueo Z:** apertura de caja, ingresos/egresos manuales, arqueo de cierre (esperado vs. contado) e historial de cierres.
- **Clientes y Cuenta Corriente:** datos fiscales (`CUIT`, condición frente al IVA, domicilio fiscal con autocompletado ARCA), seguimiento de deudas y abonos parciales/totales con recibo.
- **Métricas y Gráficos:** KPIs diarios/mensuales, filtros avanzados, gráficos de ingresos diarios, métodos de pago, top productos más vendidos y sección desplazable de **Productos con Más Ganancia Neta** (gráfico + tabla con ingresos, costo, ganancia y margen `%`).
- **Ajustes, Backups y Experiencia de Escritorio:**
  - **Importar / Restaurar Backup (`.db` / `.bak`)** con validación de integridad, respaldo preventivo automático previo (`PRE_RESTORE`) y migración automática de esquema con Flyway si el backup proviene de una versión anterior.
  - Intereses automáticos por método de pago, registro de auditoría, verificador de actualizaciones vía **GitHub Releases**, ventana adaptable a pantallas de notebook y **barra superior nativa oscura** en Windows 10/11.

---

## Arquitectura en Capas

```text
src/main/java/com/despensaisabel/pos/
├── config/           # AppPaths (%LOCALAPPDATA%\GorillaCMF), HikariCP y migraciones Flyway
├── model/            # Entidades de dominio, Promos, ARCA, DTOs y enums (1 clase por archivo)
├── dao/              # Interfaces DAO + implementaciones en dao/sqlite/ y dao/sqlserver/
├── service/          # Reglas de negocio, Promos, Tickets, CSV, Backups, XLSX, Updater y service/arca/
└── ui/               # JavaFX: vistas (ui/view), modales (ui/dialog), celdas (ui/cell) y utilidades
```

---

## Datos del Usuario (Windows)

Al ejecutarse, la aplicación guarda automáticamente todos sus datos fuera de `Program Files` en:

```text
%LOCALAPPDATA%\GorillaCMF\
├── gorillacmf.db           # Base de datos SQLite embebida (por defecto)
├── database.properties     # Configuración (db.type=sqlite | sqlserver, github.repo)
├── arca\                   # Certificados digitales (.key, .csr, .crt, .p12)
├── backups\                # Copias de seguridad automáticas diarias, manuales y pre-restore
└── logs\                   # Registro de eventos
```

---

## Compilación y Desarrollo

Requisitos: **JDK 21** y **Apache Maven 3.9+**.

```bash
# Ejecutar pruebas unitarias
mvn test

# Ejecutar en modo desarrollo
mvn javafx:run

# Empaquetar JAR y dependencias de ejecución
mvn clean package dependency:copy-dependencies -DoutputDirectory=target/jpackage-input -DincludeScope=runtime
```

### Generar el Instalador de Windows (`GorillaCMF_Setup_2.6.0.exe`)

1. Generar la imagen autocontenida con `jpackage` (usando `installer/gorillacmf.ico` y `com.despensaisabel.pos.ui.Launcher`).
2. Compilar el instalador único con **Inno Setup 6** usando [`installer/GorillaCMF.iss`](installer/GorillaCMF.iss).
3. Al subir un tag `v*` (por ejemplo `v2.6.0`), el workflow [`.github/workflows/release.yml`](.github/workflows/release.yml) compila y publica automáticamente el instalador en **GitHub Releases** para habilitar la actualización automática.
