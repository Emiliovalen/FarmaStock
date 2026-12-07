import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/*
 * Controlador del inventario de medicamentos.
 *
 * La base de datos (RepositorioMedicamentos) es la fuente de verdad. Cada cambio se escribe
 * primero en el repositorio y solo despues se aplica en memoria: si la escritura falla, la copia
 * que usa la interfaz no queda distinta de lo guardado.
 *
 * El CSV es un respaldo legible: guardarCSV() lo escribe y la interfaz lo actualiza tras cada cambio.
 */
public class InventarioController {

    private static final DateTimeFormatter FORMATO_FECHA = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private static final String ENCABEZADO_CSV = "id,nombre,categoria,precio,cantidad,fechaVencimiento,ubicacion";

    private final RepositorioMedicamentos repositorio;
    private final ArrayList<Medicamento> medicamentos;

    /** Controlador sin persistencia: el inventario existe solo mientras dure la ejecucion. */
    public InventarioController() {
        this(RepositorioMedicamentos.volatil());
    }

    /** Controlador respaldado por un repositorio. Carga en memoria lo que ya esta guardado. */
    public InventarioController(RepositorioMedicamentos repositorio) {
        this.repositorio = Objects.requireNonNull(repositorio, "El repositorio no puede ser nulo.");
        this.medicamentos = new ArrayList<>(repositorio.listar());
    }

    // Acceso a la coleccion

    /* Vista de solo lectura de los medicamentos (la usa la interfaz Swing). */
    public List<Medicamento> getMedicamentos() {
        return Collections.unmodifiableList(medicamentos);
    }

    public boolean existeId(int id) {
        for (Medicamento m : medicamentos) {
            if (m.getId() == id) {
                return true;
            }
        }
        return false;
    }

    // Altas, cambios y bajas

    public void agregarMedicamento(Medicamento m) {
        if (m == null) throw new IllegalArgumentException("El medicamento no puede ser nulo.");
        validarDatos(m.getNombre(), m.getCategoria(), m.getPrecio(), m.getCantidad(), m.getFechaVencimiento());
        if (existeId(m.getId())) {
            throw new IllegalArgumentException("Ya existe un medicamento con id " + m.getId());
        }
        Medicamento nuevo = new Medicamento(m.getId(), m.getNombre().trim(), m.getCategoria().trim(),
                redondear(m.getPrecio()), m.getCantidad(), m.getFechaVencimiento());
        repositorio.insertar(nuevo);
        medicamentos.add(nuevo);
    }

    public void agregarMedicamento(int id, String nombre, String categoria, double precio,
                                   int cantidad, String fechaVencimientoTexto) {
        LocalDate fecha = LocalDate.parse(fechaVencimientoTexto, FORMATO_FECHA);
        agregarMedicamento(new Medicamento(id, nombre, categoria, precio, cantidad, fecha));
    }

    public void editarMedicamento(int id, String nombre, String categoria, double precio,
                                  int cantidad, LocalDate fechaVencimiento)
            throws MedicamentoNoEncontradoException {
        validarDatos(nombre, categoria, precio, cantidad, fechaVencimiento);
        Medicamento existente = buscarMedicamento(id);
        Medicamento actualizado = new Medicamento(id, nombre.trim(), categoria.trim(),
                redondear(precio), cantidad, fechaVencimiento);
        repositorio.actualizar(actualizado);
        existente.setNombre(actualizado.getNombre());
        existente.setCategoria(actualizado.getCategoria());
        existente.setPrecio(actualizado.getPrecio());
        existente.setCantidad(actualizado.getCantidad());
        existente.setFechaVencimiento(actualizado.getFechaVencimiento());
    }

    public void eliminarMedicamento(int id) throws MedicamentoNoEncontradoException {
        Medicamento m = buscarMedicamento(id);
        repositorio.eliminar(id);
        medicamentos.remove(m);
    }

    public Medicamento buscarMedicamento(int id) throws MedicamentoNoEncontradoException {
        for (Medicamento m : medicamentos) {
            if (m.getId() == id) {
                return m;
            }
        }
        throw new MedicamentoNoEncontradoException("No existe un medicamento con id " + id);
    }

    public Medicamento buscarMedicamento(String nombre) throws MedicamentoNoEncontradoException {
        for (Medicamento m : medicamentos) {
            if (m.getNombre().equalsIgnoreCase(nombre)) {
                return m;
            }
        }
        throw new MedicamentoNoEncontradoException("No existe un medicamento con nombre '" + nombre + "'");
    }

    // Ventas

    public void venderMedicamento(int id, int cantidadVendida)
            throws MedicamentoNoEncontradoException, StockInsuficienteException, MedicamentoVencidoException {

        if (cantidadVendida <= 0) {
            throw new IllegalArgumentException("La cantidad a vender debe ser mayor que cero.");
        }

        Medicamento medicamento = buscarMedicamento(id);

        if (medicamento.estaVencido()) {
            throw new MedicamentoVencidoException(
                    "El medicamento '" + medicamento.getNombre() + "' esta vencido y no se puede vender.");
        }

        if (medicamento.getCantidad() < cantidadVendida) {
            throw new StockInsuficienteException(
                    "Stock insuficiente para '" + medicamento.getNombre() + "'. Disponible: "
                            + medicamento.getCantidad() + ", solicitado: " + cantidadVendida);
        }

        int nuevaCantidad = medicamento.getCantidad() - cantidadVendida;
        repositorio.actualizar(new Medicamento(id, medicamento.getNombre(), medicamento.getCategoria(),
                medicamento.getPrecio(), nuevaCantidad, medicamento.getFechaVencimiento()));
        medicamento.setCantidad(nuevaCantidad);
        System.out.println("Venta realizada: " + cantidadVendida + " unidad(es) de " + medicamento.getNombre());
    }

    // Consultas

    /* Lista los medicamentos ordenados por id. */
    public void listarMedicamentos() {
        if (medicamentos.isEmpty()) {
            System.out.println("No hay medicamentos registrados.");
            return;
        }
        List<Medicamento> ordenados = new ArrayList<>(medicamentos);
        ordenados.sort(Comparator.comparingInt(Medicamento::getId));

        System.out.println("Total de medicamentos: " + ordenados.size());
        for (Medicamento m : ordenados) {
            System.out.println(m);
        }
    }

    public List<Medicamento> obtenerProximosAVencer(int diasLimite) {
        List<Medicamento> resultado = new ArrayList<>();
        for (Medicamento m : medicamentos) {
            if (m.venceEn(diasLimite)) {
                resultado.add(m);
            }
        }
        return resultado;
    }

    public void listarProximosAVencer(int diasLimite) {
        List<Medicamento> proximos = obtenerProximosAVencer(diasLimite);
        if (proximos.isEmpty()) {
            System.out.println("No hay medicamentos que venzan en los proximos " + diasLimite + " dias.");
            return;
        }
        for (Medicamento m : proximos) {
            System.out.println(m);
        }
    }

    /* Agrupa los medicamentos por categoria. */
    public Map<String, ArrayList<Medicamento>> agruparPorCategoria() {
        Map<String, ArrayList<Medicamento>> agrupado = new HashMap<>();
        for (Medicamento m : medicamentos) {
            agrupado.computeIfAbsent(m.getCategoria(), k -> new ArrayList<>()).add(m);
        }
        return agrupado;
    }

    // Respaldo y importacion en CSV

    /* Escribe todo el inventario en un archivo CSV (respaldo o copia de exportacion). */
    public void guardarCSV(String ruta) throws IOException {
        try (BufferedWriter w = Files.newBufferedWriter(Paths.get(ruta), StandardCharsets.UTF_8)) {
            w.write(ENCABEZADO_CSV);
            w.newLine();
            for (Medicamento m : medicamentos) {
                w.write(m.getId() + ","
                        + escaparCSV(m.getNombre()) + ","
                        + escaparCSV(m.getCategoria()) + ","
                        + m.getPrecio() + ","
                        + m.getCantidad() + ","
                        + m.getFechaVencimiento().format(FORMATO_FECHA) + ","
                        + escaparCSV(m.getUbicacion()));
                w.newLine();
            }
        }
    }

    /*
     * Importa medicamentos desde un CSV y REEMPLAZA el inventario actual (en la base de datos).
     * Las filas invalidas se omiten y se describen en "errores".
     *
     * @return cantidad de medicamentos cargados correctamente
     */
    public int cargarCSV(String ruta, List<String> errores) throws IOException {
        List<Medicamento> cargados = new ArrayList<>();
        Set<Integer> idsVistos = new HashSet<>();

        try (BufferedReader r = Files.newBufferedReader(Paths.get(ruta), StandardCharsets.UTF_8)) {
            String linea;
            int numeroLinea = 0;
            while ((linea = r.readLine()) != null) {
                numeroLinea++;
                if (numeroLinea == 1 && linea.startsWith("\uFEFF")) {
                    linea = linea.substring(1); // quita BOM si existe
                }
                if (linea.isBlank() || (numeroLinea == 1 && linea.toLowerCase().startsWith("id"))) {
                    continue; // linea vacia o encabezado
                }
                try {
                    List<String> c = parsearLineaCSV(linea);
                    // Compatibilidad: tambien se aceptan archivos CSV anteriores de 6 columnas.
                    if (c.size() != 6 && c.size() != 7) {
                        throw new IllegalArgumentException("se esperaban 6 o 7 columnas y hay " + c.size());
                    }
                    int id = Integer.parseInt(c.get(0).trim());
                    if (!idsVistos.add(id)) {
                        throw new IllegalArgumentException("id duplicado " + id);
                    }
                    String nombre = c.get(1).trim();
                    String categoria = c.get(2).trim();
                    double precio = redondear(Double.parseDouble(c.get(3).trim()));
                    int cantidad = Integer.parseInt(c.get(4).trim());
                    LocalDate fecha = LocalDate.parse(c.get(5).trim(), FORMATO_FECHA);
                    validarDatos(nombre, categoria, precio, cantidad, fecha);
                    // La ubicacion se recalcula a partir de la fecha; la columna del CSV no se usa.
                    cargados.add(new Medicamento(id, nombre, categoria, precio, cantidad, fecha));
                } catch (RuntimeException e) { // NumberFormat, DateTimeParse, IllegalArgument
                    errores.add("Linea " + numeroLinea + ": " + e.getMessage());
                }
            }
        }

        repositorio.reemplazarTodo(cargados);
        medicamentos.clear();
        medicamentos.addAll(cargados);
        return cargados.size();
    }

    // Validaciones y utilidades

    private static void validarDatos(String nombre, String categoria, double precio, int cantidad, LocalDate fecha) {
        if (fecha == null) throw new IllegalArgumentException("La fecha de vencimiento es obligatoria.");
        if (nombre == null || nombre.isBlank()) throw new IllegalArgumentException("El nombre es obligatorio.");
        if (categoria == null || categoria.isBlank()) throw new IllegalArgumentException("La categoria es obligatoria.");
        if (Double.isNaN(precio) || precio < 0) throw new IllegalArgumentException("El precio no puede ser negativo.");
        if (cantidad < 0) throw new IllegalArgumentException("La cantidad no puede ser negativa.");
        // Se permite registrar o importar productos ya vencidos para ubicarlos en el Almacen 3.
        // venderMedicamento() impide venderlos.
    }

    /* El precio se trabaja con dos decimales, igual que en la base de datos (centimos). */
    private static double redondear(double precio) {
        return Math.round(precio * 100) / 100.0;
    }

    /* Si el texto tiene coma, comillas o salto de linea, lo encierra entre comillas. */
    private static String escaparCSV(String texto) {
        if (texto.contains(",") || texto.contains("\"") || texto.contains("\n")) {
            return "\"" + texto.replace("\"", "\"\"") + "\"";
        }
        return texto;
    }

    /* Divide una linea CSV respetando campos entre comillas. */
    private static List<String> parsearLineaCSV(String linea) {
        List<String> campos = new ArrayList<>();
        StringBuilder actual = new StringBuilder();
        boolean entreComillas = false;
        for (int i = 0; i < linea.length(); i++) {
            char ch = linea.charAt(i);
            if (entreComillas) {
                if (ch == '"') {
                    if (i + 1 < linea.length() && linea.charAt(i + 1) == '"') {
                        actual.append('"');
                        i++;
                    } else {
                        entreComillas = false;
                    }
                } else {
                    actual.append(ch);
                }
            } else if (ch == '"') {
                entreComillas = true;
            } else if (ch == ',') {
                campos.add(actual.toString());
                actual.setLength(0);
            } else {
                actual.append(ch);
            }
        }
        campos.add(actual.toString());
        return campos;
    }
}
