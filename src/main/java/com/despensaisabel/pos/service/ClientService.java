package com.despensaisabel.pos.service;

import com.despensaisabel.pos.dao.ClientDao;
import com.despensaisabel.pos.dao.VentaDao;
import com.despensaisabel.pos.model.Client;
import com.despensaisabel.pos.model.PagoCuentaCorriente;
import com.despensaisabel.pos.model.Venta;

import java.math.BigDecimal;
import java.util.List;

public class ClientService {

    private final ClientDao clientDao;
    private final VentaDao ventaDao;
    private final AuditService auditService;

    public ClientService(ClientDao clientDao, VentaDao ventaDao, AuditService auditService) {
        this.clientDao = clientDao;
        this.ventaDao = ventaDao;
        this.auditService = auditService;
    }

    public List<Client> searchClients(String searchText) {
        return clientDao.search(searchText);
    }

    public List<Client> getAllClients() {
        return clientDao.findAll();
    }

    public void saveClient(Client client) {
        if (client == null || client.getNombre().isBlank()) {
            throw new ServiceException("El nombre del cliente es obligatorio.");
        }
        client.setNombre(client.getNombre().trim());
        client.setTelefono(client.getTelefono().trim());
        clientDao.save(client);
    }

    public void deleteClient(Client client) {
        if (client == null || client.getId() <= 0) {
            throw new ServiceException("Seleccioná un cliente válido para eliminar.");
        }
        if (client.getDeudaTotal().compareTo(BigDecimal.ZERO) > 0) {
            throw new ServiceException("No se puede eliminar este cliente porque tiene una deuda pendiente.");
        }
        if (ventaDao.hasPendingSales(client.getId())) {
            throw new ServiceException("No se puede borrar este cliente porque tiene una transferencia pendiente.");
        }
        clientDao.deleteById(client.getId());
        auditService.record("CLIENTE_ELIMINADO", "Clients", "Cliente: " + client.getNombre());
    }

    public List<Venta> getPendingDebts(int clientId) {
        return ventaDao.findPendingDebtsByClientId(clientId);
    }

    public List<PagoCuentaCorriente> getPaymentHistory(int clientId) {
        return ventaDao.findPagosCuentaCorriente(clientId);
    }

    public void registerDebtPayment(Venta venta, Client client, BigDecimal amount, String metodoPago, String observaciones) {
        if (client == null || client.getId() <= 0) {
            throw new ServiceException("Cliente inválido.");
        }
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new ServiceException("Ingresá un monto de pago mayor a 0.");
        }
        if (venta != null && amount.compareTo(venta.getSaldoPendiente()) > 0) {
            throw new ServiceException("El abono supera el saldo pendiente de la factura.");
        }
        String ventaId = venta != null ? venta.getId() : null;
        String method = (metodoPago == null || metodoPago.isBlank()) ? "Efectivo" : metodoPago;
        ventaDao.registrarPagoCuentaCorriente(ventaId, client.getId(), amount, method, observaciones);
        auditService.record("PAGO_CUENTA_CORRIENTE", "Clients",
                "Cliente: " + client.getNombre() + " | Abono: $" + amount + " (" + method + ")"
                        + (venta != null ? " | Factura: " + venta.getInvoiceNumber() : ""));
    }
}
