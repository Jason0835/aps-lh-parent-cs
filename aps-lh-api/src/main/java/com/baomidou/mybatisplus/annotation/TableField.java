package com.baomidou.mybatisplus.annotation;

import org.apache.ibatis.type.JdbcType;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Minimal stub for compilation only.
 */
@Retention(RetentionPolicy.RUNTIME)
@Target({ElementType.FIELD, ElementType.METHOD})
public @interface TableField {
    String value() default "";

    boolean exist() default true;

    FieldFill fill() default FieldFill.INSERT;

    JdbcType jdbcType() default JdbcType.OTHER;

    FieldStrategy updateStrategy() default FieldStrategy.IGNORED;
}

