package com.campus.lowcarbon.service;

import com.campus.lowcarbon.dao.CategoryDao;
import com.campus.lowcarbon.dao.DaoFactory;
import com.campus.lowcarbon.exception.ServiceException;
import com.campus.lowcarbon.model.Category;
import com.campus.lowcarbon.util.ValidationUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.Objects;

/**
 * 物品分类维护业务模块（管理员）。
 */
public class CategoryService {

    private static final Logger log = LoggerFactory.getLogger(CategoryService.class);

    private final CategoryDao categoryDao;

    public CategoryService() {
        this(DaoFactory.getCategoryDao());
    }

    public CategoryService(CategoryDao categoryDao) {
        this.categoryDao = Objects.requireNonNull(categoryDao, "categoryDao不能为空");
    }

    public Category add(String name, String description) {
        String n = ValidationUtils.requireNotBlank(name, "分类名称");
        if (n.length() > 30) {
            throw new ServiceException("分类名称不能超过30个字符");
        }
        if (categoryDao.existsByName(n)) {
            throw new ServiceException("分类已存在");
        }
        String d = description == null ? "" : description.trim();
        Category category = categoryDao.insert(Category.create(n, d));
        log.info("新增分类 id={}, name={}", category.getId(), n);
        return category;
    }

    public void remove(long categoryId) {
        ValidationUtils.validateId(categoryId);
        Category category = categoryDao.findById(categoryId)
                .orElseThrow(() -> new ServiceException("分类不存在"));
        categoryDao.deleteById(categoryId);
        log.info("删除分类 id={}, name={}", categoryId, category.getName());
    }

    public List<Category> listAll() {
        return categoryDao.findAll();
    }
}
