package com.ruoyi.common.core.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Minimal stub for compilation only.
 * <p>
 * The real project should depend on the actual Excel annotation artifact.
 * </p>
 */
@Retention(RetentionPolicy.RUNTIME)
@Target({ElementType.FIELD, ElementType.METHOD})
public @interface Excel {
    String name() default "";

    String dictType() default "";

    boolean required() default false;

    boolean digits() default false;

    int min() default 0;

    int max() default 0;

    int maxLength() default 0;

    int sort() default 0;

    int width() default 0;

    String dateFormat() default "";

    ColumnType cellType() default ColumnType.STRING;

    enum ColumnType {
        STRING,
        NUMERIC
    }
}

