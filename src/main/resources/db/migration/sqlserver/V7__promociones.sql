-- V7: Promociones / Combos compuestos por productos (precio fijo o % OFF automático + costo y stock dinámicos)

IF COL_LENGTH('dbo.Products', 'IsPromo') IS NULL
    ALTER TABLE dbo.Products ADD IsPromo BIT NOT NULL DEFAULT 0;
IF COL_LENGTH('dbo.Products', 'PromoPricingMode') IS NULL
    ALTER TABLE dbo.Products ADD PromoPricingMode NVARCHAR(20) NOT NULL DEFAULT N'FIXED';
IF COL_LENGTH('dbo.Products', 'PromoDiscountPercent') IS NULL
    ALTER TABLE dbo.Products ADD PromoDiscountPercent DECIMAL(6, 2) NOT NULL DEFAULT 0;
IF COL_LENGTH('dbo.Products', 'PromoRoundingStep') IS NULL
    ALTER TABLE dbo.Products ADD PromoRoundingStep INT NOT NULL DEFAULT 10;

IF OBJECT_ID('dbo.ProductPromoItems', 'U') IS NULL
BEGIN
    CREATE TABLE dbo.ProductPromoItems (
        Id INT IDENTITY(1,1) PRIMARY KEY,
        PromoProductId INT NOT NULL,
        ComponentProductId INT NOT NULL,
        Quantity DECIMAL(18, 3) NOT NULL CHECK (Quantity > 0),
        CONSTRAINT FK_PromoItems_Promo FOREIGN KEY (PromoProductId) REFERENCES dbo.Products(Id) ON DELETE CASCADE,
        CONSTRAINT FK_PromoItems_Component FOREIGN KEY (ComponentProductId) REFERENCES dbo.Products(Id),
        CONSTRAINT UQ_PromoItems_Pair UNIQUE (PromoProductId, ComponentProductId)
    );
    CREATE INDEX IX_ProductPromoItems_Promo ON dbo.ProductPromoItems(PromoProductId);
    CREATE INDEX IX_ProductPromoItems_Component ON dbo.ProductPromoItems(ComponentProductId);
END;

IF OBJECT_ID('dbo.VentasPromoComponentes', 'U') IS NULL
BEGIN
    CREATE TABLE dbo.VentasPromoComponentes (
        Id INT IDENTITY(1,1) PRIMARY KEY,
        VentaId NVARCHAR(50) NOT NULL,
        PromoProductId INT NOT NULL,
        ComponentProductId INT NOT NULL,
        QuantityDeducted DECIMAL(18, 3) NOT NULL CHECK (QuantityDeducted > 0),
        CONSTRAINT FK_VentasPromoComp_Venta FOREIGN KEY (VentaId) REFERENCES dbo.Ventas(Id),
        CONSTRAINT FK_VentasPromoComp_Comp FOREIGN KEY (ComponentProductId) REFERENCES dbo.Products(Id)
    );
    CREATE INDEX IX_VentasPromoComp_VentaId ON dbo.VentasPromoComponentes(VentaId);
END;
