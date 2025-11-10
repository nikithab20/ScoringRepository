package org.repository.scoring.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;

public class DateValidator implements ConstraintValidator<ValidCreatedDate, String> {
    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ISO_LOCAL_DATE;

    @Override
    public boolean isValid(String value, ConstraintValidatorContext context) {
        if (value == null || value.isBlank()) return false;

        try {
            LocalDate date = LocalDate.parse(value, FORMATTER);
            // If date is in the future, using default message from annotation
            return !date.isAfter(LocalDate.now());
        } catch (DateTimeParseException e) {
            // For format errors, created a custom message
            context.disableDefaultConstraintViolation();
            context.buildConstraintViolationWithTemplate("Invalid Date Format. Must be a valid YYYY-MM-DD format.").addConstraintViolation();
            return false;
        }
    }
}
