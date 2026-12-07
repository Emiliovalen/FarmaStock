import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Repositorio de medicamentos sobre SQLite: toda la base vive en un solo archivo y no hace
 * falta instalar ningún servidor. Cada operación abre y cierra su conexión, lo que basta para
 * una aplicación de escritorio y evita dejar el archivo bloqueado.
 */
public final class RepositorioSqlite implements RepositorioMedicamentos {

    /** Versión del esquema que entiende esta aplicación. Se guarda en PRAGMA user_version. */
    static final int VERSION_ESQUEMA = 1;

    private static final String RECURSO_MIGRACION_1 = "/db/migracion_v1.sql";
    private static final String SELECT =
            "SELECT id, nombre, categoria, precio_centimos, cantidad, fecha_vencimiento FROM medicamentos";
    private static final String INSERT =
            "INSERT INTO medicamentos (id, nombre, categoria, precio_centimos, cantidad, fecha_vencimiento) "
                    + "VALUES (?, ?, ?, ?, ?, ?)";
    private static final String UPDATE =
            "UPDATE medicamentos SET nombre = ?, categoria = ?, precio_centimos = ?, cantidad = ?, "
                    + "fecha_vencimiento = ? WHERE id = ?";
    private static final String DELETE = "DELETE FROM medicamentos WHERE id = ?";

    private final String url;

    /** Abre la base (o la crea) en el archivo indicado y aplica las migraciones pendientes. */
    public RepositorioSqlite(Path archivo) {
        try {
            Class.forName("org.sqlite.JDBC");
        } catch (ClassNotFoundException e) {
            throw new PersistenciaException("Falta el driver de SQLite (sqlite-jdbc). Revisa las dependencias de Maven.", e);
        }
        this.url = "jdbc:sqlite:" + archivo.toAbsolutePath();
        migrar();
    }

    @Override
    public List<Medicamento> listar() {
        try (Connection c = conectar();
             PreparedStatement ps = c.prepareStatement(SELECT + " ORDER BY id");
             ResultSet rs = ps.executeQuery()) {
            List<Medicamento> resultado = new ArrayList<>();
            while (rs.next()) {
                resultado.add(leer(rs));
            }
            return resultado;
        } catch (SQLException e) {
            throw error("No se pudo leer el inventario", e);
        }
    }

    @Override
    public void insertar(Medicamento medicamento) {
        try (Connection c = conectar(); PreparedStatement ps = c.prepareStatement(INSERT)) {
            escribirFila(ps, medicamento);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw error("No se pudo guardar el medicamento", e);
        }
    }

    @Override
    public void actualizar(Medicamento m) {
        try (Connection c = conectar(); PreparedStatement ps = c.prepareStatement(UPDATE)) {
            ps.setString(1, m.getNombre());
            ps.setString(2, m.getCategoria());
            ps.setLong(3, aCentimos(m.getPrecio()));
            ps.setInt(4, m.getCantidad());
            ps.setString(5, m.getFechaVencimiento().toString());
            ps.setInt(6, m.getId());
            if (ps.executeUpdate() == 0) {
                throw new PersistenciaException("No existe un medicamento con id " + m.getId(), null);
            }
        } catch (SQLException e) {
            throw error("No se pudo actualizar el medicamento", e);
        }
    }

    @Override
    public void eliminar(int id) {
        try (Connection c = conectar(); PreparedStatement ps = c.prepareStatement(DELETE)) {
            ps.setInt(1, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw error("No se pudo eliminar el medicamento", e);
        }
    }

    @Override
    public void reemplazarTodo(List<Medicamento> medicamentos) {
        try (Connection c = conectar()) {
            c.setAutoCommit(false);
            try (Statement st = c.createStatement()) {
                st.executeUpdate("DELETE FROM medicamentos");
                try (PreparedStatement ps = c.prepareStatement(INSERT)) {
                    for (Medicamento m : medicamentos) {
                        escribirFila(ps, m);
                        ps.addBatch();
                    }
                    ps.executeBatch();
                }
                c.commit();
            } catch (SQLException | RuntimeException e) {
                c.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw error("No se pudo reemplazar el inventario", e);
        }
    }

    // ---- Esquema y migraciones ----

    private void migrar() {
        try (Connection c = conectar()) {
            int version = versionActual(c);
            if (version > VERSION_ESQUEMA) {
                throw new PersistenciaException("La base de datos es de una version mas reciente de FarmaStock "
                        + "(esquema " + version + "). Actualiza la aplicación.", null);
            }
            if (version < 1) {
                c.setAutoCommit(false);
                try (Statement st = c.createStatement()) {
                    for (String sql : sentenciasDe(RECURSO_MIGRACION_1)) {
                        st.execute(sql);
                    }
                    st.execute("PRAGMA user_version = 1");
                    c.commit();
                } catch (SQLException | RuntimeException e) {
                    c.rollback();
                    throw e;
                }
            }
        } catch (SQLException e) {
            throw error("No se pudo preparar la base de datos", e);
        }
    }

    private static int versionActual(Connection c) throws SQLException {
        try (Statement st = c.createStatement(); ResultSet rs = st.executeQuery("PRAGMA user_version")) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }

    /** Lee un script SQL del classpath y lo divide en sentencias (sin comentarios de línea). */
    private static List<String> sentenciasDe(String recurso) {
        try (InputStream in = RepositorioSqlite.class.getResourceAsStream(recurso)) {
            if (in == null) {
                throw new PersistenciaException("Falta el recurso " + recurso, null);
            }
            String texto = new String(in.readAllBytes(), StandardCharsets.UTF_8);
            List<String> sentencias = new ArrayList<>();
            for (String parte : texto.split(";")) {
                String sql = parte.replaceAll("(?m)^--.*$", "").trim();
                if (!sql.isEmpty()) {
                    sentencias.add(sql);
                }
            }
            return sentencias;
        } catch (IOException e) {
            throw new PersistenciaException("No se pudo leer " + recurso, e);
        }
    }

    // ---- Conversión y utilidades ----

    private Connection conectar() throws SQLException {
        Connection c = DriverManager.getConnection(url);
        try (Statement st = c.createStatement()) {
            // Si otro proceso tiene la base bloqueada, espera hasta 5 s en vez de fallar de inmediato.
            st.execute("PRAGMA busy_timeout = 5000");
        } catch (SQLException e) {
            c.close();
            throw e;
        }
        return c;
    }

    private static void escribirFila(PreparedStatement ps, Medicamento m) throws SQLException {
        ps.setInt(1, m.getId());
        ps.setString(2, m.getNombre());
        ps.setString(3, m.getCategoria());
        ps.setLong(4, aCentimos(m.getPrecio()));
        ps.setInt(5, m.getCantidad());
        ps.setString(6, m.getFechaVencimiento().toString());
    }

    private static Medicamento leer(ResultSet rs) throws SQLException {
        return new Medicamento(
                rs.getInt("id"),
                rs.getString("nombre"),
                rs.getString("categoria"),
                rs.getLong("precio_centimos") / 100.0,
                rs.getInt("cantidad"),
                LocalDate.parse(rs.getString("fecha_vencimiento")));
    }

    /** El precio se guarda en céntimos (entero) para no arrastrar errores de redondeo binario. */
    private static long aCentimos(double precio) {
        return Math.round(precio * 100);
    }

    private static PersistenciaException error(String mensaje, SQLException causa) {
        return new PersistenciaException(mensaje + ": " + causa.getMessage(), causa);
    }
}
