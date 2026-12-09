package com.despensaisabel.pos.service.arca;

import com.despensaisabel.pos.model.ArcaCondicionIvaReceptor;
import com.despensaisabel.pos.model.ArcaConfig;
import com.despensaisabel.pos.model.ArcaPadronResult;
import com.despensaisabel.pos.model.ArcaToken;
import org.w3c.dom.Document;
import org.w3c.dom.Element;

import java.util.List;

public class ArcaPadronService {

    private static final String NS = "http://a5.soap.ws.server.puc.sr/";

    private final ArcaAuthService authService;
    private final ArcaSoapClient soapClient;

    public ArcaPadronService(ArcaAuthService authService, ArcaSoapClient soapClient) {
        this.authService = authService;
        this.soapClient = soapClient;
    }

    public ArcaPadronResult lookupByCuit(ArcaConfig config, String targetCuitRaw) {
        String targetDigits = CuitValidator.cleanDigits(targetCuitRaw);
        if (!CuitValidator.isValid(targetDigits)) {
            throw new ArcaException("El CUIT ingresado no es válido (" + targetCuitRaw + "). Debe tener 11 dígitos.", false);
        }

        ArcaToken token = authService.getValidToken(config, ArcaAuthService.SERVICE_PADRON_A5);
        long cuitRepresentada = CuitValidator.toLong(config.getCuitEmisor());
        long idPersona = Long.parseLong(targetDigits);

        String envelope = """
                <?xml version="1.0" encoding="utf-8"?>
                <soapenv:Envelope xmlns:soapenv="http://schemas.xmlsoap.org/soap/envelope/" xmlns:a5="%s">
                  <soapenv:Header/>
                  <soapenv:Body>
                    <a5:getPersona_v2>
                      <token>%s</token>
                      <sign>%s</sign>
                      <cuitRepresentada>%d</cuitRepresentada>
                      <idPersona>%d</idPersona>
                    </a5:getPersona_v2>
                  </soapenv:Body>
                </soapenv:Envelope>
                """.formatted(
                NS,
                ArcaXmlHelper.escape(token.token()),
                ArcaXmlHelper.escape(token.sign()),
                cuitRepresentada,
                idPersona
        );

        String responseXml = soapClient.postSoap(config.getAmbiente().getPadronA5Url(), "", envelope);
        Document doc = ArcaXmlHelper.parse(responseXml);
        String fault = ArcaXmlHelper.extractSoapFault(doc);
        if (!fault.isBlank()) {
            throw new ArcaException("Padrón ARCA A5 rechazó la consulta: " + fault, false);
        }

        String errorConstancia = ArcaXmlHelper.firstTextByLocalName(doc, "error");
        if (!errorConstancia.isBlank()) {
            throw new ArcaException("Padrón ARCA: " + errorConstancia, false);
        }

        String razonSocial = ArcaXmlHelper.firstTextByLocalName(doc, "razonSocial");
        if (razonSocial.isBlank()) {
            String apellido = ArcaXmlHelper.firstTextByLocalName(doc, "apellido");
            String nombre = ArcaXmlHelper.firstTextByLocalName(doc, "nombre");
            razonSocial = (apellido + " " + nombre).trim();
        }
        if (razonSocial.isBlank()) {
            throw new ArcaException("No se encontró ningún contribuyente en ARCA para el CUIT " + CuitValidator.format(targetDigits) + ".", false);
        }

        String direccion = ArcaXmlHelper.firstTextByLocalName(doc, "direccion");
        String localidad = ArcaXmlHelper.firstTextByLocalName(doc, "localidad");
        String provincia = ArcaXmlHelper.firstTextByLocalName(doc, "descripcionProvincia");
        String domicilio = joinAddress(direccion, localidad, provincia);

        String estadoClave = ArcaXmlHelper.firstTextByLocalName(doc, "estadoClave");
        boolean activo = estadoClave.isBlank() || "ACTIVO".equalsIgnoreCase(estadoClave);

        int condicionIvaId = detectCondicionIvaId(doc);
        String condicionLabel = ArcaCondicionIvaReceptor.fromId(condicionIvaId).getDisplayName();

        return new ArcaPadronResult(
                CuitValidator.format(targetDigits),
                razonSocial,
                domicilio,
                condicionIvaId,
                condicionLabel,
                activo
        );
    }

    private int detectCondicionIvaId(Document doc) {
        boolean hasMonotributoNode = !ArcaXmlHelper.elementsByLocalName(doc, "datosMonotributo").isEmpty();
        boolean isRi = false;
        boolean isMono = hasMonotributoNode;
        boolean isExento = false;

        List<Element> impuestos = ArcaXmlHelper.elementsByLocalName(doc, "impuesto");
        for (Element imp : impuestos) {
            String idStr = ArcaXmlHelper.firstTextByLocalName(imp, "idImpuesto");
            String estado = ArcaXmlHelper.firstTextByLocalName(imp, "estadoImpuesto");
            if (!estado.isBlank() && !"ACTIVO".equalsIgnoreCase(estado) && !"AC".equalsIgnoreCase(estado)) {
                continue;
            }
            if ("30".equals(idStr)) {
                isRi = true;
            } else if ("20".equals(idStr) || "5095".equals(idStr)) {
                isMono = true;
            } else if ("32".equals(idStr)) {
                isExento = true;
            }
        }

        if (isRi) {
            return ArcaCondicionIvaReceptor.RESPONSABLE_INSCRIPTO.getArcaId();
        }
        if (isMono) {
            return ArcaCondicionIvaReceptor.MONOTRIBUTISTA.getArcaId();
        }
        if (isExento) {
            return ArcaCondicionIvaReceptor.EXENTO.getArcaId();
        }
        return ArcaCondicionIvaReceptor.CONSUMIDOR_FINAL.getArcaId();
    }

    private String joinAddress(String dir, String loc, String prov) {
        StringBuilder sb = new StringBuilder();
        if (dir != null && !dir.isBlank()) {
            sb.append(dir.trim());
        }
        if (loc != null && !loc.isBlank()) {
            if (!sb.isEmpty()) {
                sb.append(", ");
            }
            sb.append(loc.trim());
        }
        if (prov != null && !prov.isBlank()) {
            if (!sb.isEmpty()) {
                sb.append(" (").append(prov.trim()).append(")");
            } else {
                sb.append(prov.trim());
            }
        }
        return sb.toString();
    }
}
