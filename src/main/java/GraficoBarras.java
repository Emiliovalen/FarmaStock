import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.*;
import java.util.ArrayList;
import java.util.List;

/** Gráfico de barras vertical con animación de entrada, cuadrícula y tooltip. */
public class GraficoBarras extends JComponent {
    public record Dato(String etiqueta, double valor) { }

    private List<Dato> datos = new ArrayList<>();
    private Color color = Tema.PRIMARIO;
    private String unidad = "unidades";
    private float progreso = 1f;
    private int hover = -1;
    private final Timer anim;
    private long t0;

    public GraficoBarras() {
        setOpaque(false);
        anim = new Timer(16, e -> {
            float t = (System.currentTimeMillis() - t0) / 650f;
            if (t >= 1f) { t = 1f; ((Timer) e.getSource()).stop(); }
            progreso = 1f - (float) Math.pow(1 - t, 3);
            repaint();
        });
        MouseAdapter ma = new MouseAdapter() {
            @Override public void mouseMoved(MouseEvent e) { int h = bajo(e.getX()); if (h != hover) { hover = h; repaint(); } }
            @Override public void mouseExited(MouseEvent e) { hover = -1; repaint(); }
        };
        addMouseListener(ma);
        addMouseMotionListener(ma);
    }

    public void setDatos(List<Dato> d, Color c, String unidad) {
        this.datos = new ArrayList<>(d);
        this.color = c;
        this.unidad = unidad;
        reiniciar();
    }

    public void reiniciar() { progreso = 0; t0 = System.currentTimeMillis(); anim.start(); repaint(); }

    @Override public void removeNotify() { anim.stop(); super.removeNotify(); }

    @Override public Dimension getPreferredSize() { return new Dimension(300, 240); }

    private static final int IZQ = 46, DER = 8, SUP = 14;
    private int inf = 40;

    private int bajo(int x) {
        if (datos.isEmpty()) return -1;
        double slot = (getWidth() - IZQ - DER) / (double) datos.size();
        int i = (int) ((x - IZQ) / slot);
        return x < IZQ || i < 0 || i >= datos.size() ? -1 : i;
    }

    private static double maxBonito(double max) {
        if (max <= 0) return 4;
        double paso = max / 4;
        double mag = Math.pow(10, Math.floor(Math.log10(paso)));
        double n = paso / mag;
        double r = n <= 1 ? 1 : n <= 2 ? 2 : n <= 2.5 ? 2.5 : n <= 5 ? 5 : 10;
        return Math.max(1, r * mag) * 4;
    }

    @Override protected void paintComponent(Graphics g0) {
        Graphics2D g = Tema.calidad(g0);
        int w = getWidth(), h = getHeight();
        int pw = w - IZQ - DER;
        boolean rotado = false;
        int anchoMax = 0;
        g.setFont(Tema.normal(11));
        FontMetrics fl = g.getFontMetrics();
        double slotPrevio = datos.isEmpty() ? 1 : pw / (double) datos.size();
        for (Dato d : datos) {
            for (String palabra : d.etiqueta().split(" ")) if (fl.stringWidth(palabra) > slotPrevio - 8) rotado = true;
            anchoMax = Math.max(anchoMax, Math.min(150, fl.stringWidth(d.etiqueta())));
        }
        inf = rotado ? Math.min(90, (int) (anchoMax * 0.5) + 26) : 40;
        int ph = h - SUP - inf;
        if (datos.isEmpty()) {
            g.setFont(Tema.normal(13));
            g.setColor(Tema.TEXTO_TENUE);
            String s = "Sin datos para mostrar";
            g.drawString(s, (w - g.getFontMetrics().stringWidth(s)) / 2, h / 2);
            g.dispose();
            return;
        }
        double maxV = datos.stream().mapToDouble(Dato::valor).max().orElse(0);
        double tope = maxBonito(maxV);
        g.setFont(Tema.normal(11));
        FontMetrics fm = g.getFontMetrics();
        for (int i = 0; i <= 4; i++) {
            int y = SUP + ph - (int) Math.round(ph * i / 4.0);
            g.setColor(i == 0 ? new Color(0xD5DEE2) : new Color(0xEBF0F2));
            g.setStroke(i == 0 ? new BasicStroke(1f) : new BasicStroke(1f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10, new float[]{3, 4}, 0));
            g.drawLine(IZQ, y, w - DER, y);
            String s = Tema.numero(Math.round(tope * i / 4));
            g.setColor(Tema.TEXTO_TENUE);
            g.drawString(s, IZQ - 10 - fm.stringWidth(s), y + fm.getAscent() / 2 - 1);
        }
        double slot = pw / (double) datos.size();
        double bw = Math.min(54, slot * 0.56);
        for (int i = 0; i < datos.size(); i++) {
            Dato d = datos.get(i);
            double cx = IZQ + slot * i + slot / 2;
            double alto = d.valor() / tope * ph * progreso;
            if (hover == i) {
                g.setColor(new Color(0xF0F5F6));
                g.fill(new RoundRectangle2D.Double(IZQ + slot * i + 3, SUP, slot - 6, ph, 10, 10));
            }
            if (alto > 0.5) {
                double x = cx - bw / 2, y = SUP + ph - alto;
                Path2D barra = new Path2D.Double();
                double r = Math.min(9, Math.min(bw / 2, alto));
                barra.moveTo(x, y + alto);
                barra.lineTo(x, y + r);
                barra.quadTo(x, y, x + r, y);
                barra.lineTo(x + bw - r, y);
                barra.quadTo(x + bw, y, x + bw, y + r);
                barra.lineTo(x + bw, y + alto);
                barra.closePath();
                Color base = Tema.SERIE[i % Tema.SERIE.length];
                if (datos.size() > 0 && color != null) base = color;
                g.setPaint(new GradientPaint(0, (float) y, Tema.mezclar(base, Color.WHITE, hover == i ? 0.12f : 0.22f), 0, (float) (y + alto), base));
                g.fill(barra);
            }
            g.setFont(Tema.negrita(12));
            g.setColor(Tema.alfa(Tema.TEXTO, (int) (255 * Math.min(1f, progreso * 1.3f))));
            String v = Tema.numero(Math.round(d.valor()));
            FontMetrics fv = g.getFontMetrics();
            g.drawString(v, (float) (cx - fv.stringWidth(v) / 2.0), (float) (SUP + ph - alto - 6));
            g.setFont(Tema.normal(11));
            g.setColor(hover == i ? Tema.TEXTO : Tema.TEXTO_SUAVE);
            FontMetrics fe = g.getFontMetrics();
            if (rotado) {
                Graphics2D gr = (Graphics2D) g.create();
                gr.translate(cx + 5, SUP + ph + 16);
                gr.rotate(-Math.PI / 6);
                String er = Tema.ajustar(d.etiqueta(), fe, 150);
                gr.drawString(er, -fe.stringWidth(er), 0);
                gr.dispose();
                continue;
            }
            int maxE = (int) slot - 8;
            String et = d.etiqueta();
            String l1 = et, l2 = null;
            if (fe.stringWidth(et) > maxE && et.contains(" ")) {
                int corte = et.lastIndexOf(' ');
                while (corte > 0 && fe.stringWidth(et.substring(0, corte)) > maxE) corte = et.lastIndexOf(' ', corte - 1);
                if (corte > 0) { l1 = et.substring(0, corte); l2 = et.substring(corte + 1); }
            }
            l1 = Tema.ajustar(l1, fe, maxE);
            if (l2 != null) {
                l2 = Tema.ajustar(l2, fe, maxE);
                g.drawString(l1, (float) (cx - fe.stringWidth(l1) / 2.0), h - 20);
                g.drawString(l2, (float) (cx - fe.stringWidth(l2) / 2.0), h - 7);
            } else {
                g.drawString(l1, (float) (cx - fe.stringWidth(l1) / 2.0), h - 12);
            }
        }
        if (hover >= 0 && hover < datos.size()) tooltip(g, hover, IZQ + slot * hover + slot / 2, w);
        g.dispose();
    }

    private void tooltip(Graphics2D g, int i, double cx, int w) {
        Dato d = datos.get(i);
        g.setFont(Tema.negrita(12));
        FontMetrics f1 = g.getFontMetrics();
        String l1 = d.etiqueta();
        String l2 = Tema.numero(Math.round(d.valor())) + " " + unidad;
        int tw = Math.max(f1.stringWidth(l1), g.getFontMetrics(Tema.normal(12)).stringWidth(l2)) + 24;
        int th = 48;
        int x = (int) Math.max(4, Math.min(w - tw - 4, cx - tw / 2.0));
        int y = 2;
        g.setColor(new Color(0x12262B));
        g.fill(new RoundRectangle2D.Float(x, y, tw, th, 10, 10));
        g.setColor(Color.WHITE);
        g.drawString(l1, x + 12, y + 19);
        g.setFont(Tema.normal(12));
        g.setColor(new Color(0xB5C8CE));
        g.drawString(l2, x + 12, y + 37);
    }
}
