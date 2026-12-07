import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RepositorioSqliteTest {

    private Path carpeta;
    private Path bd;

    @BeforeEach
    void preparar() throws Exception {
        carpeta = Files.createTempDirectory("farmastock-test");
        bd = carpeta.resolve("prueba.db");
    }

    @AfterEach
    void limpiar() throws Exception {
        try (Stream<Path> rutas = Files.walk(carpeta)) {
            rutas.sorted(Comparator.reverseOrder()).forEach(p -> p.toFile().delete());
        }
    }

    private static Medicamento med(int id, String nombre, double precio, int cantidad, LocalDate vence) {
        return new Medicamento(id, nombre, "Analgesicos", precio, cantidad, vence);
    }

    @Test
    void los_datos_persisten_al_reabrir_la_base() {
        new RepositorioSqlite(bd).insertar(med(1, "Paracetamol", 0.5, 10, LocalDate.of(2030, 1, 1)));

        List<Medicamento> leidos = new RepositorioSqlite(bd).listar();

        assertEquals(1, leidos.size());
        assertEquals("Paracetamol", leidos.get(0).getNombre());
        assertEquals(0.5, leidos.get(0).getPrecio(), 1e-9);
        assertEquals(10, leidos.get(0).getCantidad());
        assertEquals(LocalDate.of(2030, 1, 1), leidos.get(0).getFechaVencimiento());
    }

    @Test
    void el_precio_conserva_los_centavos() {
        RepositorioSqlite r = new RepositorioSqlite(bd);
        r.insertar(med(1, "Vitamina C", 0.29, 1, LocalDate.of(2030, 1, 1)));
        r.insertar(med(2, "Suero oral", 3.2, 1, LocalDate.of(2030, 1, 1)));

        List<Medicamento> l = new RepositorioSqlite(bd).listar();

        assertEquals(0.29, l.get(0).getPrecio(), 1e-9);
        assertEquals(3.2, l.get(1).getPrecio(), 1e-9);
    }

    @Test
    void la_base_rechaza_cantidades_negativas() {
        RepositorioSqlite r = new RepositorioSqlite(bd);
        assertThrows(PersistenciaException.class,
                () -> r.insertar(med(1, "Ibuprofeno", 1.2, -1, LocalDate.of(2030, 1, 1))));
    }

    @Test
    void la_base_rechaza_fechas_mal_formadas() throws Exception {
        new RepositorioSqlite(bd); // crea el esquema
        try (Connection c = DriverManager.getConnection("jdbc:sqlite:" + bd);
             java.sql.PreparedStatement ps = c.prepareStatement(
                     "INSERT INTO medicamentos (id, nombre, categoria, precio_centimos, cantidad, fecha_vencimiento) "
                             + "VALUES (1, 'X', 'Y', 100, 1, '2030-1-1')")) {
            assertThrows(java.sql.SQLException.class, ps::executeUpdate);
        }
    }

    @Test
    void actualiza_y_elimina() {
        RepositorioSqlite r = new RepositorioSqlite(bd);
        r.insertar(med(1, "Paracetamol", 0.5, 10, LocalDate.of(2030, 1, 1)));

        r.actualizar(med(1, "Paracetamol 500", 0.6, 5, LocalDate.of(2031, 1, 1)));
        Medicamento tras = new RepositorioSqlite(bd).listar().get(0);
        assertEquals("Paracetamol 500", tras.getNombre());
        assertEquals(5, tras.getCantidad());
        assertEquals(LocalDate.of(2031, 1, 1), tras.getFechaVencimiento());

        r.eliminar(1);
        assertTrue(new RepositorioSqlite(bd).listar().isEmpty());
    }

    @Test
    void reemplazar_todo_es_atomico() {
        RepositorioSqlite r = new RepositorioSqlite(bd);
        r.insertar(med(1, "Original", 1.0, 1, LocalDate.of(2030, 1, 1)));

        List<Medicamento> conDuplicado = List.of(
                med(2, "Nuevo A", 1.0, 1, LocalDate.of(2030, 1, 1)),
                med(2, "Nuevo B", 1.0, 1, LocalDate.of(2030, 1, 1)));
        assertThrows(PersistenciaException.class, () -> r.reemplazarTodo(conDuplicado));

        List<Medicamento> tras = new RepositorioSqlite(bd).listar();
        assertEquals(1, tras.size());
        assertEquals("Original", tras.get(0).getNombre());
    }

    @Test
    void rechaza_una_base_con_esquema_mas_nuevo() throws Exception {
        try (Connection c = DriverManager.getConnection("jdbc:sqlite:" + bd);
             Statement st = c.createStatement()) {
            st.execute("PRAGMA user_version = 99");
        }
        assertThrows(PersistenciaException.class, () -> new RepositorioSqlite(bd));
    }

    @Test
    void el_controlador_persiste_las_ventas() throws Exception {
        InventarioController c = new InventarioController(new RepositorioSqlite(bd));
        c.agregarMedicamento(1, "Omeprazol", "Gastro", 1.5, 20, LocalDate.now().plusYears(1).toString());

        c.venderMedicamento(1, 5);

        InventarioController recargado = new InventarioController(new RepositorioSqlite(bd));
        assertEquals(15, recargado.getMedicamentos().get(0).getCantidad());
    }

    @Test
    void importar_csv_reemplaza_la_base_y_omite_filas_invalidas() throws Exception {
        Path csv = carpeta.resolve("datos.csv");
        Files.writeString(csv,
                "id,nombre,categoria,precio,cantidad,fechaVencimiento,ubicacion\n"
                        + "1,Ibuprofeno,Antiinflamatorios,1.2,150,2030-01-01,Almacen 1\n"
                        + "dato,roto\n",
                StandardCharsets.UTF_8);
        InventarioController c = new InventarioController(new RepositorioSqlite(bd));
        c.agregarMedicamento(7, "Antiguo", "X", 1.0, 1, "2030-01-01");

        List<String> errores = new ArrayList<>();
        int cargados = c.cargarCSV(csv.toString(), errores);

        assertEquals(1, cargados);
        assertEquals(1, errores.size());
        List<Medicamento> tras = new RepositorioSqlite(bd).listar();
        assertEquals(1, tras.size());
        assertEquals("Ibuprofeno", tras.get(0).getNombre());
    }
}
