-- V4: Configuración de intereses / recargos automáticos por método de pago

IF OBJECT_ID(N'dbo.PaymentMethodConfig', N'U') IS NULL
BEGIN
    CREATE TABLE dbo.PaymentMethodConfig (
        MetodoPago NVARCHAR(60) NOT NULL PRIMARY KEY,
        RecargoPorcentaje DECIMAL(6,2) NOT NULL CONSTRAINT DF_PMConfig_Recargo DEFAULT 0
    );
END;

IF NOT EXISTS (SELECT 1 FROM dbo.PaymentMethodConfig WHERE MetodoPago = N'Efectivo')
    INSERT INTO dbo.PaymentMethodConfig (MetodoPago, RecargoPorcentaje) VALUES (N'Efectivo', 0);

IF NOT EXISTS (SELECT 1 FROM dbo.PaymentMethodConfig WHERE MetodoPago = N'Débito')
    INSERT INTO dbo.PaymentMethodConfig (MetodoPago, RecargoPorcentaje) VALUES (N'Débito', 0);

IF NOT EXISTS (SELECT 1 FROM dbo.PaymentMethodConfig WHERE MetodoPago = N'Crédito')
    INSERT INTO dbo.PaymentMethodConfig (MetodoPago, RecargoPorcentaje) VALUES (N'Crédito', 0);

IF NOT EXISTS (SELECT 1 FROM dbo.PaymentMethodConfig WHERE MetodoPago = N'Transferencia')
    INSERT INTO dbo.PaymentMethodConfig (MetodoPago, RecargoPorcentaje) VALUES (N'Transferencia', 0);

IF NOT EXISTS (SELECT 1 FROM dbo.PaymentMethodConfig WHERE MetodoPago = N'QR / Billetera digital')
    INSERT INTO dbo.PaymentMethodConfig (MetodoPago, RecargoPorcentaje) VALUES (N'QR / Billetera digital', 0);

IF NOT EXISTS (SELECT 1 FROM dbo.PaymentMethodConfig WHERE MetodoPago = N'Cuenta Corriente')
    INSERT INTO dbo.PaymentMethodConfig (MetodoPago, RecargoPorcentaje) VALUES (N'Cuenta Corriente', 0);
