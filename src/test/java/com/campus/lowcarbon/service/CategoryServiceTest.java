package com.campus.lowcarbon.service;

import com.campus.lowcarbon.TestDatabase;
import com.campus.lowcarbon.exception.ServiceException;
import com.campus.lowcarbon.model.Category;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CategoryServiceTest {

    private CategoryService categoryService;

    @BeforeEach
    void setUp() throws Exception {
        TestDatabase.setUpFreshDatabase();
        categoryService = new CategoryService();
    }

    @AfterEach
    void tearDown() {
        TestDatabase.tearDown();
    }

    @Test
    void listAllShouldReturnDefaultCategories() {
        List<Category> categories = categoryService.listAll();
        assertEquals(5, categories.size());
    }

    @Test
    void addShouldSucceed() {
        Category category = categoryService.add("BOOK", "图书");
        assertNotNull(category.getId());
        assertEquals("BOOK", category.getName());
    }

    @Test
    void addDuplicateShouldFail() {
        assertThrows(ServiceException.class, () -> categoryService.add("TEXTBOOK", "重复"));
    }

    @Test
    void addBlankNameShouldFail() {
        assertThrows(ServiceException.class, () -> categoryService.add("  ", "空白"));
    }

    @Test
    void removeShouldSucceed() {
        Category category = categoryService.add("BOOK", "图书");
        categoryService.remove(category.getId());
        assertEquals(5, categoryService.listAll().size());
    }

    @Test
    void removeNonExistentShouldFail() {
        assertThrows(ServiceException.class, () -> categoryService.remove(9999L));
    }
}
