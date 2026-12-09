package com.despensaisabel.pos.dao;

import com.despensaisabel.pos.model.Brand;

import java.util.List;

public interface BrandDao {

    List<Brand> findAll();

    Brand findOrCreateByName(String name);

    void deleteById(int brandId);
}
