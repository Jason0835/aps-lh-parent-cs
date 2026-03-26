package io.swagger.annotations;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Minimal stub for compilation only.
 * <p>
 * The real project should depend on the actual swagger-annotations artifact.
 * </p>
 */
@Retention(RetentionPolicy.RUNTIME)
@Target({ElementType.FIELD, ElementType.METHOD})
public @interface ApiModelProperty {
    String value() default "";

    String name() default "";

    boolean required() default false;

    String notes() default "";
}

