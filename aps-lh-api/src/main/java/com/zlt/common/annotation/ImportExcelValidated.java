package com.zlt.common.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Minimal stub for compilation only.
 * <p>
 * The real project should provide actual validation/import logic.
 * </p>
 */
@Retention(RetentionPolicy.RUNTIME)
@Target({ElementType.FIELD, ElementType.METHOD})
public @interface ImportExcelValidated {
    boolean required() default false;

    boolean digits() default false;

    boolean number() default false;

    boolean date() default false;

    boolean isCode() default false;

    int min() default 0;

    int max() default 0;

    int maxLength() default 0;
}

