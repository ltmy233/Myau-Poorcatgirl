package poorcatgirl.fv.host.config;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Reconstruction stub. Marks a field as a persisted setting in the host client.
 * The real annotation lives inside the meowtils loader, which is not part of
 * this extension archive.
 */
@Retention(RetentionPolicy.RUNTIME)
@Target({ElementType.FIELD})
public @interface Config {
    String value() default "";

    String name() default "";

    String comment() default "";
}
