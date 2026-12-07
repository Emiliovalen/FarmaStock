import javax.swing.*;
import java.awt.*;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.List;

/** Lista de barras horizontales (ranking) con animación de entrada. */
public class GraficoBarrasH extends JComponent {
    public record Fila(String etiqueta, double valor, String texto, Color color) { }

    private List<Fila> filas = new ArrayList<>();
    private float progreso = 1f;
    private final Timer anim;
    private long t0;
    private static final int FILA = 44;

    public GraficoBarrasH() {
        setOpaque(false);
        anim = new Timer(16, e -> {
            float t = (System.currentTimeMillis() - t0) / 700f;
            if (t >= 1f) { t = 1f; ((Timer) e.getSource()).stop(); }
            progreso = 1f - (float) Math.pow(1 - t, 3);
            repaint();
        });
    }

    public void setFilas(List<Fila> f) {
        filas = new ArrayList<>(f);
        progreso = 0; t0 = System.currentTimeMillis(); anim.start();
        revalidate(); repaint();
    }

    @Override public void removeNotify() { anim.stop(); super.removeNotify(); }
    @Override public Dimension getPreferredSize() { return new Dimension(300, Math.max(60, filas.size() * FILA)); }

    @Override protected void paintComponent(Graphics g0) {
        Graphics2D g = Tema.calidad(g0);
        int w = getWidth();
        if (filas.isEmpty()) {
            g.setFont(Tema.normal(13));
            g.setColor(Tema.TEXTO_TENUE);
            g.drawString("Sin datos para mostrar", 4, 28);
            g.dispose();
            return;
        }
        double max = filas.stream().mapToDouble(Fila::valor).max().orElse(1);
        if (max <= 0) max = 1;
        int etiquetaW = Math.min(190, w / 3);
        int valorW = 110;
        int barraX = etiquetaW + 8, barraW = Math.max(40, w - barraX - valorW - 8);
        for (int i = 0; i < filas.size(); i++) {
            Fila f = filas.get(i);
            int y = i * FILA;
            g.setFont(Tema.normal(13));
            g.setColor(Tema.TEXTO);
            FontMetrics fm = g.getFontMetrics();
            g.drawString(Tema.ajustar(f.etiqueta(), fm, etiquetaW), 0, y + (FILA - fm.getHeight()) / 2 + fm.getAscent());
            g.setColor(new Color(0xEDF2F4));
            g.fill(new RoundRectangle2D.Float(barraX, y + FILA / 2f - 6, barraW, 12, 12, 12));
            double largo = f.valor() / max * barraW * progreso;
            if (largo > 0.5) {
                g.setPaint(new GradientPaint(barraX, 0, Tema.mezclar(f.color(), Color.WHITE, 0.25f), barraX + (float) largo, 0, f.color()));
                g.fill(new RoundRectangle2D.Double(barraX, y + FILA / 2.0 - 6, Math.max(12, largo), 12, 12, 12));
            }
            g.setFont(Tema.negrita(13));
            g.setColor(Tema.TEXTO);
            fm = g.getFontMetrics();
            g.drawString(f.texto(), w - fm.stringWidth(f.texto()), y + (FILA - fm.getHeight()) / 2 + fm.getAscent());
        }
        g.dispose();
    }
}
