package com.campus.lowcarbon.dao;

import com.campus.lowcarbon.model.Category;

import java.util.List;
import java.util.Optional;

/**
 * 物品分类数据访问接口。
 */
public interface CategoryDao {

    Category insert(Category category);

    Optional<Category> findById(long id);

    Optional<Category> findByName(String name);

    List<Category> findAll();

    boolean deleteById(long id);

    boolean existsByName(String name);
}
