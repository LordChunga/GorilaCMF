package com.despensaisabel.pos.dao;

import com.despensaisabel.pos.model.CajaCierre;
import com.despensaisabel.pos.model.CajaMovimiento;
import com.despensaisabel.pos.model.CajaResumenDia;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface CajaDiariaDao {

    Optional<BigDecimal> findMontoInicial(LocalDate fecha);

    void saveMontoInicial(LocalDate fecha, BigDecimal monto);

    BigDecimal getTotalVentasEfectivo(LocalDate fecha);

    void addMovimiento(CajaMovimiento movimiento);

    List<CajaMovimiento> findMovimientosByDate(LocalDate fecha);

    CajaResumenDia getResumenDia(LocalDate fecha);

    void saveCierre(CajaCierre cierre);

    List<CajaCierre> findHistorialCierres();
}
