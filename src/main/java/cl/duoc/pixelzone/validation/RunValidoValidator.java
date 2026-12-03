package cl.duoc.pixelzone.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class RunValidoValidator implements ConstraintValidator<RunValido, String> {

    @Override
    public boolean isValid(String valor, ConstraintValidatorContext ctx) {
        if (valor == null || valor.isBlank()) return true; // @NotBlank se encarga del requerido
        return esRunValido(valor);
    }

    public static boolean esRunValido(String valor) {
        String run = valor.trim().toUpperCase();
        if (!run.matches("^\\d{6,8}[\\dK]$")) return false;
        String cuerpo = run.substring(0, run.length() - 1);
        char dv = run.charAt(run.length() - 1);
        return calcularDv(cuerpo) == dv;
    }

    public static char calcularDv(String cuerpo) {
        int suma = 0;
        int multiplicador = 2;
        for (int i = cuerpo.length() - 1; i >= 0; i--) {
            suma += Character.getNumericValue(cuerpo.charAt(i)) * multiplicador;
            multiplicador = multiplicador == 7 ? 2 : multiplicador + 1;
        }
        int resto = 11 - (suma % 11);
        if (resto == 11) return '0';
        if (resto == 10) return 'K';
        return Character.forDigit(resto, 10);
    }
}
