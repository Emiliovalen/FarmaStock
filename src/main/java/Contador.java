import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.Line2D;
import java.awt.geom.RoundRectangle2D;
import java.util.function.IntConsumer;

/** Selector numérico con botones − y +. */
public class Contador extends JComponent {
    private final JTextField campo = new JTextField();
    private int min, max, valor;
    private IntConsumer alCambiar;
    private boolean enfocado;
    private boolean actualizando;

    public Contador(int min, int max, int inicial) {
        this.min = min;
        this.max = max;
        this.valor = inicial;
        setOpaque(false);
        setLayout(null);
        campo.setBorder(BorderFactory.createEmptyBorder());
        campo.setOpaque(false);
        campo.setHorizontalAlignment(SwingConstants.CENTER);
        campo.setFont(Tema.negrita(15));
        campo.setForeground(Tema.TEXTO);
        campo.setCaretColor(Tema.PRIMARIO);
        campo.setSelectionColor(new Color(0xB4E4DD));
        campo.setText(String.valueOf(inicial));
        campo.addFocusListener(new FocusAdapter() {
            @Override public void focusGained(FocusEvent e) { enfocado = true; campo.selectAll(); repaint(); }
            @Override public void focusLost(FocusEvent e) { enfocado = false; fijar(valor, true); repaint(); }
        });
        campo.getDocument().addDocumentListener(new DocumentListener() {
            void c() {
                if (actualizando) return;
                try {
                    int v = Integer.parseInt(campo.getText().trim());
                    valor = Math.max(min, Math.min(this_max(), v));
                    if (alCambiar != null) alCambiar.accept(valor);
                } catch (NumberFormatException ignorar) { }
            }
            public void insertUpdate(DocumentEvent e) { c(); }
            public void removeUpdate(DocumentEvent e) { c(); }
            public void changedUpdate(DocumentEvent e) { }
        });
        add(campo);
        campo.addKeyListener(new KeyAdapter() {
            @Override public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_UP) fijar(valor + 1, true);
                if (e.getKeyCode() == KeyEvent.VK_DOWN) fijar(valor - 1, true);
            }
        });
        MouseAdapter ma = new MouseAdapter() {
            @Override public void mousePressed(MouseEvent e) {
                if (e.getX() < 42) fijar(valor - 1, true);
                else if (e.getX() > getWidth() - 42) fijar(valor + 1, true);
            }
            @Override public void mouseMoved(MouseEvent e) {
                boolean borde = e.getX() < 42 || e.getX() > getWidth() - 42;
                setCursor(Cursor.getPredefinedCursor(borde ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));
            }
        };
        addMouseListener(ma);
        addMouseMotionListener(ma);
    }

    private int this_max() { return max; }

    public void alCambiar(IntConsumer c) { this.alCambiar = c; }
    public int getValor() { return valor; }
    public void setMax(int m) { max = m; }
    public JTextField campo() { return campo; }

    public void fijar(int v, boolean notificar) {
        v = Math.max(min, Math.min(max, v));
        boolean cambio = v != valor;
        valor = v;
        actualizando = true;
        campo.setText(String.valueOf(v));
        actualizando = false;
        if (cambio && notificar && alCambiar != null) alCambiar.accept(v);
        repaint();
    }

    @Override public boolean requestFocusInWindow() { return campo.requestFocusInWindow(); }
    @Override public Dimension getPreferredSize() { return new Dimension(150, 42); }
    @Override public Dimension getMinimumSize() { return new Dimension(130, 42); }
    @Override public Dimension getMaximumSize() { return new Dimension(Integer.MAX_VALUE, 42); }

    @Override public void doLayout() { campo.setBounds(44, 0, Math.max(10, getWidth() - 88), getHeight()); }

    @Override protected void paintComponent(Graphics g0) {
        Graphics2D g = Tema.calidad(g0);
        int w = getWidth(), h = getHeight();
        g.setColor(enfocado ? Color.WHITE : new Color(0xF7F9FA));
        g.fill(new RoundRectangle2D.Float(0, 0, w, h, 11, 11));
        if (enfocado) {
            g.setColor(Tema.alfa(Tema.PRIMARIO, 40));
            g.setStroke(new BasicStroke(4f));
            g.draw(new RoundRectangle2D.Float(1, 1, w - 2, h - 2, 11, 11));
        }
        g.setColor(enfocado ? Tema.PRIMARIO : Tema.BORDE);
        g.setStroke(new BasicStroke(enfocado ? 1.5f : 1f));
        g.draw(new RoundRectangle2D.Float(.75f, .75f, w - 1.5f, h - 1.5f, 11, 11));
        g.setColor(Tema.BORDE);
        g.setStroke(new BasicStroke(1f));
        g.draw(new Line2D.Float(42, 9, 42, h - 9));
        g.draw(new Line2D.Float(w - 42, 9, w - 42, h - 9));
        g.setColor(valor > min ? Tema.TEXTO_SUAVE : new Color(0xC3CDD2));
        g.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(new Line2D.Float(15, h / 2f, 27, h / 2f));
        g.setColor(valor < max ? Tema.TEXTO_SUAVE : new Color(0xC3CDD2));
        g.draw(new Line2D.Float(w - 27, h / 2f, w - 15, h / 2f));
        g.draw(new Line2D.Float(w - 21, h / 2f - 6, w - 21, h / 2f + 6));
        g.dispose();
    }
}
