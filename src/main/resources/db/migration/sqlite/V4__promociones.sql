-- V4: Promociones / Combos compuestos por productos (precio fijo o % OFF automático + costo y stock dinámicos)

ALTER TABLE Products ADD COLUMN IsPromo INTEGER NOT NULL DEFAULT 0;
ALTER TABLE Products ADD COLUMN PromoPricingMode TEXT NOT NULL DEFAULT 'FIXED';
ALTER TABLE Products ADD COLUMN PromoDiscountPercent REAL NOT NULL DEFAULT 0;
ALTER TABLE Products ADD COLUMN PromoRoundingStep INTEGER NOT NULL DEFAULT 10;

CREATE TABLE IF NOT EXISTS ProductPromoItems (
    Id INTEGER PRIMARY KEY AUTOINCREMENT,
    PromoProductId INTEGER NOT NULL,
    ComponentProductId INTEGER NOT NULL,
    Quantity REAL NOT NULL CHECK (Quantity > 0),
    FOREIGN KEY (PromoProductId) REFERENCES Products(Id) ON DELETE CASCADE,
    FOREIGN KEY (ComponentProductId) REFERENCES Products(Id),
    UNIQUE (PromoProductId, ComponentProductId)
);
CREATE INDEX IF NOT EXISTS IX_ProductPromoItems_Promo ON ProductPromoItems(PromoProductId);
CREATE INDEX IF NOT EXISTS IX_ProductPromoItems_Component ON ProductPromoItems(ComponentProductId);

CREATE TABLE IF NOT EXISTS VentasPromoComponentes (
    Id INTEGER PRIMARY KEY AUTOINCREMENT,
    VentaId TEXT NOT NULL,
    PromoProductId INTEGER NOT NULL,
    ComponentProductId INTEGER NOT NULL,
    QuantityDeducted REAL NOT NULL CHECK (QuantityDeducted > 0),
    FOREIGN KEY (VentaId) REFERENCES Ventas(Id),
    FOREIGN KEY (ComponentProductId) REFERENCES Products(Id)
);
CREATE INDEX IF NOT EXISTS IX_VentasPromoComp_VentaId ON VentasPromoComponentes(VentaId);
