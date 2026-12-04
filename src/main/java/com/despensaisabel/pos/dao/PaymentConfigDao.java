package com.despensaisabel.pos.dao;

import com.despensaisabel.pos.model.PaymentMethodConfig;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

public interface PaymentConfigDao {

    List<PaymentMethodConfig> findAll();

    Map<String, BigDecimal> getRecargoMap();

    void saveAll(Map<String, BigDecimal> recargos);
}
