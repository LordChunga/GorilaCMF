-- V3: Tabla de Marcas (Brands), relación en Products y limpieza de categorías de ejemplo sin usar

CREATE TABLE IF NOT EXISTS Brands (
    Id INTEGER PRIMARY KEY AUTOINCREMENT,
    Name TEXT NOT NULL UNIQUE COLLATE NOCASE
);

ALTER TABLE Products ADD COLUMN BrandId INTEGER NULL REFERENCES Brands(Id);
CREATE INDEX IF NOT EXISTS IX_Products_BrandId ON Products(BrandId);

-- Eliminar categorías de ejemplo heredadas solo si no tienen ningún producto asociado
DELETE FROM Categories
WHERE LOWER(Name) IN ('alfajores', 'botellas')
  AND Id NOT IN (SELECT DISTINCT CategoryId FROM Products WHERE CategoryId IS NOT NULL);
