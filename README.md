# GorillaCMF — Punto de Venta (Java 21 + JavaFX + SQLite / SQL Server)

Sistema de Punto de Venta de escritorio desarrollado en **Java 21** y **JavaFX 21** con **arquitectura en capas** (una clase por archivo). Funciona listo para usar con **SQLite embebido** (cero instalación) y soporta **Microsoft SQL Server** como modo opcional para entornos multi-caja en red.

---

## Características Principales

- **Punto de Venta (POS):** búsqueda rápida por código/nombre, productos por unidad/kilo/gramo/litro, monto manual, consulta de precios (`F8`), buscador de clientes en vivo, cálculo de vuelto en efectivo, pago mixto (2 medios), descuentos y recargos configurables, ventas en espera (`F9`), atajos de teclado (`F2`, `F4`, `F6`, `F8`, `F9`, `Esc`) e impresión/envío de tickets por WhatsApp.
- **Productos:** ABM de productos y categorías, stock mínimo con filtro de alertas, importación desde Excel (`.xlsx`), ajuste masivo de precios por categoría/porcentaje con redondeo e historial, y exportación a CSV.
- **Compras y Proveedores:** gestión de proveedores, productos sugeridos según historial de cada proveedor, cantidades decimales, egreso automático en caja cuando se paga en efectivo e impacto en métricas para otros medios.
- **Caja Diaria y Arqueo Z:** apertura de caja, ingresos/egresos manuales, arqueo de cierre (esperado vs. contado) e historial de cierres.
- **Clientes y Cuenta Corriente:** seguimiento de deudas, pagos parciales y totales con recibo e historial de abonos.
- **Métricas:** KPIs diarios/mensuales (ventas, ingresos, ganancia neta, gastos en compras, producto más popular), filtros avanzados, gráficos de tendencias y acciones contextuales sobre ventas.
- **Ajustes:** intereses automáticos por método de pago (editables en caja), auditoría de acciones críticas, backups automáticos diarios y manuales, y verificador de actualizaciones vía GitHub Releases.

---

## Arquitectura en Capas

```text
src/main/java/com/despensaisabel/pos/
├── config/           # AppPaths (%LOCALAPPDATA%\GorillaCMF), HikariCP y Flyway
├── model/            # Entidades de dominio, DTOs y enums (1 clase por archivo)
├── dao/              # Interfaces DAO + implementaciones en dao/sqlite/ y dao/sqlserver/
├── service/          # Reglas de negocio, Tickets, CSV, Backups, Importador XLSX y Updater
└── ui/               # JavaFX: vistas (ui/view), modales (ui/dialog), celdas (ui/cell) y utilidades
```

---

## Datos del Usuario (Windows)

Al ejecutarse, la aplicación guarda automáticamente sus datos fuera de `Program Files` en:

```text
%LOCALAPPDATA%\GorillaCMF\
├── gorillacmf.db           # Base de datos SQLite embebida (por defecto)
├── database.properties     # Configuración (db.type=sqlite | sqlserver, github.repo)
├── backups\                # Copias de seguridad automáticas diarias y manuales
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

# Empaquetar JAR y dependencias
mvn clean package dependency:copy-dependencies -DoutputDirectory=target/libs -DincludeScope=runtime
```

### Generar el Instalador de Windows (`GorillaCMF_Setup_2.1.0.exe`)

1. Generar la imagen autocontenida con `jpackage` (usando `installer/gorillacmf.ico`).
2. Compilar el instalador único con **Inno Setup 6** usando [`installer/GorillaCMF.iss`](installer/GorillaCMF.iss).
