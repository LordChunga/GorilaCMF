package com.despensaisabel.pos.service.arca;

import com.despensaisabel.pos.config.AppPaths;
import com.despensaisabel.pos.dao.ArcaDao;
import com.despensaisabel.pos.dao.ClientDao;
import com.despensaisabel.pos.dao.VentaDao;
import com.despensaisabel.pos.model.ArcaCondicionIvaEmisor;
import com.despensaisabel.pos.model.ArcaCondicionIvaReceptor;
import com.despensaisabel.pos.model.ArcaConfig;
import com.despensaisabel.pos.model.ArcaConnectionTestResult;
import com.despensaisabel.pos.model.ArcaCsrBundle;
import com.despensaisabel.pos.model.ArcaFiscalOutcome;
import com.despensaisabel.pos.model.ArcaInvoiceRequest;
import com.despensaisabel.pos.model.ArcaInvoiceResult;
import com.despensaisabel.pos.model.ArcaPadronResult;
import com.despensaisabel.pos.model.ArcaPendingInvoice;
import com.despensaisabel.pos.model.ArcaToken;
import com.despensaisabel.pos.model.Client;
import com.despensaisabel.pos.model.Venta;
import com.despensaisabel.pos.service.AuditService;
import com.despensaisabel.pos.service.ServiceException;

import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;

public class ArcaBillingService {

    public static final int CBTE_FACTURA_A = 1;
    public static final int CBTE_NC_A = 3;
    public static final int CBTE_FACTURA_B = 6;
    public static final int CBTE_NC_B = 8;
    public static final int CBTE_FACTURA_C = 11;
    public static final int CBTE_NC_C = 13;

    public static final int DOC_TIPO_CUIT = 80;
    public static final int DOC_TIPO_DNI = 96;
    public static final int DOC_TIPO_CONSUMIDOR_FINAL = 99;

    private final ArcaDao arcaDao;
    private final VentaDao ventaDao;
    private final ClientDao clientDao;
    private final AuditService auditService;
    private final ArcaCryptoService cryptoService;
    private final ArcaAuthService authService;
    private final ArcaWsfeService wsfeService;
    private final ArcaPadronService padronService;
    private final ArcaQrService qrService;

    public ArcaBillingService(
            ArcaDao arcaDao,
            VentaDao ventaDao,
            ClientDao clientDao,
            AuditService auditService,
            ArcaCryptoService cryptoService,
            ArcaAuthService authService,
            ArcaWsfeService wsfeService,
            ArcaPadronService padronService,
            ArcaQrService qrService) {
        this.arcaDao = arcaDao;
        this.ventaDao = ventaDao;
        this.clientDao = clientDao;
        this.auditService = auditService;
        this.cryptoService = cryptoService;
        this.authService = authService;
        this.wsfeService = wsfeService;
        this.padronService = padronService;
        this.qrService = qrService;
    }

    public ArcaConfig getConfig() {
        return arcaDao.getConfig();
    }

    public ArcaQrService getQrService() {
        return qrService;
    }

    public void saveConfig(ArcaConfig config) {
        if (config == null) {
            throw new ServiceException("Configuración ARCA inválida.");
        }
        String cleanCuit = CuitValidator.cleanDigits(config.getCuitEmisor());
        if (config.isHabilitado() || !cleanCuit.isEmpty()) {
            if (!CuitValidator.isValid(cleanCuit)) {
                throw new ServiceException("El CUIT del comercio debe tener 11 dígitos válidos (ej: 20-12345678-9).");
            }
            config.setCuitEmisor(CuitValidator.format(cleanCuit));
        }
        if (config.getPuntoVenta() <= 0 || config.getPuntoVenta() > 99999) {
            throw new ServiceException("El Punto de Venta debe estar entre 1 y 99999.");
        }
        if (config.getTopeConsumidorFinal().compareTo(BigDecimal.ZERO) <= 0) {
            throw new ServiceException("El tope de Consumidor Final debe ser mayor a 0.");
        }
        if (config.isHabilitado() && config.getCertificadoPath().isBlank()) {
            throw new ServiceException("Para activar la facturación ARCA primero debés cargar el certificado (.crt o .p12).");
        }

        arcaDao.saveConfig(config);
        arcaDao.clearTokenCache();
        auditService.record("ARCA_CONFIG_GUARDADA", "ArcaConfig",
                "Ambiente: " + config.getAmbiente().getCode()
                        + " | Habilitado: " + config.isHabilitado()
                        + " | CUIT: " + config.getCuitEmisor()
                        + " | PtoVta: " + config.getPuntoVenta());
    }

    public void setIntegrationEnabled(boolean enabled) {
        ArcaConfig current = arcaDao.getConfig();
        current.setHabilitado(enabled);
        if (enabled) {
            saveConfig(current);
        } else {
            arcaDao.saveConfig(current);
            arcaDao.clearTokenCache();
            auditService.record("ARCA_DESACTIVADO", "ArcaConfig",
                    "Integración ARCA desactivada: el POS opera en modo local sin facturación electrónica.");
        }
    }

    public Path importFileToArcaDir(Path sourceFile, String prefix) {
        try {
            Path targetDir = AppPaths.getArcaDir();
            String fileName = sourceFile.getFileName().toString();
            Path destination = targetDir.resolve(prefix + "_" + fileName);
            Files.copy(sourceFile, destination, StandardCopyOption.REPLACE_EXISTING);
            return destination;
        } catch (Exception ex) {
            throw new ServiceException("No se pudo copiar el archivo a la carpeta segura de GorillaCMF: " + ex.getMessage(), ex);
        }
    }

    public ArcaCsrBundle generateKeyAndCsr(String cuit, String razonSocial) {
        ArcaCsrBundle bundle = cryptoService.generateKeyAndCsr(cuit, razonSocial, "gorillacmf", AppPaths.getArcaDir());
        auditService.record("ARCA_CSR_GENERADO", "ArcaConfig", "CSR generado en " + bundle.csrPath().getFileName());
        return bundle;
    }

    public ArcaConnectionTestResult testConnection(ArcaConfig config) {
        if (config == null || !config.isHabilitado()) {
            return new ArcaConnectionTestResult(false, false, false, 0L,
                    "La integración con ARCA está desactivada. Activá el interruptor superior para conectar con ARCA.");
        }
        StringBuilder details = new StringBuilder();
        boolean wsaaOk = false;
        boolean wsfeOk = false;
        boolean padronOk = false;
        long ultimo = 0L;

        try {
            if (!CuitValidator.isValid(config.getCuitEmisor())) {
                throw new ArcaException("CUIT del emisor inválido.", false);
            }
            boolean dummy = wsfeService.checkDummy(config);
            details.append("Servidores ARCA (FEDummy): ").append(dummy ? "ONLINE" : "CON PROBLEMAS").append("\n");

            ArcaToken wsfeToken = authService.getValidToken(config, ArcaAuthService.SERVICE_WSFE);
            wsaaOk = true;
            details.append("WSAA (Autenticación wsfe): OK (Token vigente 12 h)\n");

            int cbteTipoPrueba = resolveComprobanteTipo(config, ArcaCondicionIvaReceptor.CONSUMIDOR_FINAL.getArcaId());
            ultimo = wsfeService.getLastAuthorizedNumber(config, wsfeToken, config.getPuntoVenta(), cbteTipoPrueba);
            wsfeOk = true;
            details.append("WSFEv1 (PtoVta ").append(config.getPuntoVenta())
                    .append(", Tipo ").append(cbteTipoPrueba)
                    .append("): OK — Último autorizado: #").append(ultimo).append("\n");
        } catch (Exception ex) {
            details.append("Error en WSAA/WSFEv1: ").append(ex.getMessage()).append("\n");
        }

        try {
            ArcaPadronResult self = padronService.lookupByCuit(config, config.getCuitEmisor());
            padronOk = true;
            details.append("Padrón A5 (Autocompletado CUIT): OK — ")
                    .append(self.razonSocial()).append(" (").append(self.condicionIvaLabel()).append(")");
        } catch (Exception ex) {
            details.append("Padrón A5 (opcional para Factura A): ").append(ex.getMessage());
        }

        return new ArcaConnectionTestResult(wsaaOk, wsfeOk, padronOk, ultimo, details.toString().trim());
    }

    public int resolveComprobanteTipo(ArcaConfig config, int condicionIvaReceptorId) {
        if (config.getCondicionIvaEmisor() == ArcaCondicionIvaEmisor.MONOTRIBUTISTA) {
            return CBTE_FACTURA_C;
        }
        if (condicionIvaReceptorId == ArcaCondicionIvaReceptor.RESPONSABLE_INSCRIPTO.getArcaId()
                || condicionIvaReceptorId == ArcaCondicionIvaReceptor.MONOTRIBUTISTA.getArcaId()) {
            return CBTE_FACTURA_A;
        }
        return CBTE_FACTURA_B;
    }

    public int resolveNotaCreditoTipo(int originalCbteTipo) {
        return switch (originalCbteTipo) {
            case CBTE_FACTURA_A -> CBTE_NC_A;
            case CBTE_FACTURA_B -> CBTE_NC_B;
            default -> CBTE_NC_C;
        };
    }

    public String getExpectedComprobanteLabel(ArcaConfig config, Client client) {
        if (config == null || !config.isHabilitado()) {
            return "No fiscal";
        }
        int condId = client != null ? client.getCondicionIvaId() : ArcaCondicionIvaReceptor.CONSUMIDOR_FINAL.getArcaId();
        int tipo = resolveComprobanteTipo(config, condId);
        return switch (tipo) {
            case CBTE_FACTURA_A -> "Factura A";
            case CBTE_FACTURA_B -> "Factura B";
            default -> "Factura C";
        };
    }

    public Client lookupAndCacheClientByCuit(String rawCuit, boolean forceRefreshFromArca) {
        String cleanDigits = CuitValidator.cleanDigits(rawCuit);
        if (!CuitValidator.isValid(cleanDigits)) {
            throw new ServiceException("CUIT inválido. Debe tener 11 dígitos válidos (ej: 30-71234567-9).");
        }

        Optional<Client> existingLocal = clientDao.findByCuit(cleanDigits);
        if (existingLocal.isPresent() && !forceRefreshFromArca) {
            return existingLocal.get();
        }

        ArcaConfig config = arcaDao.getConfig();
        if (!config.isConfiguredForBilling()) {
            if (existingLocal.isPresent()) {
                return existingLocal.get();
            }
            throw new ServiceException("Configurá tus credenciales de ARCA en Ajustes → Facturación ARCA para consultar el padrón.");
        }

        ArcaPadronResult padron = padronService.lookupByCuit(config, cleanDigits);
        Client client = existingLocal.orElseGet(Client::new);
        client.setNombre(padron.razonSocial());
        client.setCuit(padron.cuit());
        client.setCondicionIvaId(padron.condicionIvaId());
        client.setDomicilioFiscal(padron.domicilioFiscal());
        int savedId = clientDao.saveAndReturnId(client);
        client.setId(savedId);

        auditService.record("ARCA_PADRON_CONSULTA", "Clients",
                "CUIT " + padron.cuit() + " → " + padron.razonSocial() + " (" + padron.condicionIvaLabel() + ")");
        return client;
    }

    public ArcaPadronResult lookupPadronOnly(String rawCuit) {
        ArcaConfig config = arcaDao.getConfig();
        if (!config.isConfiguredForBilling()) {
            throw new ServiceException("Primero configurá y guardá tus datos en Ajustes → Facturación ARCA.");
        }
        return padronService.lookupByCuit(config, rawCuit);
    }

    public boolean requiresBuyerIdentification(ArcaConfig config, BigDecimal total, Client client) {
        if (config == null || !config.isHabilitado()) {
            return false;
        }
        if (total == null || total.compareTo(config.getTopeConsumidorFinal()) < 0) {
            return false;
        }
        if (client != null && !CuitValidator.cleanDigits(client.getCuit()).isBlank()) {
            return false;
        }
        return true;
    }

    public synchronized ArcaFiscalOutcome billSale(Venta venta, Client client, String manualDocNumber) {
        ArcaConfig config = arcaDao.getConfig();
        if (!config.isConfiguredForBilling()) {
            throw new ServiceException("La facturación ARCA no está configurada o habilitada en Ajustes.");
        }

        int docTipo = DOC_TIPO_CONSUMIDOR_FINAL;
        long docNro = 0L;
        int condIvaId = ArcaCondicionIvaReceptor.CONSUMIDOR_FINAL.getArcaId();

        String clientCuit = client != null ? CuitValidator.cleanDigits(client.getCuit()) : "";
        String manualDigits = CuitValidator.cleanDigits(manualDocNumber);

        if (clientCuit.length() == 11 && CuitValidator.isValid(clientCuit)) {
            docTipo = DOC_TIPO_CUIT;
            docNro = Long.parseLong(clientCuit);
            condIvaId = client.getCondicionIvaId();
        } else if (manualDigits.length() == 11 && CuitValidator.isValid(manualDigits)) {
            docTipo = DOC_TIPO_CUIT;
            docNro = Long.parseLong(manualDigits);
            condIvaId = client != null ? client.getCondicionIvaId() : ArcaCondicionIvaReceptor.CONSUMIDOR_FINAL.getArcaId();
        } else if (manualDigits.length() >= 7 && manualDigits.length() <= 8) {
            docTipo = DOC_TIPO_DNI;
            docNro = Long.parseLong(manualDigits);
            condIvaId = ArcaCondicionIvaReceptor.CONSUMIDOR_FINAL.getArcaId();
        }

        if (venta.getTotal().compareTo(config.getTopeConsumidorFinal()) >= 0 && docTipo == DOC_TIPO_CONSUMIDOR_FINAL) {
            throw new ServiceException("Esta venta supera el tope de Consumidor Final ($"
                    + config.getTopeConsumidorFinal().toPlainString()
                    + "). Ingresá DNI o CUIT del comprador.");
        }

        int cbteTipo = resolveComprobanteTipo(config, condIvaId);
        if (cbteTipo == CBTE_FACTURA_A && docTipo != DOC_TIPO_CUIT) {
            throw new ServiceException("Para emitir Factura A es obligatorio un CUIT válido del cliente.");
        }

        boolean discriminarIva = (cbteTipo == CBTE_FACTURA_A || cbteTipo == CBTE_FACTURA_B);
        LocalDate fechaCbte = venta.getFecha() != null ? venta.getFecha().toLocalDate() : LocalDate.now();
        String docNroStr = String.valueOf(docNro);

        try {
            ArcaToken token = authService.getValidToken(config, ArcaAuthService.SERVICE_WSFE);
            long ultimo = wsfeService.getLastAuthorizedNumber(config, token, config.getPuntoVenta(), cbteTipo);
            long nextNro = ultimo + 1;

            ArcaInvoiceRequest req = new ArcaInvoiceRequest(
                    venta.getId(),
                    fechaCbte,
                    cbteTipo,
                    config.getPuntoVenta(),
                    docTipo,
                    docNro,
                    condIvaId,
                    venta.getTotal(),
                    discriminarIva,
                    config.getAlicuotaIvaDefault(),
                    null,
                    null,
                    null
            );

            ArcaInvoiceResult result = wsfeService.requestCae(config, token, req, nextNro);
            if (result.aprobado()) {
                ventaDao.updateFiscalInfo(
                        venta.getId(),
                        "AUTORIZADA",
                        cbteTipo,
                        config.getPuntoVenta(),
                        result.cbteNro(),
                        result.cae(),
                        result.caeVto(),
                        docTipo,
                        docNroStr,
                        condIvaId,
                        ""
                );
                arcaDao.markPendingCompleted(venta.getId());
                applyOutcomeToVenta(venta, "AUTORIZADA", cbteTipo, config.getPuntoVenta(), result.cbteNro(),
                        result.cae(), result.caeVto(), docTipo, docNroStr, condIvaId, "");

                auditService.record("ARCA_FACTURA_EMITIDA", "Ventas",
                        venta.getComprobanteTipoLabel() + " " + venta.getComprobanteNumeroFormatted()
                                + " | CAE: " + result.cae() + " | Total: $" + venta.getTotal());

                return new ArcaFiscalOutcome("AUTORIZADA", cbteTipo, config.getPuntoVenta(),
                        result.cbteNro(), result.cae(), result.caeVto(), result.mensaje());
            }

            // Rechazo de negocio de ARCA -> se guarda como ERROR_FISCAL y se encola para revisión/reintento
            enqueueOfflineOrError(venta, docTipo, docNroStr, condIvaId, "ERROR_FISCAL", result.mensaje());
            return new ArcaFiscalOutcome("ERROR_FISCAL", cbteTipo, config.getPuntoVenta(), 0, "", "", result.mensaje());

        } catch (ArcaException ex) {
            String estado = ex.isNetworkError() ? "PENDIENTE_CAE" : "ERROR_FISCAL";
            enqueueOfflineOrError(venta, docTipo, docNroStr, condIvaId, estado, ex.getMessage());
            AppPaths.appendLog("WARN", "Contingencia ARCA venta " + venta.getInvoiceNumber() + ": " + ex.getMessage());
            String msg = ex.isNetworkError()
                    ? "Sin conexión con ARCA. Venta guardada en cola offline (ticket provisorio)."
                    : "ARCA devolvió un error: " + ex.getMessage();
            return new ArcaFiscalOutcome(estado, cbteTipo, config.getPuntoVenta(), 0, "", "", msg);
        } catch (Exception ex) {
            enqueueOfflineOrError(venta, docTipo, docNroStr, condIvaId, "PENDIENTE_CAE", ex.getMessage());
            AppPaths.appendLog("ERROR", "Error inesperado ARCA venta " + venta.getInvoiceNumber() + ": " + ex.getMessage());
            return new ArcaFiscalOutcome("PENDIENTE_CAE", cbteTipo, config.getPuntoVenta(), 0, "", "",
                    "Venta guardada en contingencia offline: " + ex.getMessage());
        }
    }

    public synchronized ArcaInvoiceResult emitNotaCreditoForVenta(Venta venta) {
        if (venta == null || !venta.hasCae()) {
            throw new ServiceException("Esta venta no tiene una factura electrónica autorizada por ARCA.");
        }
        if (venta.isAnuladaConNc()) {
            throw new ServiceException("Esta venta ya tiene una Nota de Crédito emitida (CAE " + venta.getNcCae() + ").");
        }
        ArcaConfig config = arcaDao.getConfig();
        if (!config.isConfiguredForBilling()) {
            throw new ServiceException("La facturación ARCA debe estar configurada para emitir Notas de Crédito.");
        }

        int ncTipo = resolveNotaCreditoTipo(venta.getCbteTipo());
        int ptoVta = venta.getPtoVta() > 0 ? venta.getPtoVta() : config.getPuntoVenta();
        boolean discriminarIva = (ncTipo == CBTE_NC_A || ncTipo == CBTE_NC_B);
        long docNro = CuitValidator.toLong(venta.getDocNroReceptor());

        ArcaToken token = authService.getValidToken(config, ArcaAuthService.SERVICE_WSFE);
        long ultimo = wsfeService.getLastAuthorizedNumber(config, token, ptoVta, ncTipo);
        long nextNcNro = ultimo + 1;

        ArcaInvoiceRequest req = new ArcaInvoiceRequest(
                venta.getId(),
                LocalDate.now(),
                ncTipo,
                ptoVta,
                venta.getDocTipoReceptor(),
                docNro,
                venta.getCondicionIvaReceptorId(),
                venta.getTotal(),
                discriminarIva,
                config.getAlicuotaIvaDefault(),
                venta.getCbteTipo(),
                ptoVta,
                venta.getCbteNro()
        );

        ArcaInvoiceResult result = wsfeService.requestCae(config, token, req, nextNcNro);
        if (!result.aprobado()) {
            throw new ServiceException("ARCA rechazó la Nota de Crédito: " + result.mensaje());
        }

        ventaDao.updateNotaCreditoInfo(venta.getId(), ncTipo, result.cbteNro(), result.cae(), result.caeVto());
        venta.setEstadoFiscal("ANULADA_NC");
        venta.setNcTipo(ncTipo);
        venta.setNcNro(result.cbteNro());
        venta.setNcCae(result.cae());
        venta.setNcCaeVto(result.caeVto());

        auditService.record("ARCA_NOTA_CREDITO", "Ventas",
                "NC Tipo " + ncTipo + " " + String.format("%04d-%08d", ptoVta, result.cbteNro())
                        + " | CAE: " + result.cae() + " | Anula: " + venta.getComprobanteNumeroFormatted());
        return result;
    }

    public synchronized int processPendingQueue(boolean includeFiscalErrors) {
        ArcaConfig config = arcaDao.getConfig();
        if (!config.isConfiguredForBilling()) {
            return 0;
        }
        List<ArcaPendingInvoice> queue = arcaDao.findPendingInvoices(includeFiscalErrors);
        int approvedCount = 0;

        for (ArcaPendingInvoice item : queue) {
            Optional<Venta> optVenta = ventaDao.findById(item.getVentaId());
            if (optVenta.isEmpty()) {
                arcaDao.markPendingCompleted(item.getVentaId());
                continue;
            }
            Venta venta = optVenta.get();
            if ("Cancelada".equals(venta.getEstado()) || venta.hasCae()) {
                arcaDao.markPendingCompleted(item.getVentaId());
                continue;
            }

            try {
                int cbteTipo = resolveComprobanteTipo(config, item.getCondicionIvaReceptorId());
                boolean discriminarIva = (cbteTipo == CBTE_FACTURA_A || cbteTipo == CBTE_FACTURA_B);

                // Regla ARCA: para Concepto=1 (Productos), máximo 5 días atrás y nunca anterior a última factura.
                // Para evitar rechazos de secuencia de fechas en contingencias de días previos, usamos hoy si pasó más de 0 días.
                LocalDate saleDate = venta.getFecha() != null ? venta.getFecha().toLocalDate() : LocalDate.now();
                LocalDate cbteDate = ChronoUnit.DAYS.between(saleDate, LocalDate.now()) > 0 ? LocalDate.now() : saleDate;

                ArcaToken token = authService.getValidToken(config, ArcaAuthService.SERVICE_WSFE);
                long ultimo = wsfeService.getLastAuthorizedNumber(config, token, config.getPuntoVenta(), cbteTipo);
                long nextNro = ultimo + 1;

                ArcaInvoiceRequest req = new ArcaInvoiceRequest(
                        venta.getId(),
                        cbteDate,
                        cbteTipo,
                        config.getPuntoVenta(),
                        item.getDocTipoReceptor(),
                        CuitValidator.toLong(item.getCuitReceptor()),
                        item.getCondicionIvaReceptorId(),
                        venta.getTotal(),
                        discriminarIva,
                        config.getAlicuotaIvaDefault(),
                        null,
                        null,
                        null
                );

                ArcaInvoiceResult result = wsfeService.requestCae(config, token, req, nextNro);
                if (result.aprobado()) {
                    ventaDao.updateFiscalInfo(
                            venta.getId(),
                            "AUTORIZADA",
                            cbteTipo,
                            config.getPuntoVenta(),
                            result.cbteNro(),
                            result.cae(),
                            result.caeVto(),
                            item.getDocTipoReceptor(),
                            item.getCuitReceptor(),
                            item.getCondicionIvaReceptorId(),
                            ""
                    );
                    arcaDao.markPendingCompleted(venta.getId());
                    approvedCount++;
                    auditService.record("ARCA_CONTINGENCIA_OK", "Ventas",
                            "Venta " + venta.getInvoiceNumber() + " autorizada desde cola offline | CAE: " + result.cae());
                } else {
                    arcaDao.updatePendingAttempt(venta.getId(), "ERROR_FISCAL", result.mensaje());
                    ventaDao.updateFiscalInfo(
                            venta.getId(),
                            "ERROR_FISCAL",
                            cbteTipo,
                            config.getPuntoVenta(),
                            0,
                            "",
                            "",
                            item.getDocTipoReceptor(),
                            item.getCuitReceptor(),
                            item.getCondicionIvaReceptorId(),
                            result.mensaje()
                    );
                }
            } catch (ArcaException ex) {
                if (ex.isNetworkError()) {
                    arcaDao.updatePendingAttempt(venta.getId(), "PENDIENTE", ex.getMessage());
                    break; // Sin conexión: cortar el ciclo para no demorar el resto
                }
                arcaDao.updatePendingAttempt(venta.getId(), "ERROR_FISCAL", ex.getMessage());
            } catch (Exception ex) {
                arcaDao.updatePendingAttempt(venta.getId(), "PENDIENTE", ex.getMessage());
                break;
            }
        }
        return approvedCount;
    }

    public synchronized ArcaFiscalOutcome retrySingleSale(Venta venta) {
        if (venta == null) {
            throw new ServiceException("Venta inválida.");
        }
        if (venta.hasCae()) {
            throw new ServiceException("Esta venta ya tiene CAE autorizado (" + venta.getCae() + ").");
        }
        Client tempClient = new Client();
        tempClient.setNombre(venta.getCliente());
        if (venta.getDocTipoReceptor() == DOC_TIPO_CUIT) {
            tempClient.setCuit(venta.getDocNroReceptor());
        }
        tempClient.setCondicionIvaId(venta.getCondicionIvaReceptorId());
        String manualDoc = venta.getDocTipoReceptor() == DOC_TIPO_DNI ? venta.getDocNroReceptor() : "";
        return billSale(venta, tempClient, manualDoc);
    }

    public List<ArcaPendingInvoice> getPendingInvoices() {
        return arcaDao.findPendingInvoices(true);
    }

    public int countPendingInvoices() {
        return arcaDao.countPendingInvoices();
    }

    private void enqueueOfflineOrError(
            Venta venta,
            int docTipo,
            String docNroStr,
            int condIvaId,
            String estadoFiscal,
            String errorMsg) {
        String queueState = "PENDIENTE_CAE".equals(estadoFiscal) ? "PENDIENTE" : "ERROR_FISCAL";
        String safeErr = errorMsg != null && errorMsg.length() > 450 ? errorMsg.substring(0, 450) : (errorMsg != null ? errorMsg : "");

        ventaDao.updateFiscalInfo(
                venta.getId(),
                estadoFiscal,
                venta.getCbteTipo(),
                venta.getPtoVta(),
                0,
                "",
                "",
                docTipo,
                docNroStr,
                condIvaId,
                safeErr
        );
        applyOutcomeToVenta(venta, estadoFiscal, venta.getCbteTipo(), venta.getPtoVta(), 0,
                "", "", docTipo, docNroStr, condIvaId, safeErr);

        ArcaPendingInvoice pending = new ArcaPendingInvoice();
        pending.setVentaId(venta.getId());
        pending.setCuitReceptor(docNroStr);
        pending.setDocTipoReceptor(docTipo);
        pending.setCondicionIvaReceptorId(condIvaId);
        pending.setClienteNombre(venta.getCliente());
        pending.setImporteTotal(venta.getTotal());
        pending.setIntentos(1);
        pending.setUltimoError(safeErr);
        pending.setEstado(queueState);
        pending.setFechaCreacion(LocalDateTime.now());
        arcaDao.enqueuePendingInvoice(pending);
    }

    private void applyOutcomeToVenta(
            Venta venta,
            String estadoFiscal,
            int cbteTipo,
            int ptoVta,
            long cbteNro,
            String cae,
            String caeVto,
            int docTipo,
            String docNro,
            int condIvaId,
            String arcaError) {
        venta.setEstadoFiscal(estadoFiscal);
        venta.setFactura("AUTORIZADA".equals(estadoFiscal));
        venta.setCbteTipo(cbteTipo);
        venta.setPtoVta(ptoVta);
        venta.setCbteNro(cbteNro);
        venta.setCae(cae);
        venta.setCaeVto(caeVto);
        venta.setDocTipoReceptor(docTipo);
        venta.setDocNroReceptor(docNro);
        venta.setCondicionIvaReceptorId(condIvaId);
        venta.setArcaError(arcaError);
    }
}
