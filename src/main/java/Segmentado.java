import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.List;
import java.util.function.IntConsumer;

/** Control segmentado (pestañas tipo píldora) con indicador animado y contadores opcionales. */
public class Segmentado extends JComponent {
    private final List<String> etiquetas = new ArrayList<>();
    private final List<String> contadores = new ArrayList<>();
    private int seleccion;
    private int hover = -1;
    private float posX = -1, anchoSel = 0;
    private IntConsumer alCambiar;
    private final Timer anim;
    private int[] xs = new int[0], ws = new int[0];

    public Segmentado(String... etiquetas) {
        for (String e : etiquetas) { this.etiquetas.add(e); contadores.add(null); }
        setOpaque(false);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setFocusable(true);
        anim = new Timer(15, e -> {
            calcular();
            float objX = xs[seleccion], objW = ws[seleccion];
            posX += (objX - posX) * 0.3f;
            anchoSel += (objW - anchoSel) * 0.3f;
            if (Math.abs(objX - posX) < 0.5 && Math.abs(objW - anchoSel) < 0.5) {
                posX = objX; anchoSel = objW; ((Timer) e.getSource()).stop();
            }
            repaint();
        });
        MouseAdapter ma = new MouseAdapter() {
            @Override public void mouseMoved(MouseEvent e) { hover = en(e.getX()); repaint(); }
            @Override public void mouseExited(MouseEvent e) { hover = -1; repaint(); }
            @Override public void mousePressed(MouseEvent e) {
                int i = en(e.getX());
                if (i >= 0) seleccionar(i, true);
            }
        };
        addMouseListener(ma);
        addMouseMotionListener(ma);
    }

    public void alCambiar(IntConsumer c) { this.alCambiar = c; }
    public int getSeleccion() { return seleccion; }

    public void setContador(int i, Integer n) {
        contadores.set(i, n == null ? null : String.valueOf(n));
        revalidate();
        repaint();
    }

    public void seleccionar(int i, boolean notificar) {
        if (i == seleccion && !notificar) return;
        seleccion = i;
        anim.start();
        if (notificar && alCambiar != null) alCambiar.accept(i);
        repaint();
    }

    private int en(int x) {
        calcular();
        for (int i = 0; i < xs.length; i++) if (x >= xs[i] && x < xs[i] + ws[i]) return i;
        return -1;
    }

    private void calcular() {
        FontMetrics fm = getFontMetrics(Tema.negrita(13));
        FontMetrics fc = getFontMetrics(Tema.negrita(11));
        xs = new int[etiquetas.size()];
        ws = new int[etiquetas.size()];
        int x = 4;
        for (int i = 0; i < etiquetas.size(); i++) {
            int w = fm.stringWidth(etiquetas.get(i)) + 28;
            if (contadores.get(i) != null) w += fc.stringWidth(contadores.get(i)) + 22;
            xs[i] = x;
            ws[i] = w;
            x += w;
        }
    }

    @Override public Dimension getPreferredSize() {
        calcular();
        int w = xs.length == 0 ? 10 : xs[xs.length - 1] + ws[ws.length - 1] + 4;
        return new Dimension(w, 42);
    }
    @Override public Dimension getMinimumSize() { return getPreferredSize(); }
    @Override public Dimension getMaximumSize() { return getPreferredSize(); }

    @Override protected void paintComponent(Graphics g0) {
        Graphics2D g = Tema.calidad(g0);
        calcular();
        if (posX < 0) { posX = xs[seleccion]; anchoSel = ws[seleccion]; }
        int h = getHeight(), w = getWidth();
        g.setColor(new Color(0xE6EDF0));
        g.fill(new RoundRectangle2D.Float(0, 0, w, h, 12, 12));
        // píldora seleccionada
        g.setColor(Tema.alfa(Color.BLACK, 14));
        g.fill(new RoundRectangle2D.Float(posX, 5, anchoSel, h - 8, 9, 9));
        g.setColor(Color.WHITE);
        g.fill(new RoundRectangle2D.Float(posX, 4, anchoSel, h - 8, 9, 9));
        FontMetrics fm = g.getFontMetrics(Tema.negrita(13));
        for (int i = 0; i < etiquetas.size(); i++) {
            boolean sel = i == seleccion;
            g.setFont(Tema.negrita(13));
            g.setColor(sel ? Tema.TEXTO : hover == i ? Tema.TEXTO : Tema.TEXTO_SUAVE);
            int x = xs[i] + 14;
            g.drawString(etiquetas.get(i), x, (h - fm.getHeight()) / 2 + fm.getAscent());
            if (contadores.get(i) != null) {
                x += fm.stringWidth(etiquetas.get(i)) + 8;
                FontMetrics fc = g.getFontMetrics(Tema.negrita(11));
                int bw = fc.stringWidth(contadores.get(i)) + 12;
                g.setColor(sel ? Tema.PRIMARIO_SUAVE : new Color(0xD6E0E5));
                g.fill(new RoundRectangle2D.Float(x, (h - 18) / 2f, bw, 18, 18, 18));
                g.setFont(Tema.negrita(11));
                g.setColor(sel ? Tema.PRIMARIO : Tema.TEXTO_SUAVE);
                g.drawString(contadores.get(i), x + 6, (h - fc.getHeight()) / 2 + fc.getAscent());
            }
        }
        g.dispose();
    }
}
