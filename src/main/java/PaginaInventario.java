import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.util.ArrayList;
import java.util.List;

/** Inventario: búsqueda en vivo, filtros por estado, tabla y acciones sobre la fila seleccionada. */
public class PaginaInventario extends Pagina {
    private final ModeloInventario modelo = new ModeloInventario();
    private final TablaModerna tabla = new TablaModerna(modelo);
    private final CampoTexto busqueda = new CampoTexto("Buscar medicamento…", Iconos.Tipo.BUSCAR);
    private final Segmentado filtros = new Segmentado("Todos", "Vigentes", "Por vencer", "Vencidos");
    private final Boton btnEditar = new Boton("Editar", Iconos.Tipo.EDITAR, Boton.Estilo.SECUNDARIO).compacto();
    private final Boton btnVender = new Boton("Vender", Iconos.Tipo.VENDER, Boton.Estilo.SECUNDARIO).compacto();
    private final Boton btnEliminar = new Boton("Eliminar", Iconos.Tipo.ELIMINAR, Boton.Estilo.PELIGRO_SUAVE).compacto();
    private final Pie pie = new Pie();
    private final Barra barra = new Barra();

    public PaginaInventario(Acciones app) {
        super(app);
        setBorder(BorderFactory.createEmptyBorder(24, 24, 16, 24));

        Boton importar = new Boton("Importar", Iconos.Tipo.IMPORTAR, Boton.Estilo.SECUNDARIO);
        importar.setToolTipText("Importar un archivo CSV (reemplaza el inventario)");
        importar.addActionListener(e -> app.importar());
        Boton exportar = new Boton("Exportar", Iconos.Tipo.EXPORTAR, Boton.Estilo.SECUNDARIO);
        exportar.setToolTipText("Exportar el inventario a CSV");
        exportar.addActionListener(e -> app.exportar());
        Boton agregar = new Boton("Agregar medicamento", Iconos.Tipo.AGREGAR, Boton.Estilo.PRIMARIO);
        agregar.setToolTipText("Registrar un medicamento (Ctrl+N)");
        agregar.addActionListener(e -> app.agregar());
        add(encabezado("Inventario", "Administra productos, existencias y fechas de vencimiento.", importar, exportar, agregar), BorderLayout.NORTH);

        // Acciones sobre la fila seleccionada
        btnEditar.setToolTipText("Editar el medicamento seleccionado");
        btnVender.setToolTipText("Vender unidades del medicamento seleccionado");
        btnEliminar.setToolTipText("Eliminar el medicamento seleccionado (Supr)");
        btnEditar.addActionListener(e -> { Medicamento m = tabla.seleccionado(); if (m != null) app.editar(m); });
        btnVender.addActionListener(e -> { Medicamento m = tabla.seleccionado(); if (m != null) app.vender(m); });
        btnEliminar.addActionListener(e -> { Medicamento m = tabla.seleccionado(); if (m != null) app.eliminar(m); });
        btnEditar.setEnabled(false);
        btnVender.setEnabled(false);
        btnEliminar.setEnabled(false);

        tabla.getSelectionModel().addListSelectionListener(e -> {
            boolean hay = tabla.getSelectedRow() >= 0;
            btnEditar.setEnabled(hay);
            btnVender.setEnabled(hay);
            btnEliminar.setEnabled(hay);
        });
        tabla.alActivar(app::editar);
        tabla.alContextual((m, p) -> {
            JPopupMenu menu = Menus.crear();
            menu.add(Menus.item("Editar", Iconos.Tipo.EDITAR, Tema.TEXTO_SUAVE, () -> app.editar(m)));
            menu.add(Menus.item("Vender", Iconos.Tipo.VENDER, Tema.TEXTO_SUAVE, () -> app.vender(m)));
            menu.addSeparator();
            menu.add(Menus.item("Eliminar", Iconos.Tipo.ELIMINAR, Tema.PELIGRO, () -> app.eliminar(m)));
            menu.show(tabla, p.x, p.y);
        });
        tabla.getInputMap(JComponent.WHEN_FOCUSED).put(KeyStroke.getKeyStroke(KeyEvent.VK_DELETE, 0), "eliminar");
        tabla.getActionMap().put("eliminar", new AbstractAction() {
            public void actionPerformed(ActionEvent e) { Medicamento m = tabla.seleccionado(); if (m != null) app.eliminar(m); }
        });

        busqueda.alCambiar(this::actualizar);
        filtros.alCambiar(i -> actualizar());

        Tarjeta card = new Tarjeta(0);
        card.setBorder(BorderFactory.createEmptyBorder(Tarjeta.SOMBRA, Tarjeta.SOMBRA, Tarjeta.SOMBRA, Tarjeta.SOMBRA));
        JPanel interior = new JPanel(new BorderLayout());
        interior.setOpaque(false);
        interior.add(barra, BorderLayout.NORTH);
        JScrollPane sp = new JScrollPane(tabla);
        Scroll.estilizar(sp);
        sp.setColumnHeaderView(tabla.getTableHeader());
        sp.getColumnHeader().setBackground(new Color(0xF8FAFB));
        sp.getViewport().setBackground(Color.WHITE);
        sp.getViewport().setOpaque(true);
        sp.setOpaque(false);
        interior.add(sp, BorderLayout.CENTER);
        interior.add(pie, BorderLayout.SOUTH);
        card.add(interior, BorderLayout.CENTER);
        add(card, BorderLayout.CENTER);
    }

    public void enfocarBusqueda() { busqueda.requestFocusInWindow(); busqueda.campo().selectAll(); }

    public void buscar(String texto) {
        filtros.seleccionar(0, false);
        busqueda.setTexto(texto);
    }

    public void seleccionar(int id) { tabla.seleccionarId(id); }

    public void restablecer() {
        busqueda.setTexto("");
        filtros.seleccionar(0, false);
        actualizar();
    }

    @Override public void actualizar() {
        List<Medicamento> todos = app.controlador().getMedicamentos();
        int[] cont = new int[3];
        for (Medicamento m : todos) cont[Estado.de(m).ordinal()]++;
        filtros.setContador(0, todos.size());
        filtros.setContador(1, cont[0]);
        filtros.setContador(2, cont[1]);
        filtros.setContador(3, cont[2]);

        String q = Tema.normalizar(busqueda.getTexto()).trim();
        String[] tokens = q.isEmpty() ? new String[0] : q.split("\\s+");
        int f = filtros.getSeleccion();
        List<Medicamento> visibles = new ArrayList<>();
        for (Medicamento m : todos) {
            Estado e = Estado.de(m);
            if (f == 1 && e != Estado.VIGENTE) continue;
            if (f == 2 && e != Estado.POR_VENCER) continue;
            if (f == 3 && e != Estado.VENCIDO) continue;
            String texto = Tema.normalizar(m.getNombre() + " " + m.getCategoria() + " " + m.getUbicacion() + " " + e.etiqueta);
            boolean ok = true;
            for (String t : tokens) {
                if (!(texto.contains(t) || String.valueOf(m.getId()).equals(t))) { ok = false; break; }
            }
            if (ok) visibles.add(m);
        }
        Medicamento previo = tabla.seleccionado();
        modelo.setDatos(visibles);
        if (previo != null) tabla.seleccionarId(previo.getId());
        boolean filtrando = !tokens_vacio(tokens) || f != 0;
        tabla.setVacio(todos.isEmpty() ? "Aún no hay medicamentos" : "Sin resultados",
                todos.isEmpty() ? "Registra tu primer medicamento con el botón «Agregar medicamento»."
                        : filtrando ? "Prueba con otra búsqueda o cambia el filtro de estado." : "");
        pie.setDatos(visibles, todos.size());
    }

    private static boolean tokens_vacio(String[] t) { return t.length == 0; }

    // ---- Barra superior de la tarjeta ----
    private final class Barra extends JPanel {
        Barra() {
            super(null);
            setOpaque(false);
            add(busqueda);
            add(filtros);
            add(btnEditar);
            add(btnVender);
            add(btnEliminar);
            setPreferredSize(new Dimension(100, 72));
        }

        @Override public void doLayout() {
            int w = getWidth(), y = 15;
            btnEditar.setSoloIcono(false);
            btnVender.setSoloIcono(false);
            btnEliminar.setSoloIcono(false);
            int necesario = 16 + 220 + 12 + filtros.getPreferredSize().width + 16 + btnEditar.getPreferredSize().width
                    + btnVender.getPreferredSize().width + btnEliminar.getPreferredSize().width + 16 + 16;
            boolean icono = w < necesario;
            btnEditar.setSoloIcono(icono);
            btnVender.setSoloIcono(icono);
            btnEliminar.setSoloIcono(icono);
            Dimension de = btnEditar.getPreferredSize(), dv = btnVender.getPreferredSize(), dl = btnEliminar.getPreferredSize();
            int xr = w - 16;
            btnEliminar.setBounds(xr - dl.width, y + 4, dl.width, 34);
            xr -= dl.width + 8;
            btnVender.setBounds(xr - dv.width, y + 4, dv.width, 34);
            xr -= dv.width + 8;
            btnEditar.setBounds(xr - de.width, y + 4, de.width, 34);
            xr -= de.width + 16;
            Dimension ds = filtros.getPreferredSize();
            int busquedaW = 260;
            int libre = xr - 16 - ds.width - 12;
            busquedaW = Math.max(190, Math.min(busquedaW, libre));
            busqueda.setBounds(16, y, busquedaW, 42);
            filtros.setBounds(16 + busquedaW + 12, y, ds.width, 42);
        }
    }

    // ---- Pie de la tarjeta ----
    private static final class Pie extends JComponent {
        private int mostrados, total, unidades;
        private double valor;

        Pie() { setPreferredSize(new Dimension(100, 46)); setOpaque(false); }

        void setDatos(List<Medicamento> v, int total) {
            mostrados = v.size();
            this.total = total;
            unidades = v.stream().mapToInt(Medicamento::getCantidad).sum();
            valor = v.stream().mapToDouble(m -> m.getPrecio() * m.getCantidad()).sum();
            repaint();
        }

        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = Tema.calidad(g0);
            int w = getWidth(), h = getHeight();
            g.setColor(Tema.BORDE_SUAVE);
            g.fillRect(0, 0, w, 1);
            g.setFont(Tema.normal(12));
            g.setColor(Tema.TEXTO_SUAVE);
            FontMetrics fm = g.getFontMetrics();
            int ty = (h - fm.getHeight()) / 2 + fm.getAscent();
            g.drawString("Mostrando " + mostrados + " de " + total + " medicamentos", 20, ty);
            String der = Tema.numero(unidades) + " unidades  ·  " + Tema.soles(valor);
            g.setFont(Tema.negrita(12));
            g.setColor(Tema.TEXTO);
            g.drawString(der, w - 20 - g.getFontMetrics().stringWidth(der), ty);
            g.dispose();
        }
    }
}
