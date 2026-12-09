package com.despensaisabel.pos.service;

import com.despensaisabel.pos.dao.CategoryDao;
import com.despensaisabel.pos.model.Category;

import java.util.List;

public class CategoryService {

    private final CategoryDao categoryDao;

    public CategoryService(CategoryDao categoryDao) {
        this.categoryDao = categoryDao;
    }

    public List<Category> getAllCategories() {
        return categoryDao.findAll();
    }

    public Category createCategory(String name) {
        if (name == null || name.isBlank()) {
            throw new ServiceException("Ingresá un nombre para la categoría.");
        }
        return categoryDao.findOrCreateByName(name.trim());
    }

    public void deleteCategory(int categoryId) {
        if (categoryId <= 0) {
            throw new ServiceException("Seleccioná una categoría válida para eliminar.");
        }
        categoryDao.deleteById(categoryId);
    }
}
