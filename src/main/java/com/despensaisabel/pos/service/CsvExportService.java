package com.despensaisabel.pos.service;

import com.despensaisabel.pos.model.Client;
import com.despensaisabel.pos.model.Product;
import com.despensaisabel.pos.model.Venta;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

public class CsvExportService {

    private static final String UTF8_BOM = "\uFEFF";

    public void exportProducts(List<Product> products, Path destination) {
        StringBuilder sb = new StringBuilder(UTF8_BOM);
        sb.append("ID;CodigoInterno;CodigoBarras;Nombre;Categoria;Marca;Unidad;Stock;StockMinimo;Costo;PrecioVenta\n");
        for (Product p : products) {
            sb.append(p.getId()).append(';')
                    .append(escape(p.getInternalCode())).append(';')
                    .append(escape(p.getBarcode())).append(';')
                    .append(escape(p.getName())).append(';')
                    .append(escape(p.getCategoryName())).append(';')
                    .append(escape(p.getBrandName())).append(';')
                    .append(escape(p.getUnitType())).append(';')
                    .append(p.getStockDisplay()).append(';')
                    .append(p.getMinStockDisplay()).append(';')
                    .append(p.getCostPrice()).append(';')
                    .append(p.getSalePrice()).append('\n');
        }
        writeCsv(sb.toString(), destination);
    }

    public void exportSales(List<Venta> ventas, Path destination) {
        StringBuilder sb = new StringBuilder(UTF8_BOM);
        sb.append("Factura;Fecha;Cliente;MetodoPago;Subtotal;Descuento;Recargo;Total;Estado;Productos\n");
        for (Venta v : ventas) {
            sb.append(escape(v.getInvoiceNumber())).append(';')
                    .append(escape(v.getFechaFormatted())).append(';')
                    .append(escape(v.getCliente())).append(';')
                    .append(escape(v.getMetodoPago())).append(';')
                    .append(v.getSubtotal()).append(';')
                    .append(v.getDescuento()).append(';')
                    .append(v.getRecargo()).append(';')
                    .append(v.getTotal()).append(';')
                    .append(escape(v.getEstado())).append(';')
                    .append(escape(v.getProductosResumen())).append('\n');
        }
        writeCsv(sb.toString(), destination);
    }

    public void exportClients(List<Client> clients, Path destination) {
        StringBuilder sb = new StringBuilder(UTF8_BOM);
        sb.append("ID;Nombre;Telefono;Compras;DeudaTotal;FechaRegistro\n");
        for (Client c : clients) {
            sb.append(c.getId()).append(';')
                    .append(escape(c.getNombre())).append(';')
                    .append(escape(c.getTelefono())).append(';')
                    .append(c.getTotalCompras()).append(';')
                    .append(c.getDeudaTotal()).append(';')
                    .append(escape(c.getFechaRegistroFormatted())).append('\n');
        }
        writeCsv(sb.toString(), destination);
    }

    private String escape(String value) {
        if (value == null) {
            return "";
        }
        if (value.contains(";") || value.contains("\"") || value.contains("\n")) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
    }

    private void writeCsv(String content, Path destination) {
        try {
            Files.writeString(destination, content, StandardCharsets.UTF_8);
        } catch (IOException ex) {
            throw new ServiceException("Error al exportar CSV: " + ex.getMessage(), ex);
        }
    }
}
