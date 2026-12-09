package com.despensaisabel.pos.service;

import com.despensaisabel.pos.dao.BrandDao;
import com.despensaisabel.pos.model.Brand;

import java.util.List;

public class BrandService {

    private final BrandDao brandDao;

    public BrandService(BrandDao brandDao) {
        this.brandDao = brandDao;
    }

    public List<Brand> getAllBrands() {
        return brandDao.findAll();
    }

    public Brand createBrand(String name) {
        if (name == null || name.isBlank()) {
            throw new ServiceException("Ingresá un nombre para la marca.");
        }
        return brandDao.findOrCreateByName(name.trim());
    }

    public void deleteBrand(int brandId) {
        if (brandId <= 0) {
            throw new ServiceException("Seleccioná una marca válida para eliminar.");
        }
        brandDao.deleteById(brandId);
    }
}
