package com.despensaisabel.pos.ui;

import com.despensaisabel.pos.config.DatabaseConfig;
import com.despensaisabel.pos.config.SchemaInitializer;
import com.despensaisabel.pos.dao.ArcaDao;
import com.despensaisabel.pos.dao.AuditDao;
import com.despensaisabel.pos.dao.BackupDao;
import com.despensaisabel.pos.dao.BrandDao;
import com.despensaisabel.pos.dao.CajaDiariaDao;
import com.despensaisabel.pos.dao.CategoryDao;
import com.despensaisabel.pos.dao.ClientDao;
import com.despensaisabel.pos.dao.CompraDao;
import com.despensaisabel.pos.dao.MetricasDao;
import com.despensaisabel.pos.dao.PaymentConfigDao;
import com.despensaisabel.pos.dao.ProductDao;
import com.despensaisabel.pos.dao.ProveedorDao;
import com.despensaisabel.pos.dao.VentaDao;
import com.despensaisabel.pos.dao.sqlite.SqliteArcaDao;
import com.despensaisabel.pos.dao.sqlite.SqliteAuditDao;
import com.despensaisabel.pos.dao.sqlite.SqliteBackupDao;
import com.despensaisabel.pos.dao.sqlite.SqliteBrandDao;
import com.despensaisabel.pos.dao.sqlite.SqliteCajaDiariaDao;
import com.despensaisabel.pos.dao.sqlite.SqliteCategoryDao;
import com.despensaisabel.pos.dao.sqlite.SqliteClientDao;
import com.despensaisabel.pos.dao.sqlite.SqliteCompraDao;
import com.despensaisabel.pos.dao.sqlite.SqliteMetricasDao;
import com.despensaisabel.pos.dao.sqlite.SqlitePaymentConfigDao;
import com.despensaisabel.pos.dao.sqlite.SqliteProductDao;
import com.despensaisabel.pos.dao.sqlite.SqliteProveedorDao;
import com.despensaisabel.pos.dao.sqlite.SqliteVentaDao;
import com.despensaisabel.pos.dao.sqlserver.SqlServerArcaDao;
import com.despensaisabel.pos.dao.sqlserver.SqlServerAuditDao;
import com.despensaisabel.pos.dao.sqlserver.SqlServerBackupDao;
import com.despensaisabel.pos.dao.sqlserver.SqlServerBrandDao;
import com.despensaisabel.pos.dao.sqlserver.SqlServerCajaDiariaDao;
import com.despensaisabel.pos.dao.sqlserver.SqlServerCategoryDao;
import com.despensaisabel.pos.dao.sqlserver.SqlServerClientDao;
import com.despensaisabel.pos.dao.sqlserver.SqlServerCompraDao;
import com.despensaisabel.pos.dao.sqlserver.SqlServerMetricasDao;
import com.despensaisabel.pos.dao.sqlserver.SqlServerPaymentConfigDao;
import com.despensaisabel.pos.dao.sqlserver.SqlServerProductDao;
import com.despensaisabel.pos.dao.sqlserver.SqlServerProveedorDao;
import com.despensaisabel.pos.dao.sqlserver.SqlServerVentaDao;
import com.despensaisabel.pos.service.AuditService;
import com.despensaisabel.pos.service.BackupService;
import com.despensaisabel.pos.service.BrandService;
import com.despensaisabel.pos.service.CajaDiariaService;
import com.despensaisabel.pos.service.CategoryService;
import com.despensaisabel.pos.service.ClientService;
import com.despensaisabel.pos.service.CompraService;
import com.despensaisabel.pos.service.CsvExportService;
import com.despensaisabel.pos.service.MetricasService;
import com.despensaisabel.pos.service.PaymentConfigService;
import com.despensaisabel.pos.service.ProductService;
import com.despensaisabel.pos.service.ProveedorService;
import com.despensaisabel.pos.service.TicketService;
import com.despensaisabel.pos.service.UpdateCheckService;
import com.despensaisabel.pos.service.VentaService;
import com.despensaisabel.pos.service.XlsxProductImporter;
import com.despensaisabel.pos.service.arca.ArcaAuthService;
import com.despensaisabel.pos.service.arca.ArcaBillingService;
import com.despensaisabel.pos.service.arca.ArcaCryptoService;
import com.despensaisabel.pos.service.arca.ArcaPadronService;
import com.despensaisabel.pos.service.arca.ArcaQrService;
import com.despensaisabel.pos.service.arca.ArcaRetryScheduler;
import com.despensaisabel.pos.service.arca.ArcaSoapClient;
import com.despensaisabel.pos.service.arca.ArcaWsfeService;

public class AppServices {

    private final DatabaseConfig databaseConfig;
    private final SchemaInitializer schemaInitializer;
    private final AuditService auditService;
    private final CategoryService categoryService;
    private final BrandService brandService;
    private final ProductService productService;
    private final ClientService clientService;
    private final VentaService ventaService;
    private final CompraService compraService;
    private final ProveedorService proveedorService;
    private final CajaDiariaService cajaDiariaService;
    private final MetricasService metricasService;
    private final PaymentConfigService paymentConfigService;
    private final TicketService ticketService;
    private final CsvExportService csvExportService;
    private final BackupService backupService;
    private final UpdateCheckService updateCheckService;
    private final ArcaBillingService arcaBillingService;
    private final ArcaRetryScheduler arcaRetryScheduler;

    public AppServices() {
        this.databaseConfig = new DatabaseConfig();
        this.schemaInitializer = new SchemaInitializer(databaseConfig);

        boolean sqlite = databaseConfig.isSqlite();
        AuditDao auditDao = sqlite ? new SqliteAuditDao(databaseConfig) : new SqlServerAuditDao(databaseConfig);
        CategoryDao categoryDao = sqlite ? new SqliteCategoryDao(databaseConfig) : new SqlServerCategoryDao(databaseConfig);
        BrandDao brandDao = sqlite ? new SqliteBrandDao(databaseConfig) : new SqlServerBrandDao(databaseConfig);
        ProductDao productDao = sqlite ? new SqliteProductDao(databaseConfig) : new SqlServerProductDao(databaseConfig);
        ClientDao clientDao = sqlite ? new SqliteClientDao(databaseConfig) : new SqlServerClientDao(databaseConfig);
        VentaDao ventaDao = sqlite ? new SqliteVentaDao(databaseConfig) : new SqlServerVentaDao(databaseConfig);
        CompraDao compraDao = sqlite ? new SqliteCompraDao(databaseConfig) : new SqlServerCompraDao(databaseConfig);
        ProveedorDao proveedorDao = sqlite ? new SqliteProveedorDao(databaseConfig) : new SqlServerProveedorDao(databaseConfig);
        CajaDiariaDao cajaDiariaDao = sqlite ? new SqliteCajaDiariaDao(databaseConfig) : new SqlServerCajaDiariaDao(databaseConfig);
        MetricasDao metricasDao = sqlite ? new SqliteMetricasDao(databaseConfig) : new SqlServerMetricasDao(databaseConfig);
        PaymentConfigDao paymentConfigDao = sqlite ? new SqlitePaymentConfigDao(databaseConfig) : new SqlServerPaymentConfigDao(databaseConfig);
        BackupDao backupDao = sqlite ? new SqliteBackupDao(databaseConfig) : new SqlServerBackupDao(databaseConfig);
        ArcaDao arcaDao = sqlite ? new SqliteArcaDao(databaseConfig) : new SqlServerArcaDao(databaseConfig);

        this.auditService = new AuditService(auditDao);
        this.categoryService = new CategoryService(categoryDao);
        this.brandService = new BrandService(brandDao);
        this.productService = new ProductService(productDao, new XlsxProductImporter(), auditService);
        this.clientService = new ClientService(clientDao, ventaDao, auditService);
        ArcaCryptoService arcaCryptoService = new ArcaCryptoService();
        ArcaSoapClient arcaSoapClient = new ArcaSoapClient();
        ArcaAuthService arcaAuthService = new ArcaAuthService(arcaDao, arcaCryptoService, arcaSoapClient);
        ArcaWsfeService arcaWsfeService = new ArcaWsfeService(arcaSoapClient);
        ArcaPadronService arcaPadronService = new ArcaPadronService(arcaAuthService, arcaSoapClient);
        ArcaQrService arcaQrService = new ArcaQrService();
        this.arcaBillingService = new ArcaBillingService(
                arcaDao, ventaDao, clientDao, auditService,
                arcaCryptoService, arcaAuthService, arcaWsfeService, arcaPadronService, arcaQrService);
        this.arcaRetryScheduler = new ArcaRetryScheduler(arcaBillingService);
        this.ventaService = new VentaService(ventaDao, auditService, arcaBillingService);
        this.compraService = new CompraService(compraDao, auditService);
        this.proveedorService = new ProveedorService(proveedorDao);
        this.cajaDiariaService = new CajaDiariaService(cajaDiariaDao, auditService);
        this.metricasService = new MetricasService(metricasDao);
        this.paymentConfigService = new PaymentConfigService(paymentConfigDao, auditService);
        this.ticketService = new TicketService();
        this.csvExportService = new CsvExportService();
        this.backupService = new BackupService(backupDao, auditService, databaseConfig, schemaInitializer);
        this.updateCheckService = new UpdateCheckService(databaseConfig);
    }

    public DatabaseConfig getDatabaseConfig() {
        return databaseConfig;
    }

    public SchemaInitializer getSchemaInitializer() {
        return schemaInitializer;
    }

    public AuditService getAuditService() {
        return auditService;
    }

    public CategoryService getCategoryService() {
        return categoryService;
    }

    public BrandService getBrandService() {
        return brandService;
    }

    public ProductService getProductService() {
        return productService;
    }

    public ClientService getClientService() {
        return clientService;
    }

    public VentaService getVentaService() {
        return ventaService;
    }

    public CompraService getCompraService() {
        return compraService;
    }

    public ProveedorService getProveedorService() {
        return proveedorService;
    }

    public CajaDiariaService getCajaDiariaService() {
        return cajaDiariaService;
    }

    public MetricasService getMetricasService() {
        return metricasService;
    }

    public PaymentConfigService getPaymentConfigService() {
        return paymentConfigService;
    }

    public TicketService getTicketService() {
        return ticketService;
    }

    public CsvExportService getCsvExportService() {
        return csvExportService;
    }

    public BackupService getBackupService() {
        return backupService;
    }

    public UpdateCheckService getUpdateCheckService() {
        return updateCheckService;
    }

    public ArcaBillingService getArcaBillingService() {
        return arcaBillingService;
    }

    public ArcaRetryScheduler getArcaRetryScheduler() {
        return arcaRetryScheduler;
    }

    public void shutdown() {
        arcaRetryScheduler.shutdown();
        databaseConfig.close();
    }
}
