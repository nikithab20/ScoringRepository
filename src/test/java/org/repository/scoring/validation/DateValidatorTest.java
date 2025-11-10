package org.repository.scoring.validation;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;

import java.time.LocalDate;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for {@link DateValidator} ensuring correct handling of:
 *  - Valid past / present dates
 *  - Future dates (default message)
 *  - Null / blank inputs (default message)
 *  - Invalid format (custom message)
 *  - Very old historical dates
 */
class DateValidatorTest {

    private static Validator validator;

    private static final String DEFAULT_MESSAGE = "Date cannot be in the future.";
    private static final String FORMAT_MESSAGE = "Invalid Date Format. Must be a valid YYYY-MM-DD format.";

    private record TestHolder(@ValidCreatedDate String date) {}

    @BeforeAll
    static void setupValidator() {
        try (ValidatorFactory factory = Validation.buildDefaultValidatorFactory()) {
            validator = factory.getValidator();
        }
    }

    @Test
    @DisplayName("Valid date: today")
    void validToday() {
        String today = LocalDate.now().toString();
        Set<ConstraintViolation<TestHolder>> violations = validator.validate(new TestHolder(today));
        assertTrue(violations.isEmpty(), "Today should be valid");
    }

    @Test
    @DisplayName("Valid date: past date")
    void validPast() {
        String past = LocalDate.now().minusDays(30).toString();
        Set<ConstraintViolation<TestHolder>> violations = validator.validate(new TestHolder(past));
        assertTrue(violations.isEmpty(), "Past date should be valid");
    }

    @Test
    @DisplayName("Valid date: very old date")
    void validVeryOld() {
        Set<ConstraintViolation<TestHolder>> violations = validator.validate(new TestHolder("1900-01-01"));
        assertTrue(violations.isEmpty(), "Historical date should be valid");
    }

    @Test
    @DisplayName("Invalid: future date")
    void invalidFutureDate() {
        String future = LocalDate.now().plusDays(1).toString();
        Set<ConstraintViolation<TestHolder>> violations = validator.validate(new TestHolder(future));
        assertEquals(1, violations.size(), "Future date should produce one violation");
        assertEquals(DEFAULT_MESSAGE, violations.iterator().next().getMessage(), "Expected default future-date message");
    }

    @Test
    @DisplayName("Invalid: null value")
    void invalidNull() {
        Set<ConstraintViolation<TestHolder>> violations = validator.validate(new TestHolder(null));
        assertEquals(1, violations.size(), "Null should produce one violation");
        assertEquals(DEFAULT_MESSAGE, violations.iterator().next().getMessage(), "Null uses default message");
    }

    @Test
    @DisplayName("Invalid: blank value")
    void invalidBlank() {
        Set<ConstraintViolation<TestHolder>> violations = validator.validate(new TestHolder("   "));
        assertEquals(1, violations.size(), "Blank should produce one violation");
        assertEquals(DEFAULT_MESSAGE, violations.iterator().next().getMessage(), "Blank uses default message");
    }

    @Test
    @DisplayName("Invalid: bad format (month 13)")
    void invalidFormatMonth13() {
        Set<ConstraintViolation<TestHolder>> violations = validator.validate(new TestHolder("2025-13-01"));
        assertEquals(1, violations.size(), "Bad format should produce one violation");
        assertEquals(FORMAT_MESSAGE, violations.iterator().next().getMessage(), "Expected custom format message");
    }

    @Test
    @DisplayName("Invalid: bad separator")
    void invalidFormatSeparator() {
        Set<ConstraintViolation<TestHolder>> violations = validator.validate(new TestHolder("2025/01/01"));
        assertEquals(1, violations.size(), "Bad separator should produce one violation");
        assertEquals(FORMAT_MESSAGE, violations.iterator().next().getMessage(), "Expected custom format message");
    }
}

