package com.campus.lowcarbon.util;

import com.campus.lowcarbon.exception.ServiceException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ValidationUtilsTest {

    @Test
    void validUsernameShouldPass() {
        assertEquals("user_123", ValidationUtils.validateUsername("user_123"));
    }

    @Test
    void tooShortUsernameShouldFail() {
        assertThrows(ServiceException.class, () -> ValidationUtils.validateUsername("ab"));
    }

    @Test
    void usernameWithIllegalCharShouldFail() {
        assertThrows(ServiceException.class, () -> ValidationUtils.validateUsername("user name"));
        assertThrows(ServiceException.class, () -> ValidationUtils.validateUsername("中文名"));
    }

    @Test
    void shortPasswordShouldFail() {
        assertThrows(ServiceException.class, () -> ValidationUtils.validatePassword("12345"));
    }

    @Test
    void validPasswordShouldPass() {
        assertEquals("123456", ValidationUtils.validatePassword("123456"));
    }

    @Test
    void negativePriceShouldFail() {
        assertThrows(ServiceException.class, () -> ValidationUtils.validatePrice(-1.0));
    }

    @Test
    void validPriceShouldPass() {
        assertEquals(0.0, ValidationUtils.validatePrice(0.0));
        assertEquals(99.5, ValidationUtils.validatePrice(99.5));
    }

    @Test
    void blankItemNameShouldFail() {
        assertThrows(ServiceException.class, () -> ValidationUtils.validateItemName("   "));
    }

    @Test
    void nullDescriptionShouldReturnEmpty() {
        assertEquals("", ValidationUtils.validateDescription(null));
    }

    @Test
    void invalidIdShouldFail() {
        assertThrows(ServiceException.class, () -> ValidationUtils.validateId(0));
        assertThrows(ServiceException.class, () -> ValidationUtils.validateId(-3));
    }

    @Test
    void validIdShouldPass() {
        assertDoesNotThrow(() -> ValidationUtils.validateId(1));
    }
}
