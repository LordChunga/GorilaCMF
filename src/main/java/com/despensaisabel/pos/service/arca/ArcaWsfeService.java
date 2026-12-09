package com.despensaisabel.pos.service.arca;

import com.despensaisabel.pos.model.ArcaConfig;
import com.despensaisabel.pos.model.ArcaInvoiceRequest;
import com.despensaisabel.pos.model.ArcaInvoiceResult;
import com.despensaisabel.pos.model.ArcaToken;
import org.w3c.dom.Document;
import org.w3c.dom.Element;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

public class ArcaWsfeService {

    private static final String NS = "http://ar.gov.afip.dif.FEV1/";
    private static final DateTimeFormatter ARCA_DATE = DateTimeFormatter.ofPattern("yyyyMMdd");

    private final ArcaSoapClient soapClient;

    public ArcaWsfeService(ArcaSoapClient soapClient) {
        this.soapClient = soapClient;
    }

    public boolean checkDummy(ArcaConfig config) {
        String envelope = """
                <?xml version="1.0" encoding="utf-8"?>
                <soap:Envelope xmlns:soap="http://schemas.xmlsoap.org/soap/envelope/" xmlns:ar="%s">
                  <soap:Body>
                    <ar:FEDummy/>
                  </soap:Body>
                </soap:Envelope>
                """.formatted(NS);
        String xml = soapClient.postSoap(config.getAmbiente().getWsfeUrl(), NS + "FEDummy", envelope);
        Document doc = ArcaXmlHelper.parse(xml);
        String app = ArcaXmlHelper.firstTextByLocalName(doc, "AppServer");
        String db = ArcaXmlHelper.firstTextByLocalName(doc, "DbServer");
        String auth = ArcaXmlHelper.firstTextByLocalName(doc, "AuthServer");
        return "OK".equalsIgnoreCase(app) && "OK".equalsIgnoreCase(db) && "OK".equalsIgnoreCase(auth);
    }

    public long getLastAuthorizedNumber(ArcaConfig config, ArcaToken token, int ptoVta, int cbteTipo) {
        long cuitEmisor = CuitValidator.toLong(config.getCuitEmisor());
        String envelope = """
                <?xml version="1.0" encoding="utf-8"?>
                <soap:Envelope xmlns:soap="http://schemas.xmlsoap.org/soap/envelope/" xmlns:ar="%s">
                  <soap:Body>
                    <ar:FECompUltimoAutorizado>
                      <ar:Auth>
                        <ar:Token>%s</ar:Token>
                        <ar:Sign>%s</ar:Sign>
                        <ar:Cuit>%d</ar:Cuit>
                      </ar:Auth>
                      <ar:PtoVta>%d</ar:PtoVta>
                      <ar:CbteTipo>%d</ar:CbteTipo>
                    </ar:FECompUltimoAutorizado>
                  </soap:Body>
                </soap:Envelope>
                """.formatted(
                NS,
                ArcaXmlHelper.escape(token.token()),
                ArcaXmlHelper.escape(token.sign()),
                cuitEmisor,
                ptoVta,
                cbteTipo
        );

        String responseXml = soapClient.postSoap(
                config.getAmbiente().getWsfeUrl(),
                NS + "FECompUltimoAutorizado",
                envelope);

        Document doc = ArcaXmlHelper.parse(responseXml);
        String fault = ArcaXmlHelper.extractSoapFault(doc);
        if (!fault.isBlank()) {
            throw new ArcaException("WSFEv1 error al consultar último comprobante: " + fault, false);
        }

        String errs = collectErrors(doc);
        if (!errs.isBlank()) {
            throw new ArcaException("ARCA rechazó FECompUltimoAutorizado: " + errs, false);
        }

        String nroStr = ArcaXmlHelper.firstTextByLocalName(doc, "CbteNro");
        if (nroStr.isBlank()) {
            return 0L;
        }
        return Long.parseLong(nroStr);
    }

    public ArcaInvoiceResult requestCae(ArcaConfig config, ArcaToken token, ArcaInvoiceRequest req, long nextCbteNro) {
        long cuitEmisor = CuitValidator.toLong(config.getCuitEmisor());
        LocalDate cbteDate = req.fecha() != null ? req.fecha() : LocalDate.now();
        String cbteFch = cbteDate.format(ARCA_DATE);

        BigDecimal total = req.importeTotal().setScale(2, RoundingMode.HALF_UP);
        BigDecimal impNeto;
        BigDecimal impIva;
        String ivaBlock = "";

        if (req.discriminarIva()) {
            BigDecimal rate = req.alicuotaIva() != null ? req.alicuotaIva() : new BigDecimal("21");
            BigDecimal divisor = BigDecimal.ONE.add(rate.divide(new BigDecimal("100"), 6, RoundingMode.HALF_UP));
            impNeto = total.divide(divisor, 2, RoundingMode.HALF_UP);
            impIva = total.subtract(impNeto).setScale(2, RoundingMode.HALF_UP);
            int alicId = mapAlicuotaIvaId(rate);
            ivaBlock = """
                    <ar:Iva>
                      <ar:AlicIva>
                        <ar:Id>%d</ar:Id>
                        <ar:BaseImp>%s</ar:BaseImp>
                        <ar:Importe>%s</ar:Importe>
                      </ar:AlicIva>
                    </ar:Iva>
                    """.formatted(alicId, fmtAmount(impNeto), fmtAmount(impIva));
        } else {
            impNeto = total;
            impIva = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }

        String asocBlock = "";
        if (req.asocTipo() != null && req.asocPtoVta() != null && req.asocNro() != null && req.asocNro() > 0) {
            asocBlock = """
                    <ar:CbtesAsoc>
                      <ar:CbteAsoc>
                        <ar:Tipo>%d</ar:Tipo>
                        <ar:PtoVta>%d</ar:PtoVta>
                        <ar:Nro>%d</ar:Nro>
                        <ar:Cuit>%d</ar:Cuit>
                      </ar:CbteAsoc>
                    </ar:CbtesAsoc>
                    """.formatted(req.asocTipo(), req.asocPtoVta(), req.asocNro(), cuitEmisor);
        }

        String envelope = """
                <?xml version="1.0" encoding="utf-8"?>
                <soap:Envelope xmlns:soap="http://schemas.xmlsoap.org/soap/envelope/" xmlns:ar="%s">
                  <soap:Body>
                    <ar:FECAESolicitar>
                      <ar:Auth>
                        <ar:Token>%s</ar:Token>
                        <ar:Sign>%s</ar:Sign>
                        <ar:Cuit>%d</ar:Cuit>
                      </ar:Auth>
                      <ar:FeCAEReq>
                        <ar:FeCabReq>
                          <ar:CantReg>1</ar:CantReg>
                          <ar:PtoVta>%d</ar:PtoVta>
                          <ar:CbteTipo>%d</ar:CbteTipo>
                        </ar:FeCabReq>
                        <ar:FeDetReq>
                          <ar:FECAEDetRequest>
                            <ar:Concepto>1</ar:Concepto>
                            <ar:DocTipo>%d</ar:DocTipo>
                            <ar:DocNro>%d</ar:DocNro>
                            <ar:CbteDesde>%d</ar:CbteDesde>
                            <ar:CbteHasta>%d</ar:CbteHasta>
                            <ar:CbteFch>%s</ar:CbteFch>
                            <ar:ImpTotal>%s</ar:ImpTotal>
                            <ar:ImpTotConc>0.00</ar:ImpTotConc>
                            <ar:ImpNeto>%s</ar:ImpNeto>
                            <ar:ImpOpEx>0.00</ar:ImpOpEx>
                            <ar:ImpTrib>0.00</ar:ImpTrib>
                            <ar:ImpIVA>%s</ar:ImpIVA>
                            <ar:MonId>PES</ar:MonId>
                            <ar:MonCotiz>1</ar:MonCotiz>
                            <ar:CondicionIVAReceptorId>%d</ar:CondicionIVAReceptorId>
                            %s
                            %s
                          </ar:FECAEDetRequest>
                        </ar:FeDetReq>
                      </ar:FeCAEReq>
                    </ar:FECAESolicitar>
                  </soap:Body>
                </soap:Envelope>
                """.formatted(
                NS,
                ArcaXmlHelper.escape(token.token()),
                ArcaXmlHelper.escape(token.sign()),
                cuitEmisor,
                req.ptoVta(),
                req.cbteTipo(),
                req.docTipo(),
                req.docNro(),
                nextCbteNro,
                nextCbteNro,
                cbteFch,
                fmtAmount(total),
                fmtAmount(impNeto),
                fmtAmount(impIva),
                req.condicionIvaReceptorId(),
                asocBlock,
                ivaBlock
        );

        String responseXml = soapClient.postSoap(
                config.getAmbiente().getWsfeUrl(),
                NS + "FECAESolicitar",
                envelope);

        Document doc = ArcaXmlHelper.parse(responseXml);
        String fault = ArcaXmlHelper.extractSoapFault(doc);
        if (!fault.isBlank()) {
            throw new ArcaException("WSFEv1 SOAP Fault: " + fault, false);
        }

        String resultado = ArcaXmlHelper.firstTextByLocalName(doc, "Resultado");
        String cae = ArcaXmlHelper.firstTextByLocalName(doc, "CAE");
        String caeVto = ArcaXmlHelper.firstTextByLocalName(doc, "CAEFchVto");
        String obs = collectObservations(doc);
        String errs = collectErrors(doc);

        if ("A".equalsIgnoreCase(resultado) && !cae.isBlank()) {
            String msg = obs.isBlank() ? "Comprobante aprobado por ARCA." : "Aprobado con obs.: " + obs;
            return new ArcaInvoiceResult(true, req.cbteTipo(), req.ptoVta(), nextCbteNro, cae, caeVto, cbteFch, msg, false);
        }

        String detail = (!errs.isBlank() ? errs : "") + (!obs.isBlank() ? (errs.isBlank() ? obs : " | " + obs) : "");
        if (detail.isBlank()) {
            detail = "ARCA rechazó el comprobante (Resultado=" + resultado + ").";
        }
        return new ArcaInvoiceResult(false, req.cbteTipo(), req.ptoVta(), nextCbteNro, "", "", cbteFch, detail, false);
    }

    private int mapAlicuotaIvaId(BigDecimal rate) {
        if (rate == null) {
            return 5;
        }
        BigDecimal scaled = rate.setScale(1, RoundingMode.HALF_UP);
        if (scaled.compareTo(new BigDecimal("10.5")) == 0) {
            return 4;
        }
        if (scaled.compareTo(new BigDecimal("27.0")) == 0) {
            return 6;
        }
        if (scaled.compareTo(new BigDecimal("0.0")) == 0) {
            return 3;
        }
        return 5; // 21%
    }

    private String fmtAmount(BigDecimal value) {
        return String.format(Locale.US, "%.2f", value.setScale(2, RoundingMode.HALF_UP));
    }

    private String collectErrors(Document doc) {
        List<Element> errs = ArcaXmlHelper.elementsByLocalName(doc, "Err");
        StringBuilder sb = new StringBuilder();
        for (Element err : errs) {
            String code = ArcaXmlHelper.firstTextByLocalName(err, "Code");
            String msg = ArcaXmlHelper.firstTextByLocalName(err, "Msg");
            if (!msg.isBlank()) {
                if (!sb.isEmpty()) {
                    sb.append(" | ");
                }
                sb.append("[").append(code).append("] ").append(msg);
            }
        }
        return sb.toString();
    }

    private String collectObservations(Document doc) {
        List<Element> obsList = ArcaXmlHelper.elementsByLocalName(doc, "Obs");
        StringBuilder sb = new StringBuilder();
        for (Element obs : obsList) {
            String code = ArcaXmlHelper.firstTextByLocalName(obs, "Code");
            String msg = ArcaXmlHelper.firstTextByLocalName(obs, "Msg");
            if (!msg.isBlank()) {
                if (!sb.isEmpty()) {
                    sb.append(" | ");
                }
                sb.append("[").append(code).append("] ").append(msg);
            }
        }
        return sb.toString();
    }
}
