package ir.naiolix.networkcore.libraries.command.annotation;

import ir.naiolix.networkcore.libraries.command.SenderType;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.TYPE)
public @interface CommandSpec {

    String name();

    String[] aliases() default {};

    String permission() default "";

    String description();

    SenderType[] senderTypes() default {SenderType.ALL};
}
