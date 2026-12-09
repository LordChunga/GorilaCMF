-- V5: Facturación Electrónica ARCA (WSAA, WSFEv1, Padrón A5 y Cola de Contingencia Offline)

IF OBJECT_ID('dbo.ArcaConfig', 'U') IS NULL
BEGIN
    CREATE TABLE dbo.ArcaConfig (
        Id INT PRIMARY KEY CHECK (Id = 1),
        Habilitado BIT NOT NULL DEFAULT 0,
        Ambiente NVARCHAR(30) NOT NULL DEFAULT N'HOMOLOGACION',
        CuitEmisor NVARCHAR(20) NOT NULL DEFAULT N'',
        RazonSocial NVARCHAR(200) NOT NULL DEFAULT N'',
        DomicilioComercial NVARCHAR(250) NOT NULL DEFAULT N'',
        CondicionIvaEmisor NVARCHAR(40) NOT NULL DEFAULT N'MONOTRIBUTISTA',
        PuntoVenta INT NOT NULL DEFAULT 1,
        CertificadoPath NVARCHAR(500) NOT NULL DEFAULT N'',
        ClavePrivadaPath NVARCHAR(500) NOT NULL DEFAULT N'',
        CertificadoPassword NVARCHAR(250) NOT NULL DEFAULT N'',
        TopeConsumidorFinal DECIMAL(18, 2) NOT NULL DEFAULT 10000000,
        FacturarPorDefecto BIT NOT NULL DEFAULT 1,
        AlicuotaIvaDefault DECIMAL(6, 2) NOT NULL DEFAULT 21
    );
    INSERT INTO dbo.ArcaConfig (Id) VALUES (1);
END;

IF OBJECT_ID('dbo.ArcaTokenCache', 'U') IS NULL
BEGIN
    CREATE TABLE dbo.ArcaTokenCache (
        ServiceName NVARCHAR(60) NOT NULL,
        Ambiente NVARCHAR(30) NOT NULL,
        Token NVARCHAR(MAX) NOT NULL,
        Sign NVARCHAR(MAX) NOT NULL,
        GenerationTime NVARCHAR(60) NOT NULL,
        ExpirationTime NVARCHAR(60) NOT NULL,
        CONSTRAINT PK_ArcaTokenCache PRIMARY KEY (ServiceName, Ambiente)
    );
END;

IF OBJECT_ID('dbo.FacturaColaPendiente', 'U') IS NULL
BEGIN
    CREATE TABLE dbo.FacturaColaPendiente (
        Id INT IDENTITY(1,1) PRIMARY KEY,
        VentaId NVARCHAR(50) NOT NULL UNIQUE,
        CuitReceptor NVARCHAR(20) NOT NULL DEFAULT N'0',
        DocTipoReceptor INT NOT NULL DEFAULT 99,
        CondicionIvaReceptorId INT NOT NULL DEFAULT 5,
        ClienteNombre NVARCHAR(200) NOT NULL DEFAULT N'Consumidor Final',
        ImporteTotal DECIMAL(18, 2) NOT NULL DEFAULT 0,
        Intentos INT NOT NULL DEFAULT 0,
        UltimoError NVARCHAR(500) NOT NULL DEFAULT N'',
        Estado NVARCHAR(30) NOT NULL DEFAULT N'PENDIENTE',
        FechaCreacion DATETIME2 NOT NULL DEFAULT SYSDATETIME(),
        UltimoIntento DATETIME2 NULL,
        CONSTRAINT FK_FacturaCola_Ventas FOREIGN KEY (VentaId) REFERENCES dbo.Ventas(Id)
    );
    CREATE INDEX IX_FacturaCola_Estado ON dbo.FacturaColaPendiente(Estado);
END;

IF COL_LENGTH('dbo.Clients', 'Cuit') IS NULL
    ALTER TABLE dbo.Clients ADD Cuit NVARCHAR(20) NOT NULL DEFAULT N'';
IF COL_LENGTH('dbo.Clients', 'CondicionIvaId') IS NULL
    ALTER TABLE dbo.Clients ADD CondicionIvaId INT NOT NULL DEFAULT 5;
IF COL_LENGTH('dbo.Clients', 'DomicilioFiscal') IS NULL
    ALTER TABLE dbo.Clients ADD DomicilioFiscal NVARCHAR(250) NOT NULL DEFAULT N'';

IF COL_LENGTH('dbo.Ventas', 'EstadoFiscal') IS NULL
    ALTER TABLE dbo.Ventas ADD EstadoFiscal NVARCHAR(30) NOT NULL DEFAULT N'NO_FISCAL';
IF COL_LENGTH('dbo.Ventas', 'CbteTipo') IS NULL
    ALTER TABLE dbo.Ventas ADD CbteTipo INT NOT NULL DEFAULT 0;
IF COL_LENGTH('dbo.Ventas', 'PtoVta') IS NULL
    ALTER TABLE dbo.Ventas ADD PtoVta INT NOT NULL DEFAULT 0;
IF COL_LENGTH('dbo.Ventas', 'CbteNro') IS NULL
    ALTER TABLE dbo.Ventas ADD CbteNro BIGINT NOT NULL DEFAULT 0;
IF COL_LENGTH('dbo.Ventas', 'Cae') IS NULL
    ALTER TABLE dbo.Ventas ADD Cae NVARCHAR(30) NOT NULL DEFAULT N'';
IF COL_LENGTH('dbo.Ventas', 'CaeVto') IS NULL
    ALTER TABLE dbo.Ventas ADD CaeVto NVARCHAR(20) NOT NULL DEFAULT N'';
IF COL_LENGTH('dbo.Ventas', 'DocTipoReceptor') IS NULL
    ALTER TABLE dbo.Ventas ADD DocTipoReceptor INT NOT NULL DEFAULT 99;
IF COL_LENGTH('dbo.Ventas', 'DocNroReceptor') IS NULL
    ALTER TABLE dbo.Ventas ADD DocNroReceptor NVARCHAR(20) NOT NULL DEFAULT N'0';
IF COL_LENGTH('dbo.Ventas', 'CondicionIvaReceptorId') IS NULL
    ALTER TABLE dbo.Ventas ADD CondicionIvaReceptorId INT NOT NULL DEFAULT 5;
IF COL_LENGTH('dbo.Ventas', 'NcTipo') IS NULL
    ALTER TABLE dbo.Ventas ADD NcTipo INT NOT NULL DEFAULT 0;
IF COL_LENGTH('dbo.Ventas', 'NcNro') IS NULL
    ALTER TABLE dbo.Ventas ADD NcNro BIGINT NOT NULL DEFAULT 0;
IF COL_LENGTH('dbo.Ventas', 'NcCae') IS NULL
    ALTER TABLE dbo.Ventas ADD NcCae NVARCHAR(30) NOT NULL DEFAULT N'';
IF COL_LENGTH('dbo.Ventas', 'NcCaeVto') IS NULL
    ALTER TABLE dbo.Ventas ADD NcCaeVto NVARCHAR(20) NOT NULL DEFAULT N'';
IF COL_LENGTH('dbo.Ventas', 'ArcaError') IS NULL
    ALTER TABLE dbo.Ventas ADD ArcaError NVARCHAR(500) NOT NULL DEFAULT N'';
