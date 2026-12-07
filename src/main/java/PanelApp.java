import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.io.File;
import java.io.IOException;
import java.time.LocalDate;
import java.util.*;
import java.util.List;

/**
 * Contenido completo de la aplicación (menú lateral + páginas). Es un JLayeredPane para poder
 * superponer diálogos y avisos sin ventanas adicionales.
 */
public class PanelApp extends JLayeredPane implements Acciones {
    private final InventarioController controlador;
    private String rutaCsv;
    private final Runnable cerrarSesion;

    private final JPanel base = new JPanel(new BorderLayout());
    private final BarraLateral lateral;
    private final CardLayout cartas = new CardLayout();
    private final JPanel paginas = new JPanel(cartas);
    private final Map<String, Pagina> mapa = new LinkedHashMap<>();
    private final PaginaInventario inventario;
    private String actual = "inicio";

    public PanelApp(InventarioController controlador, String rutaCsv, Runnable cerrarSesion) {
        this.controlador = controlador;
        this.rutaCsv = rutaCsv;
        this.cerrarSesion = cerrarSesion;
        setOpaque(true);
        setBackground(Tema.FONDO);

        lateral = new BarraLateral(this::guardar, this::cerrarSesion);
        lateral.alElegir(this::irA);
        inventario = new PaginaInventario(this);
        mapa.put("inicio", new PaginaPanel(this));
        mapa.put("inventario", inventario);
        mapa.put("almacenes", new PaginaAlmacenes(this));
        mapa.put("reportes", new PaginaReportes(this));

        paginas.setOpaque(false);
        mapa.forEach((k, v) -> paginas.add(v, k));
        base.setBackground(Tema.FONDO);
        base.add(lateral, BorderLayout.WEST);
        base.add(paginas, BorderLayout.CENTER);
        add(base, JLayeredPane.DEFAULT_LAYER);

        atajos();
        refrescar();
        irA("inicio");
    }

    @Override public void doLayout() { base.setBounds(0, 0, getWidth(), getHeight()); }

    @Override public Dimension getPreferredSize() { return new Dimension(1320, 820); }

    // ---- Acciones ----
    @Override public InventarioController controlador() { return controlador; }
    @Override public JLayeredPane capas() { return this; }

    @Override public void notificar(String mensaje, Toast.Tipo tipo) { Toast.mostrar(this, mensaje, tipo); }

    @Override public void irA(String pagina) {
        actual = pagina;
        cartas.show(paginas, pagina);
        lateral.seleccionar(pagina);
        Pagina p = mapa.get(pagina);
        p.actualizar();
        p.alMostrar();
    }

    @Override public void verEnInventario(String busqueda) {
        inventario.buscar(busqueda);
        irA("inventario");
    }

    @Override public void refrescar() {
        mapa.values().forEach(Pagina::actualizar);
        int alertas = 0;
        for (Medicamento m : controlador.getMedicamentos()) if (Estado.de(m) != Estado.VIGENTE) alertas++;
        lateral.setAlertas(alertas);
    }

    private void atajos() {
        InputMap im = getInputMap(WHEN_IN_FOCUSED_WINDOW);
        ActionMap am = getActionMap();
        enlazar(im, am, KeyStroke.getKeyStroke(KeyEvent.VK_N, InputEvent_CTRL()), "nuevo", this::agregar);
        enlazar(im, am, KeyStroke.getKeyStroke(KeyEvent.VK_S, InputEvent_CTRL()), "guardar", this::guardar);
        enlazar(im, am, KeyStroke.getKeyStroke(KeyEvent.VK_F, InputEvent_CTRL()), "buscar", () -> { irA("inventario"); inventario.enfocarBusqueda(); });
        String[] claves = {"inicio", "inventario", "almacenes", "reportes"};
        for (int i = 0; i < claves.length; i++) {
            final String k = claves[i];
            enlazar(im, am, KeyStroke.getKeyStroke(KeyEvent.VK_1 + i, InputEvent_CTRL()), "ir" + k, () -> irA(k));
        }
    }

    private static int InputEvent_CTRL() {
        try { return Toolkit.getDefaultToolkit().getMenuShortcutKeyMaskEx(); }
        catch (HeadlessException e) { return java.awt.event.InputEvent.CTRL_DOWN_MASK; }
    }

    private void enlazar(InputMap im, ActionMap am, KeyStroke ks, String nombre, Runnable r) {
        im.put(ks, nombre);
        am.put(nombre, new AbstractAction() { public void actionPerformed(ActionEvent e) { r.run(); } });
    }

    // ---- Operaciones ----

    /*
     * El respaldo CSV se escribe despues de cada cambio. La base de datos ya guardo el dato,
     * asi que si el respaldo falla solo se avisa: no se revierte nada.
     */
    private void respaldar() {
        try {
            controlador.guardarCSV(rutaCsv);
        } catch (IOException ex) {
            notificar("Cambio guardado, pero no se pudo actualizar el respaldo CSV: " + ex.getMessage(), Toast.Tipo.AVISO);
        }
    }

    @Override public void guardar() {
        try {
            controlador.guardarCSV(rutaCsv);
            notificar("Respaldo actualizado en " + new File(rutaCsv).getName(), Toast.Tipo.EXITO);
        } catch (IOException ex) {
            notificar("No se pudo escribir el respaldo: " + ex.getMessage(), Toast.Tipo.ERROR);
        }
    }

    private List<String> categoriasExistentes() {
        Map<String, Integer> cuenta = new HashMap<>();
        for (Medicamento m : controlador.getMedicamentos()) cuenta.merge(m.getCategoria(), 1, Integer::sum);
        List<String> l = new ArrayList<>(cuenta.keySet());
        l.sort((a, b) -> cuenta.get(b) - cuenta.get(a) != 0 ? cuenta.get(b) - cuenta.get(a) : a.compareToIgnoreCase(b));
        return l.size() > 5 ? l.subList(0, 5) : l;
    }

    @Override public void agregar() {
        int siguiente = controlador.getMedicamentos().stream().mapToInt(Medicamento::getId).max().orElse(0) + 1;
        CampoTexto id = new CampoTexto("Ej. 12", Iconos.Tipo.ETIQUETA);
        id.setTexto(String.valueOf(siguiente));
        CampoTexto nombre = new CampoTexto("Nombre del medicamento", Iconos.Tipo.PASTILLA);
        CampoTexto categoria = new CampoTexto("Ej. Analgésicos", Iconos.Tipo.CATEGORIA);
        CampoTexto precio = new CampoTexto("0.00", null, "S/", false);
        CampoTexto cantidad = new CampoTexto("0", Iconos.Tipo.CAPAS);
        SelectorFecha fecha = new SelectorFecha(LocalDate.now().plusYears(1));

        JComponent chips = Formularios.chips(categoriasExistentes(), categoria::setTexto);
        JPanel cat = Formularios.pila(8, Formularios.campo("Categoría", categoria), chips);
        JPanel cuerpo = Formularios.pila(14,
                Formularios.fila(14, new double[]{1, 2.2}, Formularios.campo("ID", id), Formularios.campo("Nombre", nombre)),
                cat,
                Formularios.fila(14, new double[]{1, 1, 1.3}, Formularios.campo("Precio", precio), Formularios.campo("Cantidad", cantidad),
                        Formularios.campo("Vencimiento", fecha)));

        Modal.crear(this, "Agregar medicamento", "Completa los datos del nuevo producto", Iconos.Tipo.AGREGAR)
                .cuerpo(cuerpo).ancho(580).enfocar(nombre.campo())
                .aceptar("Guardar medicamento", Boton.Estilo.PRIMARIO, () -> {
                    int idv, cant;
                    double prec;
                    try { idv = Integer.parseInt(id.getTexto().trim()); }
                    catch (NumberFormatException e) { id.setError(true); return "El ID debe ser un número entero."; }
                    if (nombre.getTexto().isBlank()) { nombre.setError(true); return "El nombre es obligatorio."; }
                    if (categoria.getTexto().isBlank()) { categoria.setError(true); return "La categoría es obligatoria."; }
                    try { prec = Double.parseDouble(precio.getTexto().trim().replace(',', '.')); }
                    catch (NumberFormatException e) { precio.setError(true); return "El precio debe ser un número válido."; }
                    if (prec < 0) { precio.setError(true); return "El precio no puede ser negativo."; }
                    try { cant = Integer.parseInt(cantidad.getTexto().trim()); }
                    catch (NumberFormatException e) { cantidad.setError(true); return "La cantidad debe ser un número entero."; }
                    if (cant < 0) { cantidad.setError(true); return "La cantidad no puede ser negativa."; }
                    if (fecha.getFecha() == null) return "Selecciona una fecha de vencimiento.";
                    try {
                        controlador.agregarMedicamento(idv, nombre.getTexto().trim(), categoria.getTexto().trim(), prec, cant,
                                fecha.getFecha().toString());
                    } catch (IllegalArgumentException e) {
                        id.setError(true);
                        return e.getMessage();
                    }
                    respaldar();
                    refrescar();
                    notificar("«" + nombre.getTexto().trim() + "» agregado al inventario", Toast.Tipo.EXITO);
                    return null;
                }).mostrar();
    }

    @Override public void editar(Medicamento m) {
        CampoTexto nombre = new CampoTexto("Nombre del medicamento", Iconos.Tipo.PASTILLA);
        nombre.setTexto(m.getNombre());
        CampoTexto categoria = new CampoTexto("Ej. Analgésicos", Iconos.Tipo.CATEGORIA);
        categoria.setTexto(m.getCategoria());
        CampoTexto precio = new CampoTexto("0.00", null, "S/", false);
        precio.setTexto(String.valueOf(m.getPrecio()));
        CampoTexto cantidad = new CampoTexto("0", Iconos.Tipo.CAPAS);
        cantidad.setTexto(String.valueOf(m.getCantidad()));
        SelectorFecha fecha = new SelectorFecha(m.getFechaVencimiento());
        JLabel idFijo = new JLabel("#" + String.format("%03d", m.getId()), SwingConstants.CENTER) {
            @Override protected void paintComponent(Graphics g0) {
                Graphics2D g = Tema.calidad(g0);
                g.setColor(new Color(0xEEF3F5));
                g.fill(new java.awt.geom.RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), 11, 11));
                g.dispose();
                super.paintComponent(g0);
            }
        };
        idFijo.setFont(Tema.negrita(14));
        idFijo.setForeground(Tema.TEXTO_SUAVE);
        idFijo.setPreferredSize(new Dimension(80, 42));
        idFijo.setToolTipText("El ID no se puede modificar");

        JComponent chips = Formularios.chips(categoriasExistentes(), categoria::setTexto);
        JPanel cuerpo = Formularios.pila(14,
                Formularios.fila(14, new double[]{0.7, 2.6}, Formularios.campo("ID", idFijo), Formularios.campo("Nombre", nombre)),
                Formularios.pila(8, Formularios.campo("Categoría", categoria), chips),
                Formularios.fila(14, new double[]{1, 1, 1.3}, Formularios.campo("Precio", precio), Formularios.campo("Cantidad", cantidad),
                        Formularios.campo("Vencimiento", fecha)));

        Modal.crear(this, "Editar medicamento", m.getNombre(), Iconos.Tipo.EDITAR)
                .cuerpo(cuerpo).ancho(580).enfocar(nombre.campo())
                .aceptar("Guardar cambios", Boton.Estilo.PRIMARIO, () -> {
                    if (nombre.getTexto().isBlank()) { nombre.setError(true); return "El nombre es obligatorio."; }
                    if (categoria.getTexto().isBlank()) { categoria.setError(true); return "La categoría es obligatoria."; }
                    double prec;
                    int cant;
                    try { prec = Double.parseDouble(precio.getTexto().trim().replace(',', '.')); }
                    catch (NumberFormatException e) { precio.setError(true); return "El precio debe ser un número válido."; }
                    try { cant = Integer.parseInt(cantidad.getTexto().trim()); }
                    catch (NumberFormatException e) { cantidad.setError(true); return "La cantidad debe ser un número entero."; }
                    try {
                        controlador.editarMedicamento(m.getId(), nombre.getTexto().trim(), categoria.getTexto().trim(), prec, cant, fecha.getFecha());
                    } catch (MedicamentoNoEncontradoException | IllegalArgumentException e) {
                        return e.getMessage();
                    }
                    respaldar();
                    refrescar();
                    notificar("Medicamento actualizado correctamente", Toast.Tipo.EXITO);
                    return null;
                }).mostrar();
    }

    @Override public void vender(Medicamento m) {
        int max = Math.max(1, m.getCantidad());
        Contador cantidad = new Contador(1, max, 1);
        Resumen resumen = new Resumen(m, cantidad);
        cantidad.alCambiar(v -> resumen.repaint());
        JButton todo = new Boton("Todo el stock", Boton.Estilo.SUAVE).compacto();
        todo.addActionListener(e -> cantidad.fijar(max, true));
        JPanel fila = new JPanel(new BorderLayout(12, 0));
        fila.setOpaque(false);
        fila.add(etiquetaCantidad(), BorderLayout.WEST);
        fila.add(cantidad, BorderLayout.CENTER);
        fila.add(todo, BorderLayout.EAST);
        JPanel cuerpo = Formularios.pila(14, resumen, fila);

        Modal.crear(this, "Registrar venta", "Descuenta unidades del inventario", Iconos.Tipo.VENDER)
                .cuerpo(cuerpo).ancho(500).enfocar(cantidad.campo())
                .aceptar("Confirmar venta", Boton.Estilo.PRIMARIO, () -> {
                    int n = cantidad.getValor();
                    try {
                        controlador.venderMedicamento(m.getId(), n);
                    } catch (MedicamentoNoEncontradoException | StockInsuficienteException | MedicamentoVencidoException
                             | IllegalArgumentException e) {
                        return e.getMessage();
                    }
                    respaldar();
                    refrescar();
                    notificar("Venta registrada: " + n + " × " + m.getNombre() + " · " + Tema.soles(n * m.getPrecio()), Toast.Tipo.EXITO);
                    return null;
                }).mostrar();
    }

    private static JComponent etiquetaCantidad() {
        JLabel l = new JLabel("Cantidad a vender");
        l.setFont(Tema.negrita(13));
        l.setForeground(Tema.TEXTO_SUAVE);
        return l;
    }

    /** Tarjeta de resumen dentro del diálogo de venta. */
    private static final class Resumen extends JComponent {
        private final Medicamento m;
        private final Contador cantidad;

        Resumen(Medicamento m, Contador c) { this.m = m; this.cantidad = c; }

        @Override public Dimension getPreferredSize() { return new Dimension(100, 96); }
        @Override public Dimension getMaximumSize() { return new Dimension(Integer.MAX_VALUE, 96); }

        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = Tema.calidad(g0);
            int w = getWidth(), h = getHeight();
            g.setColor(new Color(0xF5F8F9));
            g.fill(new java.awt.geom.RoundRectangle2D.Float(0, 0, w, h, 14, 14));
            g.setFont(Tema.negrita(15));
            g.setColor(Tema.TEXTO);
            g.drawString(Tema.ajustar(m.getNombre(), g.getFontMetrics(), w - 150), 16, 28);
            g.setFont(Tema.normal(12));
            g.setColor(Tema.TEXTO_SUAVE);
            g.drawString(m.getCategoria() + "  ·  " + m.getCantidad() + " unidades disponibles  ·  " + Tema.soles(m.getPrecio()) + " c/u", 16, 48);
            Estado e = Estado.de(m);
            Pildora.dibujar(g, e, w - 16 - 100, 24);
            g.setColor(Tema.BORDE);
            g.fillRect(16, 60, w - 32, 1);
            g.setFont(Tema.normal(13));
            g.setColor(Tema.TEXTO_SUAVE);
            g.drawString("Total a cobrar", 16, 82);
            g.setFont(Tema.negrita(18));
            g.setColor(Tema.PRIMARIO);
            String t = Tema.soles(cantidad.getValor() * m.getPrecio());
            g.drawString(t, w - 16 - g.getFontMetrics().stringWidth(t), 84);
            g.dispose();
        }
    }

    @Override public void eliminar(Medicamento m) {
        Modal.confirmar(this, "Eliminar medicamento",
                "¿Seguro que deseas eliminar <b>" + escapar(m.getNombre()) + "</b> (" + m.getCantidad()
                        + " unidades)? Esta acción no se puede deshacer.",
                Iconos.Tipo.ELIMINAR, Tema.PELIGRO, Tema.PELIGRO_SUAVE, "Sí, eliminar", Boton.Estilo.PELIGRO, () -> {
                    try {
                        controlador.eliminarMedicamento(m.getId());
                        respaldar();
                        refrescar();
                        notificar("«" + m.getNombre() + "» eliminado", Toast.Tipo.EXITO);
                    } catch (MedicamentoNoEncontradoException e) {
                        notificar(e.getMessage(), Toast.Tipo.ERROR);
                    }
                });
    }

    private static String escapar(String s) { return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;"); }

    @Override public void importar() {
        Frame f = marco();
        if (f == null) return;
        FileDialog fd = new FileDialog(f, "Importar inventario (CSV)", FileDialog.LOAD);
        fd.setDirectory(new File(".").getAbsolutePath());
        fd.setFilenameFilter((dir, name) -> name.toLowerCase().endsWith(".csv"));
        fd.setFile("*.csv");
        fd.setVisible(true);
        if (fd.getFile() == null) return;
        File archivo = new File(fd.getDirectory(), fd.getFile());
        Modal.confirmar(this, "Importar inventario",
                "La importación <b>reemplazará el inventario actual</b> con el contenido de <b>" + escapar(archivo.getName()) + "</b>. ¿Continuar?",
                Iconos.Tipo.IMPORTAR, Tema.AVISO, Tema.AVISO_SUAVE, "Reemplazar inventario", Boton.Estilo.PRIMARIO, () -> {
                    List<String> errores = new ArrayList<>();
                    try {
                        int n = controlador.cargarCSV(archivo.getPath(), errores);
                        respaldar();
                        refrescar();
                        inventario.restablecer();
                        if (errores.isEmpty()) {
                            notificar(n + " medicamento(s) importado(s)", Toast.Tipo.EXITO);
                        } else {
                            JTextArea area = new JTextArea(String.join("\n", errores), 8, 40);
                            area.setEditable(false);
                            area.setFont(Tema.normal(12));
                            area.setForeground(Tema.TEXTO_SUAVE);
                            area.setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 10));
                            JScrollPane sp = new JScrollPane(area);
                            Scroll.estilizar(sp);
                            sp.setBorder(BorderFactory.createLineBorder(Tema.BORDE));
                            Modal.informar(this, "Importación con advertencias", n + " importado(s) · " + errores.size() + " línea(s) omitida(s)",
                                    Iconos.Tipo.ALERTA, Tema.AVISO, Tema.AVISO_SUAVE, sp);
                        }
                    } catch (IOException ex) {
                        notificar("No se pudo leer el archivo: " + ex.getMessage(), Toast.Tipo.ERROR);
                    }
                });
    }

    @Override public void exportar() {
        Frame f = marco();
        if (f == null) return;
        FileDialog fd = new FileDialog(f, "Exportar inventario (CSV)", FileDialog.SAVE);
        fd.setDirectory(new File(".").getAbsolutePath());
        fd.setFile("medicamentos.csv");
        fd.setVisible(true);
        if (fd.getFile() == null) return;
        File archivo = new File(fd.getDirectory(), fd.getFile());
        if (!archivo.getName().toLowerCase().endsWith(".csv")) archivo = new File(archivo.getPath() + ".csv");
        try {
            controlador.guardarCSV(archivo.getPath());
            notificar("Exportado a " + archivo.getName(), Toast.Tipo.EXITO);
        } catch (IOException ex) {
            notificar("No se pudo guardar el archivo: " + ex.getMessage(), Toast.Tipo.ERROR);
        }
    }

    private Frame marco() {
        Window w = SwingUtilities.getWindowAncestor(this);
        return w instanceof Frame fr ? fr : null;
    }

    private void cerrarSesion() {
        salir(cerrarSesion);
    }

    /*
     * Escribe el respaldo y ejecuta la salida. Los cambios ya estan en la base de datos,
     * asi que un fallo del respaldo no debe impedir cerrar la aplicacion.
     */
    public void salir(Runnable salida) {
        try {
            controlador.guardarCSV(rutaCsv);
        } catch (IOException ex) {
            System.err.println("No se pudo actualizar el respaldo CSV al salir: " + ex.getMessage());
        }
        salida.run();
    }
}
