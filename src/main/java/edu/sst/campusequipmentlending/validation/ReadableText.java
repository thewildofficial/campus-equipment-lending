package edu.sst.campusequipmentlending.validation;

import jakarta.validation.Constraint;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import jakarta.validation.Payload;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/** Measures stripped text. Null is allowed for omitted PATCH fields. */
@Constraint(validatedBy = ReadableText.Validator.class)
@Target({ElementType.FIELD, ElementType.PARAMETER, ElementType.TYPE_USE})
@Retention(RetentionPolicy.RUNTIME)
public @interface ReadableText {
    int min() default 1;
    int max();
    String message() default "must contain visible text and be {min} to {max} characters after trimming";
    Class<?>[] groups() default {};
    Class<? extends Payload>[] payload() default {};

    class Validator implements ConstraintValidator<ReadableText, String> {
        private int min;
        private int max;

        @Override
        public void initialize(ReadableText rule) {
            min = rule.min();
            max = rule.max();
        }

        @Override
        public boolean isValid(String value, ConstraintValidatorContext context) {
            if (value == null) {
                return true;
            }
            String text = value.strip();
            // PostgreSQL cannot store NUL or unpaired surrogates.
            return text.length() >= min && text.length() <= max
                    && text.codePoints().noneMatch(c -> c == 0 || Character.getType(c) == Character.SURROGATE)
                    && text.codePoints().anyMatch(c -> !Character.isSpaceChar(c) && !Character.isISOControl(c));
        }
    }
}
