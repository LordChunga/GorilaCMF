-- V2: Mejoras integrales del POS (Descuentos, Pago Mixto, Caja/Arqueo, Cta Cte parcial,
--     Stock mínimo y vencimientos, Proveedores, Historial de precios, Auditoría y Ganancia por gramo)

-- 1. Products: Stock mínimo y fecha de vencimiento
IF COL_LENGTH(N'dbo.Products', N'MinStock') IS NULL
    ALTER TABLE dbo.Products ADD MinStock DECIMAL(18,3) NOT NULL CONSTRAINT DF_Products_MinStock DEFAULT 0;

IF COL_LENGTH(N'dbo.Products', N'ExpirationDate') IS NULL
    ALTER TABLE dbo.Products ADD ExpirationDate DATE NULL;

-- 2. Ventas: Subtotal, Descuento, Recargo, MontoPagado (para pagos parciales en Cta Cte)
IF COL_LENGTH(N'dbo.Ventas', N'Subtotal') IS NULL
    ALTER TABLE dbo.Ventas ADD Subtotal DECIMAL(18,2) NOT NULL CONSTRAINT DF_Ventas_Subtotal DEFAULT 0;

IF COL_LENGTH(N'dbo.Ventas', N'Descuento') IS NULL
    ALTER TABLE dbo.Ventas ADD Descuento DECIMAL(18,2) NOT NULL CONSTRAINT DF_Ventas_Descuento DEFAULT 0;

IF COL_LENGTH(N'dbo.Ventas', N'Recargo') IS NULL
    ALTER TABLE dbo.Ventas ADD Recargo DECIMAL(18,2) NOT NULL CONSTRAINT DF_Ventas_Recargo DEFAULT 0;

IF COL_LENGTH(N'dbo.Ventas', N'MontoPagado') IS NULL
    ALTER TABLE dbo.Ventas ADD MontoPagado DECIMAL(18,2) NOT NULL CONSTRAINT DF_Ventas_MontoPagado DEFAULT 0;

-- 3. VentasDetalle: UnitType para cálculo exacto de ganancia en productos por Gramo
IF COL_LENGTH(N'dbo.VentasDetalle', N'UnitType') IS NULL
    ALTER TABLE dbo.VentasDetalle ADD UnitType NVARCHAR(30) NOT NULL CONSTRAINT DF_VentasDetalle_UnitType DEFAULT N'Unidad';

-- 4. Pagos de venta (soporte para pago mixto)
IF OBJECT_ID(N'dbo.VentasPagos', N'U') IS NULL
BEGIN
    CREATE TABLE dbo.VentasPagos (
        Id INT IDENTITY(1,1) NOT NULL PRIMARY KEY,
        VentaId NVARCHAR(36) NOT NULL,
        MetodoPago NVARCHAR(60) NOT NULL,
        Monto DECIMAL(18,2) NOT NULL CONSTRAINT CK_VentasPagos_Monto CHECK (Monto >= 0),
        CONSTRAINT FK_VentasPagos_Ventas FOREIGN KEY (VentaId) REFERENCES dbo.Ventas(Id)
    );
    CREATE INDEX IX_VentasPagos_VentaId ON dbo.VentasPagos(VentaId);
END;

-- 5. Movimientos de caja (Ingresos / Egresos manuales)
IF OBJECT_ID(N'dbo.CajaMovimientos', N'U') IS NULL
BEGIN
    CREATE TABLE dbo.CajaMovimientos (
        Id INT IDENTITY(1,1) NOT NULL PRIMARY KEY,
        Fecha DATETIME2 NOT NULL CONSTRAINT DF_CajaMov_Fecha DEFAULT SYSDATETIME(),
        Tipo NVARCHAR(20) NOT NULL,
        Concepto NVARCHAR(200) NOT NULL,
        Monto DECIMAL(18,2) NOT NULL CONSTRAINT CK_CajaMov_Monto CHECK (Monto > 0),
        Usuario NVARCHAR(100) NOT NULL CONSTRAINT DF_CajaMov_Usuario DEFAULT N'Isabel'
    );
    CREATE INDEX IX_CajaMovimientos_Fecha ON dbo.CajaMovimientos(Fecha DESC);
END;

-- 6. Cierres de caja (Arqueo Z)
IF OBJECT_ID(N'dbo.CajaCierres', N'U') IS NULL
BEGIN
    CREATE TABLE dbo.CajaCierres (
        Id INT IDENTITY(1,1) NOT NULL PRIMARY KEY,
        Fecha DATE NOT NULL,
        FechaCierre DATETIME2 NOT NULL CONSTRAINT DF_CajaCierres_FechaCierre DEFAULT SYSDATETIME(),
        MontoInicial DECIMAL(18,2) NOT NULL DEFAULT 0,
        VentasEfectivo DECIMAL(18,2) NOT NULL DEFAULT 0,
        VentasOtrosMedios DECIMAL(18,2) NOT NULL DEFAULT 0,
        TotalIngresos DECIMAL(18,2) NOT NULL DEFAULT 0,
        TotalEgresos DECIMAL(18,2) NOT NULL DEFAULT 0,
        EfectivoEsperado DECIMAL(18,2) NOT NULL DEFAULT 0,
        EfectivoContado DECIMAL(18,2) NOT NULL DEFAULT 0,
        Diferencia DECIMAL(18,2) NOT NULL DEFAULT 0,
        Observaciones NVARCHAR(300) NOT NULL CONSTRAINT DF_CajaCierres_Obs DEFAULT N''
    );
    CREATE INDEX IX_CajaCierres_Fecha ON dbo.CajaCierres(Fecha DESC);
END;

-- 7. Pagos parciales de Cuenta Corriente
IF OBJECT_ID(N'dbo.PagosCuentaCorriente', N'U') IS NULL
BEGIN
    CREATE TABLE dbo.PagosCuentaCorriente (
        Id INT IDENTITY(1,1) NOT NULL PRIMARY KEY,
        ClientId INT NOT NULL,
        VentaId NVARCHAR(36) NULL,
        Fecha DATETIME2 NOT NULL CONSTRAINT DF_PagosCC_Fecha DEFAULT SYSDATETIME(),
        Monto DECIMAL(18,2) NOT NULL CONSTRAINT CK_PagosCC_Monto CHECK (Monto > 0),
        MetodoPago NVARCHAR(60) NOT NULL CONSTRAINT DF_PagosCC_Metodo DEFAULT N'Efectivo',
        Observaciones NVARCHAR(200) NOT NULL CONSTRAINT DF_PagosCC_Obs DEFAULT N'',
        CONSTRAINT FK_PagosCC_Clients FOREIGN KEY (ClientId) REFERENCES dbo.Clients(Id)
    );
    CREATE INDEX IX_PagosCC_ClientId ON dbo.PagosCuentaCorriente(ClientId);
END;

-- 8. Proveedores y vinculación con Compras
IF OBJECT_ID(N'dbo.Proveedores', N'U') IS NULL
CREATE TABLE dbo.Proveedores (
    Id INT IDENTITY(1,1) NOT NULL PRIMARY KEY,
    Nombre NVARCHAR(150) NOT NULL,
    Telefono NVARCHAR(60) NOT NULL CONSTRAINT DF_Proveedores_Tel DEFAULT N'',
    Email NVARCHAR(150) NOT NULL CONSTRAINT DF_Proveedores_Email DEFAULT N'',
    Notas NVARCHAR(300) NOT NULL CONSTRAINT DF_Proveedores_Notas DEFAULT N''
);

IF COL_LENGTH(N'dbo.Compras', N'ProveedorId') IS NULL
    ALTER TABLE dbo.Compras ADD ProveedorId INT NULL CONSTRAINT FK_Compras_Proveedores REFERENCES dbo.Proveedores(Id);

IF COL_LENGTH(N'dbo.Compras', N'ProveedorNombre') IS NULL
    ALTER TABLE dbo.Compras ADD ProveedorNombre NVARCHAR(150) NOT NULL CONSTRAINT DF_Compras_ProvNombre DEFAULT N'Sin proveedor';

-- Permitir cantidades decimales en ComprasDetalle
IF EXISTS (
    SELECT 1 FROM INFORMATION_SCHEMA.COLUMNS
    WHERE TABLE_NAME = N'ComprasDetalle' AND COLUMN_NAME = N'Cantidad' AND DATA_TYPE = N'int'
)
BEGIN
    IF OBJECT_ID(N'dbo.CK_ComprasDetalle_Cantidad', N'C') IS NOT NULL
        ALTER TABLE dbo.ComprasDetalle DROP CONSTRAINT CK_ComprasDetalle_Cantidad;
    ALTER TABLE dbo.ComprasDetalle ALTER COLUMN Cantidad DECIMAL(18,3) NOT NULL;
    ALTER TABLE dbo.ComprasDetalle ADD CONSTRAINT CK_ComprasDetalle_Cantidad CHECK (Cantidad > 0);
END;

-- 9. Historial de ajustes masivos de precios
IF OBJECT_ID(N'dbo.PriceHistory', N'U') IS NULL
BEGIN
    CREATE TABLE dbo.PriceHistory (
        Id INT IDENTITY(1,1) NOT NULL PRIMARY KEY,
        ProductId INT NULL,
        ProductoNombre NVARCHAR(200) NOT NULL,
        OldSalePrice DECIMAL(18,2) NOT NULL,
        NewSalePrice DECIMAL(18,2) NOT NULL,
        ChangePercent DECIMAL(8,2) NOT NULL,
        Motivo NVARCHAR(200) NOT NULL CONSTRAINT DF_PriceHistory_Motivo DEFAULT N'',
        Fecha DATETIME2 NOT NULL CONSTRAINT DF_PriceHistory_Fecha DEFAULT SYSDATETIME()
    );
END;

-- 10. Auditoría de acciones críticas
IF OBJECT_ID(N'dbo.AuditLog', N'U') IS NULL
BEGIN
    CREATE TABLE dbo.AuditLog (
        Id INT IDENTITY(1,1) NOT NULL PRIMARY KEY,
        Fecha DATETIME2 NOT NULL CONSTRAINT DF_AuditLog_Fecha DEFAULT SYSDATETIME(),
        Accion NVARCHAR(80) NOT NULL,
        Entidad NVARCHAR(80) NOT NULL,
        Detalle NVARCHAR(500) NOT NULL,
        Usuario NVARCHAR(100) NOT NULL CONSTRAINT DF_AuditLog_Usuario DEFAULT N'Isabel'
    );
    CREATE INDEX IX_AuditLog_Fecha ON dbo.AuditLog(Fecha DESC);
END;
