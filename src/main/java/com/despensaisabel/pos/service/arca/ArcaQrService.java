package com.despensaisabel.pos.service.arca;

import com.despensaisabel.pos.model.ArcaConfig;
import com.despensaisabel.pos.model.Venta;
import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import javafx.scene.image.PixelWriter;
import javafx.scene.image.WritableImage;
import javafx.scene.paint.Color;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Base64;
import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;

public class ArcaQrService {

    private static final String ARCA_QR_BASE = "https://www.arca.gob.ar/fe/qr/?p=";
    private static final DateTimeFormatter ISO_DATE = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    public String buildQrUrl(ArcaConfig config, Venta venta) {
        if (config == null || venta == null || !venta.hasCae()) {
            return "";
        }
        long cuitEmisor = CuitValidator.toLong(config.getCuitEmisor());
        if (cuitEmisor <= 0) {
            return "";
        }

        LocalDate fecha = venta.getFecha() != null ? venta.getFecha().toLocalDate() : LocalDate.now();
        BigDecimal importe = venta.getTotal() != null
                ? venta.getTotal().setScale(2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        long docNro = CuitValidator.toLong(venta.getDocNroReceptor());
        long codAut = CuitValidator.toLong(venta.getCae());

        String json = String.format(
                Locale.US,
                "{\"ver\":1,\"fecha\":\"%s\",\"cuit\":%d,\"ptoVta\":%d,\"tipoCmp\":%d,\"nroCmp\":%d,\"importe\":%.2f,\"moneda\":\"PES\",\"ctz\":1,\"tipoDocRec\":%d,\"nroDocRec\":%d,\"tipoCodAut\":\"E\",\"codAut\":%d}",
                fecha.format(ISO_DATE),
                cuitEmisor,
                venta.getPtoVta(),
                venta.getCbteTipo(),
                venta.getCbteNro(),
                importe,
                venta.getDocTipoReceptor(),
                docNro,
                codAut
        );

        String encoded = Base64.getEncoder().encodeToString(json.getBytes(StandardCharsets.UTF_8));
        return ARCA_QR_BASE + encoded;
    }

    public WritableImage generateQrImage(String qrUrl, int sizePx) {
        if (qrUrl == null || qrUrl.isBlank()) {
            return null;
        }
        try {
            Map<EncodeHintType, Object> hints = new EnumMap<>(EncodeHintType.class);
            hints.put(EncodeHintType.CHARACTER_SET, "UTF-8");
            hints.put(EncodeHintType.MARGIN, 1);

            QRCodeWriter writer = new QRCodeWriter();
            BitMatrix matrix = writer.encode(qrUrl, BarcodeFormat.QR_CODE, sizePx, sizePx, hints);

            WritableImage image = new WritableImage(sizePx, sizePx);
            PixelWriter pw = image.getPixelWriter();
            for (int y = 0; y < sizePx; y++) {
                for (int x = 0; x < sizePx; x++) {
                    pw.setColor(x, y, matrix.get(x, y) ? Color.BLACK : Color.WHITE);
                }
            }
            return image;
        } catch (Exception ex) {
            return null;
        }
    }
}
