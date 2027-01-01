package poorcatgirl.fv.host.event.api;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Reconstruction stub. Marks a method as an event listener for the host client
 * event bus. The real annotation lives inside the meowtils loader.
 */
@Retention(RetentionPolicy.RUNTIME)
@Target({ElementType.METHOD})
public @interface EventTarget {
    byte value() default 2;
}
