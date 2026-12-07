import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.text.JTextComponent;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.RoundRectangle2D;

/** Campo de texto moderno: icono, texto de ayuda, anillo de foco y estado de error. */
public class CampoTexto extends JPanel {
    private final JTextField campo;
    private final Iconos.Tipo icono;
    private final String prefijo;
    private boolean error;
    private boolean enfocado;
    private final boolean clave;
    private boolean visible;

    public CampoTexto(String marcador, Iconos.Tipo icono) { this(marcador, icono, null, false); }

    public CampoTexto(String marcador, Iconos.Tipo icono, String prefijo, boolean clave) {
        super(null);
        this.icono = icono;
        this.prefijo = prefijo;
        this.clave = clave;
        setOpaque(false);
        campo = clave ? new Interno.Clave(marcador) : new Interno.Texto(marcador);
        campo.setBorder(BorderFactory.createEmptyBorder());
        campo.setOpaque(false);
        campo.setFont(Tema.normal(14));
        campo.setForeground(Tema.TEXTO);
        campo.setCaretColor(Tema.PRIMARIO);
        campo.setSelectionColor(new Color(0xB4E4DD));
        campo.setSelectedTextColor(Tema.TEXTO);
        campo.addFocusListener(new FocusAdapter() {
            @Override public void focusGained(FocusEvent e) { enfocado = true; repaint(); }
            @Override public void focusLost(FocusEvent e) { enfocado = false; repaint(); }
        });
        campo.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { setError(false); }
            public void removeUpdate(DocumentEvent e) { setError(false); }
            public void changedUpdate(DocumentEvent e) { }
        });
        add(campo);
        if (clave) {
            MouseAdapter ojo = new MouseAdapter() {
                @Override public void mousePressed(MouseEvent e) {
                    if (e.getX() > getWidth() - 44) {
                        visible = !visible;
                        ((JPasswordField) campo).setEchoChar(visible ? (char) 0 : '•');
                        repaint();
                    }
                }
                @Override public void mouseMoved(MouseEvent e) {
                    setCursor(Cursor.getPredefinedCursor(e.getX() > getWidth() - 44 ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));
                }
            };
            addMouseListener(ojo);
            addMouseMotionListener(ojo);
        } else {
            addMouseListener(new MouseAdapter() {
                @Override public void mousePressed(MouseEvent e) { campo.requestFocusInWindow(); }
            });
        }
    }

    public JTextField campo() { return campo; }
    public String getTexto() { return campo.getText(); }
    public void setTexto(String t) { campo.setText(t); }
    public char[] getClave() { return ((JPasswordField) campo).getPassword(); }
    public void alCambiar(Runnable r) {
        campo.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { r.run(); }
            public void removeUpdate(DocumentEvent e) { r.run(); }
            public void changedUpdate(DocumentEvent e) { r.run(); }
        });
    }

    public void setError(boolean e) { if (error != e) { error = e; repaint(); } }

    @Override public boolean requestFocusInWindow() { return campo.requestFocusInWindow(); }

    @Override public Dimension getPreferredSize() { return new Dimension(220, 42); }
    @Override public Dimension getMinimumSize() { return new Dimension(60, 42); }
    @Override public Dimension getMaximumSize() { return new Dimension(Integer.MAX_VALUE, 42); }

    private int izquierda() {
        int x = 14;
        if (icono != null) x += 18 + 10;
        return x;
    }

    @Override public void doLayout() {
        int x = izquierda();
        if (prefijo != null) x += getFontMetrics(Tema.negrita(13)).stringWidth(prefijo) + 10;
        int der = clave ? 44 : 12;
        campo.setBounds(x, 0, Math.max(10, getWidth() - x - der), getHeight());
    }

    @Override protected void paintComponent(Graphics g0) {
        Graphics2D g = Tema.calidad(g0);
        int w = getWidth(), h = getHeight();
        g.setColor(enfocado ? Color.WHITE : new Color(0xF7F9FA));
        g.fill(new RoundRectangle2D.Float(0, 0, w, h, 11, 11));
        Color borde = error ? Tema.PELIGRO : enfocado ? Tema.PRIMARIO : Tema.BORDE;
        if (enfocado || error) {
            g.setColor(Tema.alfa(error ? Tema.PELIGRO : Tema.PRIMARIO, 40));
            g.setStroke(new BasicStroke(4f));
            g.draw(new RoundRectangle2D.Float(1, 1, w - 2, h - 2, 11, 11));
        }
        g.setColor(borde);
        g.setStroke(new BasicStroke(enfocado || error ? 1.5f : 1f));
        g.draw(new RoundRectangle2D.Float(.75f, .75f, w - 1.5f, h - 1.5f, 11, 11));
        int x = 14;
        if (icono != null) {
            Iconos.de(icono, 18, enfocado ? Tema.PRIMARIO : Tema.TEXTO_TENUE).paintIcon(this, g, x, (h - 18) / 2);
            x += 28;
        }
        if (prefijo != null) {
            g.setFont(Tema.negrita(13));
            g.setColor(Tema.TEXTO_SUAVE);
            FontMetrics fm = g.getFontMetrics();
            g.drawString(prefijo, x, (h - fm.getHeight()) / 2 + fm.getAscent());
        }
        if (clave) {
            Iconos.de(visible ? Iconos.Tipo.OJO_OCULTO : Iconos.Tipo.OJO, 18, Tema.TEXTO_TENUE).paintIcon(this, g, w - 32, (h - 18) / 2);
        }
        g.dispose();
    }

    /** Campos internos que pintan el texto de ayuda. */
    private static final class Interno {
        static void marcador(Graphics g0, JTextComponent c, String texto) {
            if (texto == null || c.getDocument().getLength() > 0) return;
            Graphics2D g = Tema.calidad(g0);
            g.setFont(c.getFont());
            g.setColor(Tema.TEXTO_TENUE);
            FontMetrics fm = g.getFontMetrics();
            g.drawString(texto, c.getInsets().left, (c.getHeight() - fm.getHeight()) / 2 + fm.getAscent());
            g.dispose();
        }

        static final class Texto extends JTextField {
            private final String m;
            Texto(String m) { this.m = m; }
            @Override protected void paintComponent(Graphics g) { super.paintComponent(g); marcador(g, this, m); }
        }

        static final class Clave extends JPasswordField {
            private final String m;
            Clave(String m) { this.m = m; setEchoChar('•'); }
            @Override protected void paintComponent(Graphics g) { super.paintComponent(g); marcador(g, this, m); }
        }
    }
}
