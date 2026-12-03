package cl.duoc.pixelzone;

import cl.duoc.pixelzone.validation.RunValidoValidator;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class RunValidoValidatorTest {

    @Test
    void aceptaRunConDigitoVerificadorCorrecto() {
        assertTrue(RunValidoValidator.esRunValido("123456785"));
        assertTrue(RunValidoValidator.esRunValido("190110222"));
    }

    @Test
    void rechazaDigitoIncorrectoYFormatoConPuntos() {
        assertFalse(RunValidoValidator.esRunValido("123456780"));
        assertFalse(RunValidoValidator.esRunValido("12.345.678-5"));
        assertFalse(RunValidoValidator.esRunValido("12345"));
    }

    @Test
    void calculaDigitoK() {
        assertEquals('K', RunValidoValidator.calcularDv("10000013"));
    }
}
