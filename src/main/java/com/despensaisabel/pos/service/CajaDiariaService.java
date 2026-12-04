package com.despensaisabel.pos.service;

import com.despensaisabel.pos.dao.CajaDiariaDao;
import com.despensaisabel.pos.model.CajaCierre;
import com.despensaisabel.pos.model.CajaMovimiento;
import com.despensaisabel.pos.model.CajaResumenDia;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public class CajaDiariaService {

    private final CajaDiariaDao cajaDiariaDao;
    private final AuditService auditService;

    public CajaDiariaService(CajaDiariaDao cajaDiariaDao, AuditService auditService) {
        this.cajaDiariaDao = cajaDiariaDao;
        this.auditService = auditService;
    }

    public Optional<BigDecimal> getMontoInicialHoy() {
        return cajaDiariaDao.findMontoInicial(LocalDate.now());
    }

    public void saveMontoInicialHoy(BigDecimal monto) {
        if (monto == null || monto.compareTo(BigDecimal.ZERO) < 0) {
            throw new ServiceException("Ingresá un monto válido mayor o igual a 0.");
        }
        cajaDiariaDao.saveMontoInicial(LocalDate.now(), monto);
        auditService.record("CAJA_INICIAL_MODIFICADA", "CajaDiaria", "Monto inicial del día: $" + monto);
    }

    public BigDecimal getCajaActualTotalHoy() {
        return cajaDiariaDao.getResumenDia(LocalDate.now()).getEfectivoEsperado();
    }

    public CajaResumenDia getResumenHoy() {
        return cajaDiariaDao.getResumenDia(LocalDate.now());
    }

    public void addMovimiento(String tipo, String concepto, BigDecimal monto) {
        if (concepto == null || concepto.isBlank()) {
            throw new ServiceException("Ingresá un concepto para el movimiento.");
        }
        if (monto == null || monto.compareTo(BigDecimal.ZERO) <= 0) {
            throw new ServiceException("El monto del movimiento debe ser mayor a 0.");
        }
        String normalizedTipo = "Ingreso".equalsIgnoreCase(tipo) ? "Ingreso" : "Egreso";
        CajaMovimiento mov = new CajaMovimiento();
        mov.setTipo(normalizedTipo);
        mov.setConcepto(concepto.trim());
        mov.setMonto(monto);
        mov.setUsuario("Isabel");
        cajaDiariaDao.addMovimiento(mov);
        auditService.record("CAJA_MOVIMIENTO", "CajaMovimientos", normalizedTipo + ": " + concepto.trim() + " ($" + monto + ")");
    }

    public List<CajaMovimiento> getMovimientosHoy() {
        return cajaDiariaDao.findMovimientosByDate(LocalDate.now());
    }

    public CajaCierre registrarCierreHoy(BigDecimal efectivoContado, String observaciones) {
        if (efectivoContado == null || efectivoContado.compareTo(BigDecimal.ZERO) < 0) {
            throw new ServiceException("Ingresá un efectivo contado válido (>= 0).");
        }
        LocalDate today = LocalDate.now();
        CajaResumenDia resumen = cajaDiariaDao.getResumenDia(today);
        BigDecimal esperado = resumen.getEfectivoEsperado();
        BigDecimal diferencia = efectivoContado.subtract(esperado);

        CajaCierre cierre = new CajaCierre();
        cierre.setFecha(today);
        cierre.setMontoInicial(resumen.montoInicial());
        cierre.setVentasEfectivo(resumen.ventasEfectivo());
        cierre.setVentasOtrosMedios(resumen.ventasOtrosMedios());
        cierre.setTotalIngresos(resumen.totalIngresos());
        cierre.setTotalEgresos(resumen.totalEgresos());
        cierre.setEfectivoEsperado(esperado);
        cierre.setEfectivoContado(efectivoContado);
        cierre.setDiferencia(diferencia);
        cierre.setObservaciones(observaciones != null ? observaciones.trim() : "");

        cajaDiariaDao.saveCierre(cierre);
        auditService.record("CAJA_CIERRE_Z", "CajaCierres",
                "Esperado: $" + esperado + " | Contado: $" + efectivoContado + " | Diferencia: $" + diferencia);
        return cierre;
    }

    public List<CajaCierre> getHistorialCierres() {
        return cajaDiariaDao.findHistorialCierres();
    }
}
