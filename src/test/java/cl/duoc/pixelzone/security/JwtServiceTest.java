package cl.duoc.pixelzone.security;

import cl.duoc.pixelzone.model.Rol;
import cl.duoc.pixelzone.model.Usuario;
import io.jsonwebtoken.Claims;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

/** Pruebas unitarias de la generación, verificación y renovación de tokens JWT. */
class JwtServiceTest {

    private static final String SECRETO = "UGl4ZWxab25lLURTWTExMDQtY2xhdmUtc2VjcmV0YS1kZS1kZXNhcnJvbGxvLTIwMjY=";
    private static final String OTRO_SECRETO = "T3RyYS1jbGF2ZS1kZS1wcnVlYmEtcGFyYS1maXJtYXItdG9rZW5zLWZhbHNvcy0yMDI2";

    private final JwtService jwt = new JwtService(SECRETO, 15, 7);
    private final Usuario admin = Usuario.builder().correo("admin@duoc.cl").rol(Rol.ADMINISTRADOR).build();

    @Test
    void accessTokenLlevaCorreoRolYTipo() {
        Optional<Claims> claims = jwt.validar(jwt.generarAccessToken(admin), JwtService.TIPO_ACCESS);

        assertThat(claims).isPresent();
        assertThat(claims.get().getSubject()).isEqualTo("admin@duoc.cl");
        assertThat(claims.get().get("rol", String.class)).isEqualTo("ADMINISTRADOR");
        assertThat(claims.get().get("tipo", String.class)).isEqualTo("access");
    }

    @Test
    void accessTokenDuraQuinceMinutosYRefreshSieteDias() {
        Claims access = jwt.validar(jwt.generarAccessToken(admin), JwtService.TIPO_ACCESS).orElseThrow();
        Claims refresh = jwt.validar(jwt.generarRefreshToken(admin), JwtService.TIPO_REFRESH).orElseThrow();

        long segundosAccess = (access.getExpiration().getTime() - access.getIssuedAt().getTime()) / 1000;
        long segundosRefresh = (refresh.getExpiration().getTime() - refresh.getIssuedAt().getTime()) / 1000;
        assertThat(segundosAccess).isEqualTo(15 * 60).isEqualTo(jwt.segundosAccess());
        assertThat(segundosRefresh).isEqualTo(7 * 24 * 60 * 60);
    }

    @Test
    void noSeAceptaUnTokenDeOtroTipo() {
        assertThat(jwt.validar(jwt.generarRefreshToken(admin), JwtService.TIPO_ACCESS)).isEmpty();
        assertThat(jwt.validar(jwt.generarAccessToken(admin), JwtService.TIPO_REFRESH)).isEmpty();
    }

    @Test
    void rechazaTokenAlteradoFirmadoConOtraClaveOMalFormado() {
        String token = jwt.generarAccessToken(admin);
        String alterado = token.substring(0, token.length() - 3) + (token.endsWith("AAA") ? "BBB" : "AAA");
        String deOtraClave = new JwtService(OTRO_SECRETO, 15, 7).generarAccessToken(admin);

        assertThat(jwt.validar(alterado, JwtService.TIPO_ACCESS)).isEmpty();
        assertThat(jwt.validar(deOtraClave, JwtService.TIPO_ACCESS)).isEmpty();
        assertThat(jwt.validar("no-es-un-jwt", JwtService.TIPO_ACCESS)).isEmpty();
        assertThat(jwt.validar("", JwtService.TIPO_ACCESS)).isEmpty();
    }

    @Test
    void rechazaTokenVencido() {
        JwtService sinVigencia = new JwtService(SECRETO, -1, 7);
        assertThat(jwt.validar(sinVigencia.generarAccessToken(admin), JwtService.TIPO_ACCESS)).isEmpty();
    }
}
