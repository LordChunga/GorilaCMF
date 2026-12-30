package com.despensaisabel.pos.dao;

import com.despensaisabel.pos.model.Product;
import com.despensaisabel.pos.model.ProductImportResult;
import com.despensaisabel.pos.model.ProductImportRow;
import com.despensaisabel.pos.model.PromoItem;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

public interface ProductDao {

    List<Product> search(String searchText);

    List<Product> findNonPromoProducts(String searchText);

    List<PromoItem> findPromoItems(int promoProductId);

    Optional<Product> findByCode(String code);

    void save(Product product);

    void deleteById(int productId);

    void addStock(int productId, BigDecimal quantity);

    ProductImportResult importProducts(List<ProductImportRow> rows);

    int countForBulkAdjust(Integer categoryId, Integer brandId);

    int bulkAdjustPrices(Integer categoryId, Integer brandId, BigDecimal percent, int roundingStep, String motivo);
}
