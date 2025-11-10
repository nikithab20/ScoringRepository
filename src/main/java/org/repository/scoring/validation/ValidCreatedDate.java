package org.repository.scoring.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import java.lang.annotation.*;

@Documented
@Constraint(validatedBy = DateValidator.class)
@Target({ ElementType.PARAMETER, ElementType.FIELD })
@Retention(RetentionPolicy.RUNTIME)
public @interface ValidCreatedDate {
    String message() default "Date cannot be in the future.";
    Class<?>[] groups() default {};
    Class<? extends Payload>[] payload() default {};
}
