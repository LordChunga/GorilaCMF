-- V6: Tabla de Marcas (Brands), relación en Products y limpieza de categorías de ejemplo sin usar

IF OBJECT_ID('dbo.Brands', 'U') IS NULL
BEGIN
    CREATE TABLE dbo.Brands (
        Id INT IDENTITY(1,1) PRIMARY KEY,
        Name NVARCHAR(120) NOT NULL UNIQUE
    );
END;

IF COL_LENGTH('dbo.Products', 'BrandId') IS NULL
BEGIN
    ALTER TABLE dbo.Products ADD BrandId INT NULL;
    ALTER TABLE dbo.Products ADD CONSTRAINT FK_Products_Brands FOREIGN KEY (BrandId) REFERENCES dbo.Brands(Id);
    CREATE INDEX IX_Products_BrandId ON dbo.Products(BrandId);
END;

DELETE FROM dbo.Categories
WHERE LOWER(Name) IN (N'alfajores', N'botellas')
  AND Id NOT IN (SELECT DISTINCT CategoryId FROM dbo.Products WHERE CategoryId IS NOT NULL);
