package com.despensaisabel.pos.service.arca;

import com.despensaisabel.pos.model.ArcaCondicionIvaEmisor;
import com.despensaisabel.pos.model.ArcaCondicionIvaReceptor;
import com.despensaisabel.pos.model.ArcaConfig;
import com.despensaisabel.pos.model.ArcaCsrBundle;
import com.despensaisabel.pos.model.Venta;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.Base64;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ArcaServicesTest {

    @Test
    void validatesAndFormatsArgentineCuits() {
        assertTrue(CuitValidator.isValid("20-11111111-2"));
        assertTrue(CuitValidator.isValid("30710316097"));
        assertFalse(CuitValidator.isValid("20-11111111-9"));
        assertFalse(CuitValidator.isValid("12345"));
        assertEquals("30-71031609-7", CuitValidator.format("30710316097"));
    }

    @Test
    void generatesKeyAndCsrWithBouncyCastle(@TempDir Path tempDir) throws Exception {
        ArcaCryptoService crypto = new ArcaCryptoService();
        ArcaCsrBundle bundle = crypto.generateKeyAndCsr("20-11111111-2", "GorillaCMF Test", "gorillacmf", tempDir);

        assertTrue(Files.exists(bundle.privateKeyPath()));
        assertTrue(Files.exists(bundle.csrPath()));

        String csrPem = Files.readString(bundle.csrPath(), StandardCharsets.UTF_8);
        assertTrue(csrPem.contains("BEGIN CERTIFICATE REQUEST"));
    }

    @Test
    void buildsOfficialArcaQrUrlWithBase64Json() {
        ArcaConfig cfg = new ArcaConfig();
        cfg.setCuitEmisor("20-11111111-2");

        Venta venta = new Venta();
        venta.setFecha(LocalDateTime.of(2026, 12, 9, 10, 30));
        venta.setPtoVta(2);
        venta.setCbteTipo(11);
        venta.setCbteNro(42);
        venta.setTotal(new BigDecimal("3500.00"));
        venta.setDocTipoReceptor(99);
        venta.setDocNroReceptor("0");
        venta.setCae("74123456789012");

        ArcaQrService qrService = new ArcaQrService();
        String url = qrService.buildQrUrl(cfg, venta);
        assertTrue(url.startsWith("https://www.arca.gob.ar/fe/qr/?p="));

        String base64 = url.substring("https://www.arca.gob.ar/fe/qr/?p=".length());
        String json = new String(Base64.getDecoder().decode(base64), StandardCharsets.UTF_8);
        assertTrue(json.contains("\"ver\":1"));
        assertTrue(json.contains("\"cuit\":20111111112"));
        assertTrue(json.contains("\"ptoVta\":2"));
        assertTrue(json.contains("\"tipoCmp\":11"));
        assertTrue(json.contains("\"nroCmp\":42"));
        assertTrue(json.contains("\"importe\":3500.00"));
        assertTrue(json.contains("\"codAut\":74123456789012"));
    }

    @Test
    void resolvesInvoiceAndCreditNoteTypesByIvaCondition() {
        ArcaBillingService billing = new ArcaBillingService(null, null, null, null, null, null, null, null, null);

        ArcaConfig mono = new ArcaConfig();
        mono.setCondicionIvaEmisor(ArcaCondicionIvaEmisor.MONOTRIBUTISTA);
        assertEquals(ArcaBillingService.CBTE_FACTURA_C,
                billing.resolveComprobanteTipo(mono, ArcaCondicionIvaReceptor.CONSUMIDOR_FINAL.getArcaId()));
        assertEquals(ArcaBillingService.CBTE_FACTURA_C,
                billing.resolveComprobanteTipo(mono, ArcaCondicionIvaReceptor.RESPONSABLE_INSCRIPTO.getArcaId()));

        ArcaConfig ri = new ArcaConfig();
        ri.setCondicionIvaEmisor(ArcaCondicionIvaEmisor.RESPONSABLE_INSCRIPTO);
        assertEquals(ArcaBillingService.CBTE_FACTURA_A,
                billing.resolveComprobanteTipo(ri, ArcaCondicionIvaReceptor.RESPONSABLE_INSCRIPTO.getArcaId()));
        assertEquals(ArcaBillingService.CBTE_FACTURA_A,
                billing.resolveComprobanteTipo(ri, ArcaCondicionIvaReceptor.MONOTRIBUTISTA.getArcaId()));
        assertEquals(ArcaBillingService.CBTE_FACTURA_B,
                billing.resolveComprobanteTipo(ri, ArcaCondicionIvaReceptor.CONSUMIDOR_FINAL.getArcaId()));

        assertEquals(ArcaBillingService.CBTE_NC_A, billing.resolveNotaCreditoTipo(ArcaBillingService.CBTE_FACTURA_A));
        assertEquals(ArcaBillingService.CBTE_NC_B, billing.resolveNotaCreditoTipo(ArcaBillingService.CBTE_FACTURA_B));
        assertEquals(ArcaBillingService.CBTE_NC_C, billing.resolveNotaCreditoTipo(ArcaBillingService.CBTE_FACTURA_C));
    }

    @Test
    void appliesSqliteFlywayMigrationsCleanlyWithZeroDefaultCategories(@TempDir Path tempDir) throws Exception {
        Path dbFile = tempDir.resolve("test_arca.db");
        String url = "jdbc:sqlite:" + dbFile.toAbsolutePath();
        Flyway flyway = Flyway.configure()
                .dataSource(url, null, null)
                .locations("classpath:db/migration/sqlite")
                .load();
        var result = flyway.migrate();
        assertEquals(3, result.migrationsExecuted);

        try (var conn = java.sql.DriverManager.getConnection(url);
             var stmt = conn.createStatement()) {
            try (var rs = stmt.executeQuery("SELECT COUNT(*) FROM Categories;")) {
                assertTrue(rs.next());
                assertEquals(0, rs.getInt(1));
            }
            try (var rs = stmt.executeQuery("SELECT COUNT(*) FROM Brands;")) {
                assertTrue(rs.next());
                assertEquals(0, rs.getInt(1));
            }
        }
    }
}
