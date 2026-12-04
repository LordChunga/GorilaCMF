-- V3: Método de pago en Compras y ProductoId en ComprasDetalle para sugerencias por proveedor

IF COL_LENGTH(N'dbo.Compras', N'MetodoPago') IS NULL
    ALTER TABLE dbo.Compras ADD MetodoPago NVARCHAR(60) NOT NULL CONSTRAINT DF_Compras_MetodoPago DEFAULT N'Efectivo';

IF COL_LENGTH(N'dbo.ComprasDetalle', N'ProductoId') IS NULL
    ALTER TABLE dbo.ComprasDetalle ADD ProductoId INT NULL;
