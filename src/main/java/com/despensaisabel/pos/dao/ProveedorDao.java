package com.despensaisabel.pos.dao;

import com.despensaisabel.pos.model.Proveedor;

import java.util.List;

public interface ProveedorDao {

    List<Proveedor> findAll();

    void save(Proveedor proveedor);

    void deleteById(int id);
}
