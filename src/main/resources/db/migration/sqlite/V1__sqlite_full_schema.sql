-- V1: Esquema completo de GorillaCMF POS para SQLite embebido

CREATE TABLE IF NOT EXISTS Categories (
    Id INTEGER PRIMARY KEY AUTOINCREMENT,
    Name TEXT NOT NULL UNIQUE COLLATE NOCASE
);

CREATE TABLE IF NOT EXISTS Products (
    Id INTEGER PRIMARY KEY AUTOINCREMENT,
    Barcode TEXT NOT NULL DEFAULT '' COLLATE NOCASE,
    InternalCode TEXT NOT NULL DEFAULT '' COLLATE NOCASE,
    Name TEXT NOT NULL,
    SalePrice REAL NOT NULL CHECK (SalePrice >= 0),
    CostPrice REAL NOT NULL DEFAULT 0,
    Stock REAL NOT NULL DEFAULT 0,
    MinStock REAL NOT NULL DEFAULT 0,
    CategoryId INTEGER NOT NULL,
    UnitType TEXT NOT NULL DEFAULT 'Unidad',
    FOREIGN KEY (CategoryId) REFERENCES Categories(Id)
);
CREATE INDEX IF NOT EXISTS IX_Products_Name ON Products(Name);
CREATE INDEX IF NOT EXISTS IX_Products_Barcode ON Products(Barcode);
CREATE INDEX IF NOT EXISTS IX_Products_InternalCode ON Products(InternalCode);

CREATE TABLE IF NOT EXISTS Clients (
    Id INTEGER PRIMARY KEY AUTOINCREMENT,
    Nombre TEXT NOT NULL,
    Telefono TEXT NOT NULL DEFAULT '',
    FechaRegistro TEXT NOT NULL DEFAULT (datetime('now', 'localtime')),
    TotalCompras INTEGER NOT NULL DEFAULT 0,
    DeudaTotal REAL NOT NULL DEFAULT 0
);

CREATE TABLE IF NOT EXISTS Ventas (
    Id TEXT PRIMARY KEY,
    Fecha TEXT NOT NULL DEFAULT (datetime('now', 'localtime')),
    Usuario TEXT NOT NULL DEFAULT 'Isabel',
    Cliente TEXT NOT NULL DEFAULT 'Consumidor Final',
    MetodoPago TEXT NOT NULL DEFAULT 'Efectivo',
    Subtotal REAL NOT NULL DEFAULT 0,
    Descuento REAL NOT NULL DEFAULT 0,
    Recargo REAL NOT NULL DEFAULT 0,
    Total REAL NOT NULL CHECK (Total >= 0),
    MontoPagado REAL NOT NULL DEFAULT 0,
    Factura INTEGER NOT NULL DEFAULT 0,
    Estado TEXT NOT NULL DEFAULT 'Completada',
    InvoiceNumber TEXT NOT NULL DEFAULT '',
    ClientId INTEGER NULL,
    FOREIGN KEY (ClientId) REFERENCES Clients(Id)
);
CREATE INDEX IF NOT EXISTS IX_Ventas_Fecha ON Ventas(Fecha DESC);
CREATE INDEX IF NOT EXISTS IX_Ventas_Estado ON Ventas(Estado);
CREATE INDEX IF NOT EXISTS IX_Ventas_ClientId ON Ventas(ClientId);

CREATE TABLE IF NOT EXISTS VentasDetalle (
    Id INTEGER PRIMARY KEY AUTOINCREMENT,
    VentaId TEXT NOT NULL,
    ProductoId INTEGER NULL,
    ProductoNombre TEXT NOT NULL,
    Cantidad REAL NOT NULL CHECK (Cantidad > 0),
    PrecioUnitario REAL NOT NULL CHECK (PrecioUnitario >= 0),
    CostoUnitario REAL NOT NULL DEFAULT 0,
    Subtotal REAL NOT NULL CHECK (Subtotal >= 0),
    UnitType TEXT NOT NULL DEFAULT 'Unidad',
    FOREIGN KEY (VentaId) REFERENCES Ventas(Id)
);
CREATE INDEX IF NOT EXISTS IX_VentasDetalle_VentaId ON VentasDetalle(VentaId);

CREATE TABLE IF NOT EXISTS VentasPagos (
    Id INTEGER PRIMARY KEY AUTOINCREMENT,
    VentaId TEXT NOT NULL,
    MetodoPago TEXT NOT NULL,
    Monto REAL NOT NULL CHECK (Monto >= 0),
    FOREIGN KEY (VentaId) REFERENCES Ventas(Id)
);
CREATE INDEX IF NOT EXISTS IX_VentasPagos_VentaId ON VentasPagos(VentaId);

CREATE TABLE IF NOT EXISTS Proveedores (
    Id INTEGER PRIMARY KEY AUTOINCREMENT,
    Nombre TEXT NOT NULL,
    Telefono TEXT NOT NULL DEFAULT '',
    Email TEXT NOT NULL DEFAULT '',
    Notas TEXT NOT NULL DEFAULT ''
);

CREATE TABLE IF NOT EXISTS Compras (
    Id TEXT PRIMARY KEY,
    Fecha TEXT NOT NULL DEFAULT (datetime('now', 'localtime')),
    Total REAL NOT NULL CHECK (Total >= 0),
    ProveedorId INTEGER NULL,
    ProveedorNombre TEXT NOT NULL DEFAULT 'Sin proveedor',
    MetodoPago TEXT NOT NULL DEFAULT 'Efectivo',
    FOREIGN KEY (ProveedorId) REFERENCES Proveedores(Id)
);

CREATE TABLE IF NOT EXISTS ComprasDetalle (
    Id INTEGER PRIMARY KEY AUTOINCREMENT,
    CompraId TEXT NOT NULL,
    ProductoId INTEGER NULL,
    ProductoNombre TEXT NOT NULL,
    Cantidad REAL NOT NULL CHECK (Cantidad > 0),
    CostoUnitario REAL NOT NULL CHECK (CostoUnitario >= 0),
    Subtotal REAL NOT NULL CHECK (Subtotal >= 0),
    FOREIGN KEY (CompraId) REFERENCES Compras(Id)
);
CREATE INDEX IF NOT EXISTS IX_ComprasDetalle_CompraId ON ComprasDetalle(CompraId);

CREATE TABLE IF NOT EXISTS CajaDiaria (
    Fecha TEXT PRIMARY KEY,
    MontoInicial REAL NOT NULL DEFAULT 0
);

CREATE TABLE IF NOT EXISTS CajaMovimientos (
    Id INTEGER PRIMARY KEY AUTOINCREMENT,
    Fecha TEXT NOT NULL DEFAULT (datetime('now', 'localtime')),
    Tipo TEXT NOT NULL,
    Concepto TEXT NOT NULL,
    Monto REAL NOT NULL CHECK (Monto > 0),
    Usuario TEXT NOT NULL DEFAULT 'Isabel'
);
CREATE INDEX IF NOT EXISTS IX_CajaMovimientos_Fecha ON CajaMovimientos(Fecha DESC);

CREATE TABLE IF NOT EXISTS CajaCierres (
    Id INTEGER PRIMARY KEY AUTOINCREMENT,
    Fecha TEXT NOT NULL,
    FechaCierre TEXT NOT NULL DEFAULT (datetime('now', 'localtime')),
    MontoInicial REAL NOT NULL DEFAULT 0,
    VentasEfectivo REAL NOT NULL DEFAULT 0,
    VentasOtrosMedios REAL NOT NULL DEFAULT 0,
    TotalIngresos REAL NOT NULL DEFAULT 0,
    TotalEgresos REAL NOT NULL DEFAULT 0,
    EfectivoEsperado REAL NOT NULL DEFAULT 0,
    EfectivoContado REAL NOT NULL DEFAULT 0,
    Diferencia REAL NOT NULL DEFAULT 0,
    Observaciones TEXT NOT NULL DEFAULT ''
);
CREATE INDEX IF NOT EXISTS IX_CajaCierres_Fecha ON CajaCierres(Fecha DESC);

CREATE TABLE IF NOT EXISTS PagosCuentaCorriente (
    Id INTEGER PRIMARY KEY AUTOINCREMENT,
    ClientId INTEGER NOT NULL,
    VentaId TEXT NULL,
    Fecha TEXT NOT NULL DEFAULT (datetime('now', 'localtime')),
    Monto REAL NOT NULL CHECK (Monto > 0),
    MetodoPago TEXT NOT NULL DEFAULT 'Efectivo',
    Observaciones TEXT NOT NULL DEFAULT '',
    FOREIGN KEY (ClientId) REFERENCES Clients(Id)
);
CREATE INDEX IF NOT EXISTS IX_PagosCC_ClientId ON PagosCuentaCorriente(ClientId);

CREATE TABLE IF NOT EXISTS PriceHistory (
    Id INTEGER PRIMARY KEY AUTOINCREMENT,
    ProductId INTEGER NULL,
    ProductoNombre TEXT NOT NULL,
    OldSalePrice REAL NOT NULL,
    NewSalePrice REAL NOT NULL,
    ChangePercent REAL NOT NULL,
    Motivo TEXT NOT NULL DEFAULT '',
    Fecha TEXT NOT NULL DEFAULT (datetime('now', 'localtime'))
);

CREATE TABLE IF NOT EXISTS AuditLog (
    Id INTEGER PRIMARY KEY AUTOINCREMENT,
    Fecha TEXT NOT NULL DEFAULT (datetime('now', 'localtime')),
    Accion TEXT NOT NULL,
    Entidad TEXT NOT NULL,
    Detalle TEXT NOT NULL,
    Usuario TEXT NOT NULL DEFAULT 'Isabel'
);
CREATE INDEX IF NOT EXISTS IX_AuditLog_Fecha ON AuditLog(Fecha DESC);

CREATE TABLE IF NOT EXISTS PaymentMethodConfig (
    MetodoPago TEXT PRIMARY KEY,
    RecargoPorcentaje REAL NOT NULL DEFAULT 0
);

INSERT OR IGNORE INTO Categories (Name) VALUES ('alfajores'), ('botellas');

INSERT OR IGNORE INTO PaymentMethodConfig (MetodoPago, RecargoPorcentaje) VALUES
    ('Efectivo', 0),
    ('Débito', 0),
    ('Crédito', 0),
    ('Transferencia', 0),
    ('QR / Billetera digital', 0),
    ('Cuenta Corriente', 0);
