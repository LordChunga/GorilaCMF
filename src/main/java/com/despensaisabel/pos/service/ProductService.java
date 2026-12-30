package com.despensaisabel.pos.service;

import com.despensaisabel.pos.dao.ProductDao;
import com.despensaisabel.pos.model.Product;
import com.despensaisabel.pos.model.ProductImportResult;
import com.despensaisabel.pos.model.PromoItem;
import com.despensaisabel.pos.model.PromoPriceSummary;
import com.despensaisabel.pos.model.PromoPricingMode;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

public class ProductService {

    private final ProductDao productDao;
    private final XlsxProductImporter xlsxImporter;
    private final AuditService auditService;

    public ProductService(ProductDao productDao, XlsxProductImporter xlsxImporter, AuditService auditService) {
        this.productDao = productDao;
        this.xlsxImporter = xlsxImporter;
        this.auditService = auditService;
    }

    public List<Product> searchProducts(String searchText) {
        return productDao.search(searchText);
    }

    public List<Product> getNonPromoProducts(String searchText) {
        return productDao.findNonPromoProducts(searchText);
    }

    public List<PromoItem> getPromoItems(int promoProductId) {
        return productDao.findPromoItems(promoProductId);
    }

    public List<Product> getAlertProducts() {
        return productDao.search("").stream()
                .filter(Product::hasAlert)
                .toList();
    }

    public Optional<Product> findByCode(String code) {
        if (code == null || code.isBlank()) {
            return Optional.empty();
        }
        return productDao.findByCode(code.trim());
    }

    public void saveProduct(Product product) {
        if (product != null && product.isPromo()) {
            savePromo(product);
            return;
        }
        validateProduct(product);
        boolean isUpdate = product.getId() > 0;
        productDao.save(product);
        auditService.record(
                isUpdate ? "PRODUCTO_EDITADO" : "PRODUCTO_CREADO",
                "Products",
                product.getName() + " | Precio: $" + product.getSalePrice() + " | Stock: " + product.getStockDisplay());
    }

    public void savePromo(Product promo) {
        if (promo == null) {
            throw new ServiceException("Datos de promoción inválidos.");
        }
        promo.setPromo(true);
        promo.setUnitType("Unidad");
        if (promo.getName().isBlank()) {
            throw new ServiceException("El nombre de la promoción es obligatorio.");
        }
        if (promo.getCategoryId() <= 0) {
            throw new ServiceException("Seleccioná una categoría.");
        }
        if (promo.getPromoItems() == null || promo.getPromoItems().isEmpty()) {
            throw new ServiceException("Agregá al menos un producto a la promoción.");
        }
        for (PromoItem item : promo.getPromoItems()) {
            if (item.getComponentProductId() <= 0 || item.getQuantity().compareTo(BigDecimal.ZERO) <= 0) {
                throw new ServiceException("Todos los componentes deben tener una cantidad mayor a 0.");
            }
        }
        if (promo.getPromoPricingMode() == PromoPricingMode.DISCOUNT_PERCENT) {
            BigDecimal pct = promo.getPromoDiscountPercent();
            if (pct.compareTo(BigDecimal.ZERO) < 0 || pct.compareTo(new BigDecimal("99")) > 0) {
                throw new ServiceException("El porcentaje de descuento debe estar entre 0% y 99%.");
            }
        } else if (promo.getSalePrice().compareTo(BigDecimal.ZERO) < 0) {
            throw new ServiceException("El precio de venta no puede ser negativo.");
        }

        PromoPriceSummary summary = PromoPricingCalculator.calculate(
                promo.getPromoItems(),
                promo.getPromoPricingMode(),
                promo.getSalePrice(),
                promo.getPromoDiscountPercent(),
                promo.getPromoRoundingStep());
        promo.setCostPrice(summary.costTotal());
        promo.setSalePrice(summary.finalSalePrice());
        promo.setStock(summary.availableStock());

        boolean isUpdate = promo.getId() > 0;
        productDao.save(promo);
        String modeDesc = promo.getPromoPricingMode() == PromoPricingMode.DISCOUNT_PERCENT
                ? promo.getPromoDiscountPercent().stripTrailingZeros().toPlainString() + "% OFF auto"
                : "Precio fijo";
        auditService.record(
                isUpdate ? "PROMO_EDITADA" : "PROMO_CREADA",
                "Products",
                promo.getName() + " (" + modeDesc + ") | Venta: $" + promo.getSalePrice()
                        + " | Costo: $" + promo.getCostPrice() + " | Items: " + promo.getPromoItems().size());
    }

    public void deleteProduct(int productId) {
        if (productId <= 0) {
            throw new ServiceException("Seleccioná un producto válido para eliminar.");
        }
        productDao.deleteById(productId);
        auditService.record("PRODUCTO_ELIMINADO", "Products", "Producto ID #" + productId);
    }

    public void addStock(int productId, BigDecimal quantity) {
        if (productId <= 0) {
            throw new ServiceException("Producto inválido.");
        }
        if (quantity == null || quantity.compareTo(BigDecimal.ZERO) <= 0) {
            throw new ServiceException("La cantidad a sumar debe ser mayor a 0.");
        }
        productDao.addStock(productId, quantity);
        auditService.record("STOCK_AJUSTADO", "Products", "ID #" + productId + " +" + quantity);
    }

    public ProductImportResult importFromExcel(Path filePath) {
        XlsxParseResult parsed = xlsxImporter.readProducts(filePath);
        ProductImportResult dbResult = productDao.importProducts(parsed.rows());
        auditService.record("IMPORTACION_EXCEL", "Products",
                "Archivo: " + filePath.getFileName() + " | Importados: " + dbResult.importedProducts());
        return new ProductImportResult(
                dbResult.importedProducts(),
                dbResult.skippedProducts(),
                dbResult.createdCategories(),
                parsed.invalidRows());
    }

    public int countForBulkAdjust(Integer categoryId, Integer brandId) {
        return productDao.countForBulkAdjust(categoryId, brandId);
    }

    public int bulkAdjustPrices(
            Integer categoryId,
            String categoryLabel,
            Integer brandId,
            String brandLabel,
            BigDecimal percent,
            int roundingStep,
            String motivo) {
        if (percent == null || percent.compareTo(BigDecimal.ZERO) == 0) {
            throw new ServiceException("Ingresá un porcentaje distinto de 0.");
        }
        if (percent.compareTo(new BigDecimal("-95")) < 0 || percent.compareTo(new BigDecimal("500")) > 0) {
            throw new ServiceException("El porcentaje debe estar entre -95% y +500%.");
        }
        int updated = productDao.bulkAdjustPrices(categoryId, brandId, percent, roundingStep, motivo);
        auditService.record("AJUSTE_MASIVO_PRECIOS", "Products",
                "Categoría: " + categoryLabel + " | Marca: " + brandLabel + " | " + percent + "% | Redondeo: $" + roundingStep
                        + " | Afectados: " + updated + (motivo != null && !motivo.isBlank() ? " | " + motivo : ""));
        return updated;
    }

    private void validateProduct(Product product) {
        if (product == null) {
            throw new ServiceException("Datos de producto inválidos.");
        }
        if (product.getBarcode().isBlank()) {
            throw new ServiceException("El código de barras es obligatorio.");
        }
        if (product.getName().isBlank()) {
            throw new ServiceException("El nombre del producto es obligatorio.");
        }
        if (product.getSalePrice().compareTo(BigDecimal.ZERO) < 0) {
            throw new ServiceException("El precio de venta no puede ser negativo.");
        }
        if (product.getCostPrice().compareTo(BigDecimal.ZERO) < 0) {
            throw new ServiceException("El costo no puede ser negativo.");
        }
        if (product.getMinStock().compareTo(BigDecimal.ZERO) < 0) {
            throw new ServiceException("El stock mínimo no puede ser negativo.");
        }
        if (product.getCategoryId() <= 0) {
            throw new ServiceException("Seleccioná una categoría.");
        }
    }
}
