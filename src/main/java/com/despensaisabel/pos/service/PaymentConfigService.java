package com.despensaisabel.pos.service;

import com.despensaisabel.pos.dao.PaymentConfigDao;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Collectors;

public class PaymentConfigService {

    private static final BigDecimal MAX_PERCENT = new BigDecimal("200");

    private final PaymentConfigDao paymentConfigDao;
    private final AuditService auditService;

    public PaymentConfigService(PaymentConfigDao paymentConfigDao, AuditService auditService) {
        this.paymentConfigDao = paymentConfigDao;
        this.auditService = auditService;
    }

    public Map<String, BigDecimal> getRecargoMap() {
        return paymentConfigDao.getRecargoMap();
    }

    public void saveRecargos(Map<String, BigDecimal> rawRecargos) {
        Map<String, BigDecimal> validated = new LinkedHashMap<>();
        for (Map.Entry<String, BigDecimal> entry : rawRecargos.entrySet()) {
            BigDecimal val = entry.getValue() != null ? entry.getValue() : BigDecimal.ZERO;
            if (val.compareTo(BigDecimal.ZERO) < 0 || val.compareTo(MAX_PERCENT) > 0) {
                throw new ServiceException("El interés para " + entry.getKey() + " debe estar entre 0% y 200%.");
            }
            validated.put(entry.getKey(), val.setScale(2, RoundingMode.HALF_UP));
        }
        paymentConfigDao.saveAll(validated);

        String summary = validated.entrySet().stream()
                .filter(e -> e.getValue().compareTo(BigDecimal.ZERO) > 0)
                .map(e -> e.getKey() + ": " + e.getValue().stripTrailingZeros().toPlainString() + "%")
                .collect(Collectors.joining(", "));
        auditService.record("CONFIG_INTERESES_ACTUALIZADA", "PaymentMethodConfig",
                summary.isEmpty() ? "Todos los intereses en 0%" : summary);
    }
}
