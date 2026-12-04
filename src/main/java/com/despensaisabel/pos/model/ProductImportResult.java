package com.despensaisabel.pos.model;

public record ProductImportResult(
        int importedProducts,
        int skippedProducts,
        int createdCategories,
        int invalidRows) {
}
