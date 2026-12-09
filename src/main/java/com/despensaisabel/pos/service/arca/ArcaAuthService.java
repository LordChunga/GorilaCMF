package com.despensaisabel.pos.service.arca;

import com.despensaisabel.pos.dao.ArcaDao;
import com.despensaisabel.pos.model.ArcaConfig;
import com.despensaisabel.pos.model.ArcaToken;
import org.w3c.dom.Document;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.Optional;

public class ArcaAuthService {

    public static final String SERVICE_WSFE = "wsfe";
    public static final String SERVICE_PADRON_A5 = "ws_sr_padron_a5";

    private static final ZoneOffset AR_OFFSET = ZoneOffset.ofHours(-3);
    private static final DateTimeFormatter WSAA_DATE_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ssXXX");

    private final ArcaDao arcaDao;
    private final ArcaCryptoService cryptoService;
    private final ArcaSoapClient soapClient;

    public ArcaAuthService(ArcaDao arcaDao, ArcaCryptoService cryptoService, ArcaSoapClient soapClient) {
        this.arcaDao = arcaDao;
        this.cryptoService = cryptoService;
        this.soapClient = soapClient;
    }

    public synchronized ArcaToken getValidToken(ArcaConfig config, String serviceName) {
        String envCode = config.getAmbiente().getCode();
        Optional<ArcaToken> cached = arcaDao.findToken(serviceName, envCode);
        if (cached.isPresent() && cached.get().isValidForUse()) {
            return cached.get();
        }
        return requestNewToken(config, serviceName);
    }

    public synchronized ArcaToken forceRenewToken(ArcaConfig config, String serviceName) {
        return requestNewToken(config, serviceName);
    }

    private ArcaToken requestNewToken(ArcaConfig config, String serviceName) {
        OffsetDateTime nowAr = OffsetDateTime.now(AR_OFFSET);
        OffsetDateTime genTime = nowAr.minusMinutes(10);
        OffsetDateTime expTime = nowAr.plusHours(12);
        long uniqueId = Instant.now().getEpochSecond();

        String traXml = """
                <?xml version="1.0" encoding="UTF-8"?>
                <loginTicketRequest version="1.0">
                  <header>
                    <uniqueId>%d</uniqueId>
                    <generationTime>%s</generationTime>
                    <expirationTime>%s</expirationTime>
                  </header>
                  <service>%s</service>
                </loginTicketRequest>
                """.formatted(
                uniqueId,
                genTime.format(WSAA_DATE_FMT),
                expTime.format(WSAA_DATE_FMT),
                ArcaXmlHelper.escape(serviceName)
        );

        String cmsBase64 = cryptoService.signTraCmsBase64(traXml.getBytes(StandardCharsets.UTF_8), config);

        String soapEnvelope = """
                <?xml version="1.0" encoding="UTF-8"?>
                <soapenv:Envelope xmlns:soapenv="http://schemas.xmlsoap.org/soap/envelope/" xmlns:wsaa="http://wsaa.view.sua.dvadac.desein.afip.gov">
                  <soapenv:Header/>
                  <soapenv:Body>
                    <wsaa:loginCms>
                      <wsaa:in0>%s</wsaa:in0>
                    </wsaa:loginCms>
                  </soapenv:Body>
                </soapenv:Envelope>
                """.formatted(cmsBase64);

        String responseXml = soapClient.postSoap(config.getAmbiente().getWsaaUrl(), "", soapEnvelope);
        Document outerDoc = ArcaXmlHelper.parse(responseXml);
        String fault = ArcaXmlHelper.extractSoapFault(outerDoc);
        if (!fault.isBlank()) {
            boolean alreadyAuth = fault.toLowerCase().contains("alreadyauthenticated");
            if (alreadyAuth) {
                Optional<ArcaToken> existing = arcaDao.findToken(serviceName, config.getAmbiente().getCode());
                if (existing.isPresent() && existing.get().expirationTime() != null
                        && Instant.now().isBefore(existing.get().expirationTime())) {
                    return existing.get();
                }
            }
            throw new ArcaException("WSAA rechazó la autenticación (" + serviceName + "): " + fault, false);
        }

        String innerTaXml = ArcaXmlHelper.firstTextByLocalName(outerDoc, "loginCmsReturn");
        if (innerTaXml.isBlank()) {
            throw new ArcaException("WSAA no devolvió el ticket de acceso esperado.", true);
        }

        Document taDoc = ArcaXmlHelper.parse(innerTaXml);
        String token = ArcaXmlHelper.firstTextByLocalName(taDoc, "token");
        String sign = ArcaXmlHelper.firstTextByLocalName(taDoc, "sign");
        String genStr = ArcaXmlHelper.firstTextByLocalName(taDoc, "generationTime");
        String expStr = ArcaXmlHelper.firstTextByLocalName(taDoc, "expirationTime");

        if (token.isBlank() || sign.isBlank()) {
            throw new ArcaException("WSAA devolvió credenciales vacías.", false);
        }

        Instant parsedGen = parseInstantOrDefault(genStr, Instant.now());
        Instant parsedExp = parseInstantOrDefault(expStr, Instant.now().plus(12, ChronoUnit.HOURS));

        ArcaToken arcaToken = new ArcaToken(
                serviceName,
                config.getAmbiente().getCode(),
                token,
                sign,
                parsedGen,
                parsedExp
        );
        arcaDao.saveToken(arcaToken);
        return arcaToken;
    }

    private Instant parseInstantOrDefault(String isoText, Instant fallback) {
        if (isoText == null || isoText.isBlank()) {
            return fallback;
        }
        try {
            return OffsetDateTime.parse(isoText).toInstant();
        } catch (Exception ignored) {
            return fallback;
        }
    }
}
