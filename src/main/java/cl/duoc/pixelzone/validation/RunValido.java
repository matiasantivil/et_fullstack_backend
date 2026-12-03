package cl.duoc.pixelzone.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.*;

/** Valida un RUN chileno sin puntos ni guion (7 a 9 caracteres) con dígito verificador módulo 11. */
@Documented
@Constraint(validatedBy = RunValidoValidator.class)
@Target({ElementType.FIELD, ElementType.PARAMETER})
@Retention(RetentionPolicy.RUNTIME)
public @interface RunValido {
    String message() default "El RUN no es válido";
    Class<?>[] groups() default {};
    Class<? extends Payload>[] payload() default {};
}
