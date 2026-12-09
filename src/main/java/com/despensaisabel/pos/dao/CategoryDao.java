package com.despensaisabel.pos.dao;

import com.despensaisabel.pos.model.Category;

import java.util.List;

public interface CategoryDao {

    List<Category> findAll();

    Category findOrCreateByName(String name);

    void deleteById(int categoryId);
}
