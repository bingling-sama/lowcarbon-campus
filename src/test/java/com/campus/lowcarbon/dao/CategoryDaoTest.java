package com.campus.lowcarbon.dao;

import com.campus.lowcarbon.TestDatabase;
import com.campus.lowcarbon.model.Category;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CategoryDaoTest {

    private CategoryDao categoryDao;

    @BeforeEach
    void setUp() throws Exception {
        TestDatabase.setUpFreshDatabase();
        categoryDao = DaoFactory.getCategoryDao();
    }

    @AfterEach
    void tearDown() {
        TestDatabase.tearDown();
    }

    @Test
    void insertShouldReturnCategoryWithId() {
        Category c = categoryDao.insert(Category.create("BOOK", "图书"));
        assertNotNull(c.getId());
        assertEquals("BOOK", c.getName());
    }

    @Test
    void findByIdShouldWork() {
        Category c = categoryDao.insert(Category.create("BOOK", "图书"));
        assertTrue(categoryDao.findById(c.getId()).isPresent());
    }

    @Test
    void findByNameShouldWork() {
        categoryDao.insert(Category.create("BOOK", "图书"));
        assertTrue(categoryDao.findByName("BOOK").isPresent());
        assertFalse(categoryDao.findByName("NOPE").isPresent());
    }

    @Test
    void findAllShouldReturnDefaults() {
        assertEquals(5, categoryDao.findAll().size());
    }

    @Test
    void existsByNameShouldWork() {
        assertTrue(categoryDao.existsByName("TEXTBOOK"));
        assertFalse(categoryDao.existsByName("BOOK"));
    }

    @Test
    void deleteByIdShouldWork() {
        Category c = categoryDao.insert(Category.create("BOOK", "图书"));
        assertTrue(categoryDao.deleteById(c.getId()));
        assertFalse(categoryDao.findById(c.getId()).isPresent());
    }
}
