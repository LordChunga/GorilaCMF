package com.despensaisabel.pos.service;

import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class XlsxProductImporterTest {

    @Test
    void readsSampleProductosXlsxIfPresent() {
        Path sample = Path.of("c:\\Users\\Ale\\Desktop\\appNegocio\\appPuntoVenta\\productos.xlsx");
        if (!Files.exists(sample)) {
            return;
        }
        XlsxProductImporter importer = new XlsxProductImporter();
        XlsxParseResult result = importer.readProducts(sample);
        assertFalse(result.rows().isEmpty(), "Debería leer productos desde productos.xlsx");
        assertTrue(result.rows().get(0).id() > 0);
    }
}
