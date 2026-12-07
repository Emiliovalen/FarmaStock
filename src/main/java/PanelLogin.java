import javax.swing.*;
import java.awt.*;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Base64;

/** Pantalla de acceso: panel de marca a la izquierda y formulario a la derecha. */
public class PanelLogin extends JPanel {
    private static final String USUARIO = "admin";
    private static final byte[] SALT = Base64.getDecoder().decode("RmFybWFjaWFVUE4tMjAyNi1sb2dpbg==");
    private static final byte[] HASH = Base64.getDecoder().decode("cPCueCFMeClDrItPoUNSjxFl+xy/dO7DzPc9L7QWW1w=");

    private static final int ANCHO_MARCA = 460;
    private static final int ANCHO_FORM = 360;

    private final Runnable alEntrar;
    private final Runnable alFallar;
    private final CampoTexto usuario = new CampoTexto("Tu usuario", Iconos.Tipo.USUARIO);
    private final CampoTexto clave = new CampoTexto("Tu contraseña", Iconos.Tipo.CANDADO, null, true);
    private final Boton entrar = new Boton("Iniciar sesión", Boton.Estilo.PRIMARIO);
    private String error;

    public PanelLogin(Runnable alEntrar, Runnable alFallar) {
        super(null);
        this.alEntrar = alEntrar;
        this.alFallar = alFallar;
        setBackground(Color.WHITE);
        add(usuario);
        add(clave);
        add(entrar);
        entrar.addActionListener(e -> autenticar());
        clave.campo().addActionListener(e -> autenticar());
        usuario.campo().addActionListener(e -> clave.requestFocusInWindow());
        usuario.alCambiar(() -> limpiarError());
        clave.alCambiar(() -> limpiarError());
    }

    public void enfocar() { usuario.requestFocusInWindow(); }

    private void limpiarError() {
        if (error != null) { error = null; repaint(); }
    }

    @Override public Dimension getPreferredSize() { return new Dimension(980, 620); }

    private int xForm() { return ANCHO_MARCA + (getWidth() - ANCHO_MARCA - ANCHO_FORM) / 2; }

    @Override public void doLayout() {
        int x = xForm(), h = getHeight();
        int y0 = h / 2 - 190;
        usuario.setBounds(x, y0 + 136, ANCHO_FORM, 42);
        clave.setBounds(x, y0 + 216, ANCHO_FORM, 42);
        entrar.setBounds(x, y0 + (error != null ? 332 : 288), ANCHO_FORM, 46);
    }

    private void autenticar() {
        char[] pass = clave.getClave();
        String user = usuario.getTexto().trim();
        entrar.setCargando(true);
        entrar.setText("Verificando…");
        new SwingWorker<Boolean, Void>() {
            @Override protected Boolean doInBackground() {
                boolean ok = user.equals(USUARIO) && verificar(pass);
                java.util.Arrays.fill(pass, '\0');
                return ok;
            }
            @Override protected void done() {
                boolean ok = false;
                try { ok = get(); } catch (Exception ignorar) { }
                entrar.setCargando(false);
                entrar.setText("Iniciar sesión");
                if (ok) { alEntrar.run(); return; }
                error = "Usuario o contraseña incorrectos.";
                usuario.setError(true);
                clave.setError(true);
                clave.setTexto("");
                clave.requestFocusInWindow();
                doLayout();
                repaint();
                if (alFallar != null) alFallar.run();
            }
        }.execute();
    }

    private boolean verificar(char[] password) {
        java.nio.ByteBuffer buffer = StandardCharsets.UTF_8.encode(java.nio.CharBuffer.wrap(password));
        byte[] bytes = new byte[buffer.remaining()];
        buffer.get(bytes);
        try {
            javax.crypto.SecretKeyFactory factory = javax.crypto.SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256");
            javax.crypto.spec.PBEKeySpec spec = new javax.crypto.spec.PBEKeySpec(password, SALT, 120000, 256);
            byte[] calculado = factory.generateSecret(spec).getEncoded();
            spec.clearPassword();
            return MessageDigest.isEqual(HASH, calculado);
        } catch (Exception ex) {
            return false;
        } finally {
            java.util.Arrays.fill(bytes, (byte) 0);
        }
    }

    @Override protected void paintComponent(Graphics g0) {
        Graphics2D g = Tema.calidad(g0);
        int w = getWidth(), h = getHeight();
        g.setColor(Color.WHITE);
        g.fillRect(0, 0, w, h);
        pintarMarca(g, h);
        pintarFormulario(g, w, h);
        g.dispose();
    }

    private void pintarFormulario(Graphics2D g, int w, int h) {
        int x = xForm(), y0 = h / 2 - 190;
        g.setFont(Tema.negrita(30));
        g.setColor(Tema.TEXTO);
        g.drawString("Bienvenido de nuevo", x, y0 + 40);
        g.setFont(Tema.normal(14));
        g.setColor(Tema.TEXTO_SUAVE);
        g.drawString("Inicia sesión para administrar tu inventario.", x, y0 + 68);
        g.setFont(Tema.negrita(12));
        g.setColor(Tema.TEXTO_SUAVE);
        g.drawString("Usuario", x, y0 + 126);
        g.drawString("Contraseña", x, y0 + 206);
        if (error != null) {
            int by = y0 + 274;
            g.setColor(Tema.PELIGRO_SUAVE);
            g.fill(new RoundRectangle2D.Float(x, by, ANCHO_FORM, 40, 11, 11));
            g.setColor(Tema.alfa(Tema.PELIGRO, 70));
            g.draw(new RoundRectangle2D.Float(x + .5f, by + .5f, ANCHO_FORM - 1, 39, 11, 11));
            Iconos.de(Iconos.Tipo.ALERTA, 17, Tema.PELIGRO).paintIcon(this, g, x + 12, by + 11);
            g.setFont(Tema.negrita(13));
            g.setColor(new Color(0x9B2020));
            g.drawString(error, x + 38, by + 25);
        }
        g.setFont(Tema.normal(12));
        g.setColor(Tema.TEXTO_TENUE);
        String pie = "© 2026 FarmaStock · Acceso autorizado";
        g.drawString(pie, ANCHO_MARCA + (w - ANCHO_MARCA - g.getFontMetrics().stringWidth(pie)) / 2, h - 28);
    }

    private void pintarMarca(Graphics2D g, int h) {
        int w = ANCHO_MARCA;
        Shape clip = g.getClip();
        g.clipRect(0, 0, w, h);
        g.setPaint(new GradientPaint(0, 0, new Color(0x0F5F59), w, h, new Color(0x062B29)));
        g.fillRect(0, 0, w, h);
        g.setColor(new Color(45, 212, 191, 30));
        g.fill(new Ellipse2D.Float(w - 230, -120, 400, 400));
        g.setColor(new Color(255, 255, 255, 10));
        g.fill(new Ellipse2D.Float(-140, h - 280, 420, 420));
        g.setColor(new Color(255, 255, 255, 14));
        for (int i = 0; i < 6; i++) for (int j = 0; j < 4; j++) g.fill(new Ellipse2D.Float(w - 150 + i * 18, h - 330 + j * 18, 3, 3));

        Iconos.logo(g, 48, 48, 52);
        g.setFont(Tema.negrita(24));
        g.setColor(Color.WHITE);
        g.drawString("FarmaStock", 114, 80);

        g.setFont(Tema.negrita(34));
        g.drawString("Tu farmacia,", 48, 190);
        g.drawString("siempre bajo", 48, 232);
        g.setColor(Tema.ACENTO_CLARO);
        g.drawString("control.", 48, 274);
        g.setFont(Tema.normal(15));
        g.setColor(new Color(0xB5D7D3));
        g.drawString("Controla existencias, vencimientos y almacenes", 48, 312);
        g.drawString("en un solo lugar.", 48, 334);

        // tarjetas de vidrio decorativas
        tarjetaVidrio(g, 48, 380, 264, 118);
        g.setFont(Tema.normal(12));
        g.setColor(new Color(0xB5D7D3));
        g.drawString("Stock total", 68, 408);
        g.setFont(Tema.negrita(26));
        g.setColor(Color.WHITE);
        g.drawString("1,248", 68, 442);
        int[] alto = {18, 28, 22, 40, 32, 50, 44};
        for (int i = 0; i < alto.length; i++) {
            g.setColor(i == alto.length - 1 ? Tema.ACENTO_CLARO : new Color(255, 255, 255, 60));
            g.fill(new RoundRectangle2D.Float(68 + i * 12, 482 - alto[i] * 0.6f - 20, 8, alto[i] * 0.6f, 4, 4));
        }
        g.setColor(new Color(0x34D399));
        g.fill(new RoundRectangle2D.Float(212, 398, 84, 24, 24, 24));
        g.setFont(Tema.negrita(11));
        g.setColor(new Color(0x053B2B));
        g.drawString("+12% mes", 224, 414);

        tarjetaVidrio(g, 200, 468, 214, 76);
        g.setColor(new Color(0x34D399));
        g.fill(new Ellipse2D.Float(218, 488, 36, 36));
        Iconos.de(Iconos.Tipo.CHECK, 18, new Color(0x053B2B)).paintIcon(this, g, 227, 497);
        g.setFont(Tema.negrita(13));
        g.setColor(Color.WHITE);
        g.drawString("Inventario al día", 266, 502);
        g.setFont(Tema.normal(12));
        g.setColor(new Color(0xB5D7D3));
        g.drawString("0 productos vencidos", 266, 520);
        g.setClip(clip);
    }

    private static void tarjetaVidrio(Graphics2D g, int x, int y, int w, int h) {
        g.setColor(new Color(0, 0, 0, 40));
        g.fill(new RoundRectangle2D.Float(x, y + 6, w, h, 20, 20));
        g.setPaint(new GradientPaint(x, y, new Color(255, 255, 255, 46), x, y + h, new Color(255, 255, 255, 18)));
        g.fill(new RoundRectangle2D.Float(x, y, w, h, 20, 20));
        g.setColor(new Color(255, 255, 255, 50));
        g.setStroke(new BasicStroke(1f));
        g.draw(new RoundRectangle2D.Float(x + .5f, y + .5f, w - 1, h - 1, 20, 20));
    }
}
