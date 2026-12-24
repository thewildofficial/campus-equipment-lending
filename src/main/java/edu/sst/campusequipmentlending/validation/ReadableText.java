package edu.sst.campusequipmentlending.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import jakarta.validation.ReportAsSingleViolation;
import jakarta.validation.constraints.Pattern;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Text with at least one visible character and nothing PostgreSQL cannot store
 * (NUL characters and unpaired surrogates would otherwise surface as a 500).
 * Null passes, so PATCH fields can be omitted; add {@code @NotNull} where a value is required.
 */
@Pattern(regexp = "(?sU)[^\\x00\\p{Cs}]*[^\\s\\p{Cntrl}\\p{Cs}][^\\x00\\p{Cs}]*")
@ReportAsSingleViolation
@Constraint(validatedBy = {})
@Target({ElementType.FIELD, ElementType.PARAMETER, ElementType.TYPE_USE})
@Retention(RetentionPolicy.RUNTIME)
public @interface ReadableText {

    String message() default "must not be blank or contain invalid characters";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
