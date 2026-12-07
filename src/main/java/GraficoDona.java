import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Arc2D;
import java.util.ArrayList;
import java.util.List;

/** Gráfico de dona animado con leyenda y total al centro. */
public class GraficoDona extends JComponent {
    public record Segmento(String etiqueta, double valor, Color color) { }

    private List<Segmento> segmentos = new ArrayList<>();
    private String centroTitulo = "", centroSub = "";
    private float progreso = 1f;
    private int hover = -1;
    private final Timer anim;
    private long t0;

    public GraficoDona() {
        setOpaque(false);
        anim = new Timer(16, e -> {
            float t = (System.currentTimeMillis() - t0) / 800f;
            if (t >= 1f) { t = 1f; ((Timer) e.getSource()).stop(); }
            progreso = 1f - (float) Math.pow(1 - t, 3);
            repaint();
        });
        MouseAdapter ma = new MouseAdapter() {
            @Override public void mouseMoved(MouseEvent e) { int h = bajo(e.getX(), e.getY()); if (h != hover) { hover = h; repaint(); } }
            @Override public void mouseExited(MouseEvent e) { hover = -1; repaint(); }
        };
        addMouseListener(ma);
        addMouseMotionListener(ma);
    }

    public void setDatos(List<Segmento> s, String centroTitulo, String centroSub) {
        this.segmentos = new ArrayList<>(s);
        this.centroTitulo = centroTitulo;
        this.centroSub = centroSub;
        progreso = 0; t0 = System.currentTimeMillis(); anim.start(); repaint();
    }

    @Override public void removeNotify() { anim.stop(); super.removeNotify(); }
    @Override public Dimension getPreferredSize() { return new Dimension(320, 220); }

    private double total() { return segmentos.stream().mapToDouble(Segmento::valor).sum(); }

    private boolean apilado() { return getWidth() < 330; }

    private int diametro() {
        if (apilado()) {
            int leyenda = segmentos.size() * 32;
            return Math.max(70, Math.min(Math.min(getHeight() - leyenda - 16, 170), getWidth() - 40));
        }
        return Math.max(60, Math.min(Math.min(getHeight() - 24, 190), getWidth() / 2 - 8));
    }

    private int[] caja() {
        int d = diametro();
        boolean apilado = apilado();
        int x = apilado ? (getWidth() - d) / 2 : 12;
        int y = apilado ? 6 : (getHeight() - d) / 2;
        return new int[]{x, y, d};
    }

    private int bajo(int mx, int my) {
        double tot = total();
        if (tot <= 0) return -1;
        int[] c = caja();
        double cx = c[0] + c[2] / 2.0, cy = c[1] + c[2] / 2.0;
        double dx = mx - cx, dy = my - cy;
        double dist = Math.hypot(dx, dy), r = c[2] / 2.0, grosor = c[2] * 0.19;
        if (dist > r + 4 || dist < r - grosor - 6) return -1;
        double ang = Math.toDegrees(Math.atan2(-dy, dx));
        double desde = (90 - ang + 360) % 360;
        double acum = 0;
        for (int i = 0; i < segmentos.size(); i++) {
            double ext = segmentos.get(i).valor() / tot * 360;
            if (desde >= acum && desde < acum + ext) return i;
            acum += ext;
        }
        return -1;
    }

    @Override protected void paintComponent(Graphics g0) {
        Graphics2D g = Tema.calidad(g0);
        int[] c = caja();
        int d = c[2];
        double grosor = d * 0.19;
        double tot = total();
        double inset = grosor / 2 + 5;
        double ax = c[0] + inset, ay = c[1] + inset, ad = d - 2 * inset;
        if (tot <= 0) {
            g.setColor(new Color(0xE8EEF1));
            g.setStroke(new BasicStroke((float) grosor));
            g.draw(new Arc2D.Double(ax, ay, ad, ad, 0, 360, Arc2D.OPEN));
        } else {
            double inicio = 90;
            long distintos = segmentos.stream().filter(s -> s.valor() > 0).count();
            for (int i = 0; i < segmentos.size(); i++) {
                Segmento s = segmentos.get(i);
                if (s.valor() <= 0) continue;
                double ext = s.valor() / tot * 360 * progreso;
                double hueco = distintos > 1 ? 3 : 0;
                double extDib = Math.max(0.5, ext - hueco);
                float gr = (float) (grosor + (hover == i ? 6 : 0));
                g.setColor(hover >= 0 && hover != i ? Tema.alfa(s.color(), 150) : s.color());
                g.setStroke(new BasicStroke(gr, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND));
                g.draw(new Arc2D.Double(ax, ay, ad, ad, inicio - hueco / 2 - extDib, extDib, Arc2D.OPEN));
                inicio -= ext;
            }
        }
        // centro
        String t1 = centroTitulo, t2 = centroSub;
        if (hover >= 0 && hover < segmentos.size()) {
            Segmento s = segmentos.get(hover);
            t1 = Tema.numero(Math.round(s.valor()));
            t2 = s.etiqueta();
        }
        double cx = c[0] + d / 2.0, cy = c[1] + d / 2.0;
        g.setFont(Tema.negrita(d >= 150 ? 28 : 22));
        g.setColor(Tema.TEXTO);
        FontMetrics fm = g.getFontMetrics();
        g.drawString(t1, (float) (cx - fm.stringWidth(t1) / 2.0), (float) (cy + fm.getAscent() / 2.0 - 8));
        g.setFont(Tema.normal(12));
        g.setColor(Tema.TEXTO_SUAVE);
        fm = g.getFontMetrics();
        String sub = Tema.ajustar(t2, fm, (int) (ad - grosor - 4));
        g.drawString(sub, (float) (cx - fm.stringWidth(sub) / 2.0), (float) (cy + fm.getAscent() / 2.0 + 12));
        // leyenda
        boolean apilado = apilado();
        int lx = apilado ? 16 : c[0] + d + 28;
        int ancho = getWidth() - lx - 12;
        int filas = segmentos.size();
        int filaH = apilado ? 32 : 40;
        int ly = apilado ? c[1] + d + 14 : (getHeight() - filas * filaH) / 2;
        for (int i = 0; i < filas; i++) {
            Segmento s = segmentos.get(i);
            int y = ly + i * filaH;
            if (hover == i) {
                g.setColor(new Color(0xF2F6F7));
                g.fillRoundRect(lx - 8, y, ancho + 12, filaH - 4, 10, 10);
            }
            g.setColor(s.color());
            g.fillRoundRect(lx, y + (filaH - 4) / 2 - 5, 10, 10, 4, 4);
            g.setFont(Tema.normal(13));
            g.setColor(Tema.TEXTO);
            FontMetrics f = g.getFontMetrics();
            int ty = y + (filaH - 4 - f.getHeight()) / 2 + f.getAscent();
            String pct = tot > 0 ? Math.round(s.valor() / tot * 100) + "%" : "0%";
            String num = Tema.numero(Math.round(s.valor()));
            g.setFont(Tema.negrita(13));
            FontMetrics fn = g.getFontMetrics();
            int anchoNum = fn.stringWidth(num);
            g.setFont(Tema.normal(12));
            int anchoPct = g.getFontMetrics().stringWidth(pct);
            g.setFont(Tema.normal(13));
            g.setColor(Tema.TEXTO);
            g.drawString(Tema.ajustar(s.etiqueta(), f, ancho - 22 - anchoNum - anchoPct - 16), lx + 20, ty);
            g.setFont(Tema.negrita(13));
            g.drawString(num, lx + ancho - anchoPct - 12 - anchoNum, ty);
            g.setFont(Tema.normal(12));
            g.setColor(Tema.TEXTO_TENUE);
            g.drawString(pct, lx + ancho - anchoPct, ty);
        }
        g.dispose();
    }
}
