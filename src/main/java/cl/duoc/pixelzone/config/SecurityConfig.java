package cl.duoc.pixelzone.config;

import cl.duoc.pixelzone.security.JwtAuthFilter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.List;

/**
 * Seguridad de la API:
 * - Sin sesión en el servidor (stateless): cada solicitud trae su JWT.
 * - Rutas públicas: autenticación, catálogo (lectura), regiones y Swagger.
 * - ADMINISTRADOR: acceso total. VENDEDOR: lectura de productos y órdenes. CLIENTE: comprar y ver sus órdenes.
 * - @EnableMethodSecurity activa @PreAuthorize en los controladores: segunda barrera de permisos además de estas reglas por URL.
 */
@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    private static final String ADMIN = "ADMINISTRADOR";
    private static final String VENDEDOR = "VENDEDOR";
    private static final String CLIENTE = "CLIENTE";

    @Value("${app.cors.origenes}")
    private List<String> origenes;

    @Bean
    public SecurityFilterChain filtro(HttpSecurity http, JwtAuthFilter jwtAuthFilter) throws Exception {
        http
                .csrf(AbstractHttpConfigurer::disable)
                .cors(c -> c.configurationSource(cors()))
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html", "/h2-console/**").permitAll()
                        .requestMatchers("/api/v1/auth/perfil", "/api/v1/auth/password").authenticated()
                        .requestMatchers("/api/v1/auth/**").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/v1/productos/**", "/api/v1/categorias/**", "/api/v1/regiones/**").permitAll()
                        .requestMatchers("/api/v1/productos/**", "/api/v1/categorias/**").hasRole(ADMIN)
                        .requestMatchers("/api/v1/usuarios/**").hasRole(ADMIN)
                        .requestMatchers(HttpMethod.POST, "/api/v1/mensajes").permitAll()
                        .requestMatchers("/api/v1/mensajes/**").hasRole(ADMIN)
                        .requestMatchers(HttpMethod.GET, "/api/v1/ordenes/mias").authenticated()
                        .requestMatchers(HttpMethod.POST, "/api/v1/ordenes").hasAnyRole(ADMIN, CLIENTE)
                        .requestMatchers(HttpMethod.PUT, "/api/v1/ordenes/*/cancelar").authenticated()
                        .requestMatchers(HttpMethod.GET, "/api/v1/ordenes/**").hasAnyRole(ADMIN, VENDEDOR)
                        .requestMatchers("/api/v1/ordenes/**").hasRole(ADMIN)
                        // Microservicios agregados: blog, reseñas, cupones, despachos (lectura pública)
                        .requestMatchers(HttpMethod.GET, "/api/v1/blog/**", "/api/v1/resenas/producto/**",
                                "/api/v1/cupones/validar", "/api/v1/despachos/cotizar").permitAll()
                        .requestMatchers("/api/v1/blog/**", "/api/v1/cupones/**").hasRole(ADMIN)
                        .requestMatchers(HttpMethod.POST, "/api/v1/resenas/**").hasAnyRole(ADMIN, CLIENTE)
                        .requestMatchers("/api/v1/resenas/**", "/api/v1/favoritos/**", "/api/v1/carrito/**").authenticated()
                        .requestMatchers(HttpMethod.POST, "/api/v1/pagos").hasAnyRole(ADMIN, CLIENTE)
                        .requestMatchers(HttpMethod.GET, "/api/v1/pagos/orden/**").authenticated()
                        .requestMatchers(HttpMethod.GET, "/api/v1/pagos").hasAnyRole(ADMIN, VENDEDOR)
                        .requestMatchers("/api/v1/pagos/**").hasRole(ADMIN)
                        .requestMatchers(HttpMethod.GET, "/api/v1/despachos/orden/**").authenticated()
                        .requestMatchers("/api/v1/despachos/**").hasRole(ADMIN)
                        .requestMatchers("/api/v1/reportes/**").hasAnyRole(ADMIN, VENDEDOR)
                        .requestMatchers(HttpMethod.GET, "/api/v1/inventario/**").hasAnyRole(ADMIN, VENDEDOR)
                        .requestMatchers("/api/v1/inventario/**").hasRole(ADMIN)
                        .anyRequest().authenticated())
                .exceptionHandling(e -> e
                        .authenticationEntryPoint((req, res, ex) -> escribirError(res, 401, "Debes iniciar sesión o tu sesión expiró"))
                        .accessDeniedHandler((req, res, ex) -> escribirError(res, 403, "No tienes permisos para esta acción")))
                .headers(h -> h.frameOptions(f -> f.sameOrigin()))
                .addFilterBefore(jwtAuthFilter, UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }

    private static void escribirError(jakarta.servlet.http.HttpServletResponse res, int estado, String mensaje)
            throws java.io.IOException {
        res.setStatus(estado);
        res.setContentType(MediaType.APPLICATION_JSON_VALUE);
        res.setCharacterEncoding("UTF-8");
        res.getWriter().write("{\"estado\":" + estado + ",\"mensaje\":\"" + mensaje + "\"}");
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public CorsConfigurationSource cors() {
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOrigins(origenes);
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(List.of("Authorization", "Content-Type"));
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return source;
    }
}
