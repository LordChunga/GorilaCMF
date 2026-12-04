package com.despensaisabel.pos.service;

import com.despensaisabel.pos.dao.ProveedorDao;
import com.despensaisabel.pos.model.Proveedor;

import java.util.List;

public class ProveedorService {

    private final ProveedorDao proveedorDao;

    public ProveedorService(ProveedorDao proveedorDao) {
        this.proveedorDao = proveedorDao;
    }

    public List<Proveedor> getAll() {
        return proveedorDao.findAll();
    }

    public void save(Proveedor proveedor) {
        if (proveedor == null || proveedor.getNombre().isBlank()) {
            throw new ServiceException("El nombre del proveedor es obligatorio.");
        }
        proveedor.setNombre(proveedor.getNombre().trim());
        proveedor.setTelefono(proveedor.getTelefono().trim());
        proveedor.setEmail(proveedor.getEmail().trim());
        proveedor.setNotas(proveedor.getNotas().trim());
        proveedorDao.save(proveedor);
    }

    public void delete(int id) {
        if (id <= 0) {
            throw new ServiceException("Proveedor inválido.");
        }
        proveedorDao.deleteById(id);
    }
}
