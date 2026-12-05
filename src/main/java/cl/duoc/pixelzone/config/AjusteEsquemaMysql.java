package cl.duoc.pixelzone.config;

import java.sql.Connection;
import javax.sql.DataSource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/**
 * Ajuste para bases MySQL creadas con una versión anterior del proyecto.
 * Hibernate creaba la columna orden.estado como ENUM nativo con solo 3 valores, y "ddl-auto=update"
 * no agrega valores nuevos. Aquí se convierte a VARCHAR(20) para aceptar ENTREGADA y CANCELADA.
 * Es idempotente: si la columna ya es VARCHAR no hace nada. En H2 no se ejecuta.
 */
@Component
@Order(0)
public class AjusteEsquemaMysql implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(AjusteEsquemaMysql.class);

    private final DataSource dataSource;
    private final JdbcTemplate jdbc;

    public AjusteEsquemaMysql(DataSource dataSource, JdbcTemplate jdbc) {
        this.dataSource = dataSource;
        this.jdbc = jdbc;
    }

    @Override
    public void run(ApplicationArguments args) {
        try {
            if (!esMysql()) {
                return;
            }
            String tipo = jdbc.queryForObject(
                    "select data_type from information_schema.columns "
                            + "where table_schema = database() and table_name = 'orden' and column_name = 'estado'",
                    String.class);
            if ("enum".equalsIgnoreCase(tipo)) {
                jdbc.execute("alter table orden modify estado varchar(20) not null");
                log.info("Columna orden.estado convertida de ENUM a VARCHAR(20)");
            }
        } catch (Exception e) {
            log.warn("No se pudo revisar el esquema de la tabla orden: {}", e.getMessage());
        }
    }

    private boolean esMysql() throws Exception {
        try (Connection conexion = dataSource.getConnection()) {
            return conexion.getMetaData().getDatabaseProductName().toLowerCase().contains("mysql");
        }
    }
}
