package com.despensaisabel.pos.service;

import com.despensaisabel.pos.dao.ProductDao;
import com.despensaisabel.pos.model.Product;
import com.despensaisabel.pos.model.ProductImportResult;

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

    public String getNextInternalCode() {
        return productDao.getNextInternalCode();
    }

    public void saveProduct(Product product) {
        if (product != null && product.getId() == 0 && product.getInternalCode().isBlank()) {
            product.setInternalCode(productDao.getNextInternalCode());
        }
        validateProduct(product);
        boolean isUpdate = product.getId() > 0;
        productDao.save(product);
        auditService.record(
                isUpdate ? "PRODUCTO_EDITADO" : "PRODUCTO_CREADO",
                "Products",
                product.getName() + " | Precio: $" + product.getSalePrice() + " | Stock: " + product.getStockDisplay());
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
        if (product.getInternalCode().isBlank()) {
            throw new ServiceException("El código interno es obligatorio.");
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
