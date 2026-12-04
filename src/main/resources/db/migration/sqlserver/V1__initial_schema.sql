-- V1: Esquema base inicial de Despensa Isabel POS (SQL Server)

IF OBJECT_ID(N'dbo.Categories', N'U') IS NULL
CREATE TABLE dbo.Categories (
    Id INT IDENTITY(1,1) NOT NULL PRIMARY KEY,
    Name NVARCHAR(120) NOT NULL UNIQUE
);

IF OBJECT_ID(N'dbo.Products', N'U') IS NULL
BEGIN
    CREATE TABLE dbo.Products (
        Id INT IDENTITY(1,1) NOT NULL PRIMARY KEY,
        Barcode NVARCHAR(100) NOT NULL CONSTRAINT DF_Products_Barcode DEFAULT N'',
        InternalCode NVARCHAR(100) NOT NULL CONSTRAINT DF_Products_InternalCode DEFAULT N'',
        Name NVARCHAR(200) NOT NULL,
        SalePrice DECIMAL(18,2) NOT NULL CONSTRAINT CK_Products_SalePrice CHECK (SalePrice >= 0),
        CostPrice DECIMAL(18,2) NOT NULL CONSTRAINT DF_Products_CostPrice DEFAULT 0,
        Stock DECIMAL(18,3) NOT NULL CONSTRAINT DF_Products_Stock DEFAULT 0,
        CategoryId INT NOT NULL,
        UnitType NVARCHAR(30) NOT NULL CONSTRAINT DF_Products_UnitType DEFAULT N'Unidad',
        CONSTRAINT FK_Products_Categories FOREIGN KEY (CategoryId) REFERENCES dbo.Categories(Id)
    );
    CREATE INDEX IX_Products_Name ON dbo.Products(Name);
    CREATE INDEX IX_Products_Barcode ON dbo.Products(Barcode);
    CREATE INDEX IX_Products_InternalCode ON dbo.Products(InternalCode);
END;

IF OBJECT_ID(N'dbo.Clients', N'U') IS NULL
CREATE TABLE dbo.Clients (
    Id INT IDENTITY(1,1) NOT NULL PRIMARY KEY,
    Nombre NVARCHAR(150) NOT NULL,
    Telefono NVARCHAR(60) NOT NULL CONSTRAINT DF_Clients_Telefono DEFAULT N'',
    FechaRegistro DATETIME2 NOT NULL CONSTRAINT DF_Clients_FechaRegistro DEFAULT SYSDATETIME(),
    TotalCompras INT NOT NULL CONSTRAINT DF_Clients_TotalCompras DEFAULT 0,
    DeudaTotal DECIMAL(18,2) NOT NULL CONSTRAINT DF_Clients_DeudaTotal DEFAULT 0
);

IF OBJECT_ID(N'dbo.Ventas', N'U') IS NULL
BEGIN
    CREATE TABLE dbo.Ventas (
        Id NVARCHAR(36) NOT NULL PRIMARY KEY,
        Fecha DATETIME2 NOT NULL CONSTRAINT DF_Ventas_Fecha DEFAULT SYSDATETIME(),
        Usuario NVARCHAR(100) NOT NULL CONSTRAINT DF_Ventas_Usuario DEFAULT N'Isabel',
        Cliente NVARCHAR(150) NOT NULL CONSTRAINT DF_Ventas_Cliente DEFAULT N'Consumidor Final',
        MetodoPago NVARCHAR(60) NOT NULL CONSTRAINT DF_Ventas_MetodoPago DEFAULT N'Efectivo',
        Total DECIMAL(18,2) NOT NULL CONSTRAINT CK_Ventas_Total CHECK (Total >= 0),
        Factura BIT NOT NULL CONSTRAINT DF_Ventas_Factura DEFAULT 0,
        Estado NVARCHAR(30) NOT NULL CONSTRAINT DF_Ventas_Estado DEFAULT N'Completada',
        InvoiceNumber NVARCHAR(30) NOT NULL CONSTRAINT DF_Ventas_InvoiceNumber DEFAULT N'',
        ClientId INT NULL,
        CONSTRAINT FK_Ventas_Clients FOREIGN KEY (ClientId) REFERENCES dbo.Clients(Id)
    );
    CREATE INDEX IX_Ventas_Fecha ON dbo.Ventas(Fecha DESC);
    CREATE INDEX IX_Ventas_Estado ON dbo.Ventas(Estado);
    CREATE INDEX IX_Ventas_ClientId ON dbo.Ventas(ClientId);
END;

IF OBJECT_ID(N'dbo.VentasDetalle', N'U') IS NULL
BEGIN
    CREATE TABLE dbo.VentasDetalle (
        Id INT IDENTITY(1,1) NOT NULL PRIMARY KEY,
        VentaId NVARCHAR(36) NOT NULL,
        ProductoId INT NULL,
        ProductoNombre NVARCHAR(200) NOT NULL,
        Cantidad DECIMAL(18,3) NOT NULL CONSTRAINT CK_VentasDetalle_Cantidad CHECK (Cantidad > 0),
        PrecioUnitario DECIMAL(18,2) NOT NULL CONSTRAINT CK_VentasDetalle_Precio CHECK (PrecioUnitario >= 0),
        CostoUnitario DECIMAL(18,2) NOT NULL CONSTRAINT DF_VentasDetalle_Costo DEFAULT 0,
        Subtotal DECIMAL(18,2) NOT NULL CONSTRAINT CK_VentasDetalle_Subtotal CHECK (Subtotal >= 0),
        CONSTRAINT FK_VentasDetalle_Ventas FOREIGN KEY (VentaId) REFERENCES dbo.Ventas(Id)
    );
    CREATE INDEX IX_VentasDetalle_VentaId ON dbo.VentasDetalle(VentaId);
END;

IF OBJECT_ID(N'dbo.Compras', N'U') IS NULL
CREATE TABLE dbo.Compras (
    Id NVARCHAR(36) NOT NULL PRIMARY KEY,
    Fecha DATETIME2 NOT NULL CONSTRAINT DF_Compras_Fecha DEFAULT SYSDATETIME(),
    Total DECIMAL(18,2) NOT NULL CONSTRAINT CK_Compras_Total CHECK (Total >= 0)
);

IF OBJECT_ID(N'dbo.ComprasDetalle', N'U') IS NULL
BEGIN
    CREATE TABLE dbo.ComprasDetalle (
        Id INT IDENTITY(1,1) NOT NULL PRIMARY KEY,
        CompraId NVARCHAR(36) NOT NULL,
        ProductoNombre NVARCHAR(200) NOT NULL,
        Cantidad INT NOT NULL CONSTRAINT CK_ComprasDetalle_Cantidad CHECK (Cantidad > 0),
        CostoUnitario DECIMAL(18,2) NOT NULL CONSTRAINT CK_ComprasDetalle_Costo CHECK (CostoUnitario >= 0),
        Subtotal DECIMAL(18,2) NOT NULL CONSTRAINT CK_ComprasDetalle_Subtotal CHECK (Subtotal >= 0),
        CONSTRAINT FK_ComprasDetalle_Compras FOREIGN KEY (CompraId) REFERENCES dbo.Compras(Id)
    );
    CREATE INDEX IX_ComprasDetalle_CompraId ON dbo.ComprasDetalle(CompraId);
END;

IF OBJECT_ID(N'dbo.CajaDiaria', N'U') IS NULL
CREATE TABLE dbo.CajaDiaria (
    Fecha DATE NOT NULL PRIMARY KEY,
    MontoInicial DECIMAL(18,2) NOT NULL CONSTRAINT DF_CajaDiaria_Monto DEFAULT 0
);

IF NOT EXISTS (SELECT 1 FROM dbo.Categories WHERE Name = N'alfajores')
    INSERT INTO dbo.Categories (Name) VALUES (N'alfajores');

IF NOT EXISTS (SELECT 1 FROM dbo.Categories WHERE Name = N'botellas')
    INSERT INTO dbo.Categories (Name) VALUES (N'botellas');
