import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.function.DoubleConsumer;

public class SimuladorFermat{

    // Colores de la interfaz
    static final Color TINTA = new Color(30, 40, 60);
    static final Color GRIS = new Color(110, 120, 140);
    static final Color FONDO_CONTROLES = new Color(240, 242, 246);
    static final Color ROJO = new Color(200, 40, 30);      // rayo refractado
    static final Color VIOLETA = new Color(125, 60, 170);  // recta directa
    static final Color VERDE = new Color(30, 125, 65);

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            JFrame ventana = new JFrame("Principio de Fermat – Refracción de la luz");
            ventana.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

            PanelSimulacion sim = new PanelSimulacion();
            ventana.setLayout(new BorderLayout());
            ventana.add(sim, BorderLayout.CENTER);
            ventana.add(crearControles(sim), BorderLayout.SOUTH);

            ventana.pack();
            ventana.setMinimumSize(new Dimension(960, 680));
            ventana.setLocationRelativeTo(null);
            ventana.setVisible(true);
        });
    }

    // =====================================================
    //  CONTROLES (tarjetas con sliders, botón e interruptor)
    // =====================================================

    static Timer timerRestaurar;   // animación del botón "Restaurar"

    static JPanel crearControles(PanelSimulacion sim) {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBackground(FONDO_CONTROLES);
        panel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, new Color(200, 205, 215)),
                BorderFactory.createEmptyBorder(10, 16, 12, 16)));

        List<JSlider> sliders = new ArrayList<>();

        // filaSlider(nombre, unidad, mínimo, máximo, valor inicial, factor, variable que modifica)
        // El slider trabaja con enteros; valor real = entero / factor
        JPanel geometria = tarjeta("GEOMETRÍA",
                filaSlider("h1 · altura de A", "cm", 10, 150, 50, 10.0, v -> sim.h1 = v, sim, sliders),
                filaSlider("h2 · profundidad de B", "cm", 10, 150, 80, 10.0, v -> sim.h2 = v, sim, sliders),
                filaSlider("W · separación", "cm", 20, 300, 150, 10.0, v -> sim.W = v, sim, sliders));

        JPanel velocidades = tarjeta("VELOCIDADES (múltiplos de c)",
                filaSlider("v1 · medio de arriba", "c", 30, 100, 100, 100.0, v -> sim.v1 = v, sim, sliders),
                filaSlider("v2 · medio de abajo", "c", 30, 100, 75, 100.0, v -> sim.v2 = v, sim, sliders));

        // --- Tarjeta de opciones: botón animado + interruptor ---
        BotonAnimado restaurar = new BotonAnimado("Restaurar caso de prueba");
        restaurar.addActionListener(e -> restaurarAnimado(sliders, sim));
        JPanel filaBoton = new JPanel(new BorderLayout());
        filaBoton.setOpaque(false);
        filaBoton.add(restaurar, BorderLayout.CENTER);

        JPanel filaInterruptor = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        filaInterruptor.setOpaque(false);
        filaInterruptor.add(new Interruptor(false, activo -> sim.setAnimar(activo)));
        JLabel etSwitch = new JLabel("Carrera de fotones");
        etSwitch.setFont(new Font("SansSerif", Font.PLAIN, 13));
        etSwitch.setForeground(TINTA);
        filaInterruptor.add(etSwitch);

        JLabel pista = new JLabel("Compara el tiempo de cada camino");
        pista.setFont(new Font("SansSerif", Font.ITALIC, 11));
        pista.setForeground(GRIS);

        JPanel opciones = tarjeta("OPCIONES", filaBoton, filaInterruptor, pista);

        GridBagConstraints c = new GridBagConstraints();
        c.fill = GridBagConstraints.BOTH;
        c.weighty = 1;
        c.gridx = 0; c.weightx = 0.40; c.insets = new Insets(0, 0, 0, 12);
        panel.add(geometria, c);
        c.gridx = 1; c.weightx = 0.34;
        panel.add(velocidades, c);
        c.gridx = 2; c.weightx = 0.26; c.insets = new Insets(0, 0, 0, 0);
        panel.add(opciones, c);

        return panel;
    }

    /** Tarjeta blanca con título pequeño y una columna de filas */
    static JPanel tarjeta(String titulo, JComponent... filas) {
        JPanel t = new JPanel(new BorderLayout(0, 6));
        t.setBackground(Color.WHITE);
        t.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(212, 217, 226), 1),
                BorderFactory.createEmptyBorder(8, 12, 10, 12)));
        JLabel et = new JLabel(titulo);
        et.setFont(new Font("SansSerif", Font.BOLD, 11));
        et.setForeground(GRIS);
        t.add(et, BorderLayout.NORTH);

        JPanel cuerpo = new JPanel(new GridLayout(filas.length, 1, 0, 4));
        cuerpo.setOpaque(false);
        for (JComponent f : filas) {
            cuerpo.add(f);
        }
        t.add(cuerpo, BorderLayout.CENTER);
        return t;
    }

    /** Fila: nombre | slider | valor actual */
    static JPanel filaSlider(String nombre, String unidad, int min, int max, int ini,
                             double factor, DoubleConsumer setter,
                             PanelSimulacion sim, List<JSlider> sliders) {
        JSlider s = new JSlider(min, max, ini);
        s.setOpaque(false);
        s.setFocusable(false);
        s.setPreferredSize(new Dimension(110, 22));
        s.putClientProperty("ini", ini);   // guardamos el valor base para restaurar

        JLabel etiqueta = new JLabel(nombre);
        etiqueta.setFont(new Font("SansSerif", Font.PLAIN, 12));
        etiqueta.setForeground(TINTA);
        etiqueta.setPreferredSize(new Dimension(132, 20));

        JLabel valorEt = new JLabel("", SwingConstants.RIGHT);
        valorEt.setFont(new Font("Monospaced", Font.BOLD, 12));
        valorEt.setForeground(TINTA);
        valorEt.setPreferredSize(new Dimension(76, 20));

        Runnable actualizar = () -> {
            double valor = s.getValue() / factor;
            setter.accept(valor);
            valorEt.setText(String.format(Locale.US, "%.2f %s", valor, unidad));
            sim.repaint();
        };
        s.addChangeListener(e -> actualizar.run());
        actualizar.run();
        sliders.add(s);

        JPanel p = new JPanel(new BorderLayout(8, 0));
        p.setOpaque(false);
        p.add(etiqueta, BorderLayout.WEST);
        p.add(s, BorderLayout.CENTER);
        p.add(valorEt, BorderLayout.EAST);
        return p;
    }

    /** Los sliders se deslizan suavemente hasta los valores del caso de prueba */
    static void restaurarAnimado(List<JSlider> sliders, PanelSimulacion sim) {
        if (timerRestaurar != null) {
            timerRestaurar.stop();
        }
        timerRestaurar = new Timer(15, e -> {
            boolean terminado = true;
            for (JSlider s : sliders) {
                int meta = (Integer) s.getClientProperty("ini");
                int actual = s.getValue();
                if (actual != meta) {
                    int paso = (int) Math.round((meta - actual) * 0.2);   // frena al acercarse
                    if (paso == 0) {
                        paso = meta > actual ? 1 : -1;
                    }
                    s.setValue(actual + paso);
                    terminado = false;
                }
            }
            if (terminado) {
                ((Timer) e.getSource()).stop();
                sim.reiniciarAnimacion();
            }
        });
        timerRestaurar.start();
    }

    /** Mezcla dos colores: t = 0 da a, t = 1 da b */
    static Color mezclar(Color a, Color b, float t) {
        return new Color(
                Math.round(a.getRed() + (b.getRed() - a.getRed()) * t),
                Math.round(a.getGreen() + (b.getGreen() - a.getGreen()) * t),
                Math.round(a.getBlue() + (b.getBlue() - a.getBlue()) * t));
    }

    /** Botón redondeado: cambia de color suavemente al pasar el mouse y se hunde al presionarlo */
    static class BotonAnimado extends JButton {
        private float hover = 0f;          // 0 = normal, 1 = mouse encima
        private boolean encima = false;
        private boolean presionado = false;
        private Timer anim;

        BotonAnimado(String texto) {
            super(texto);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setFocusable(false);
            setForeground(Color.WHITE);
            setFont(new Font("SansSerif", Font.BOLD, 13));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setPreferredSize(new Dimension(180, 26));

            anim = new Timer(15, e -> {
                float meta = encima ? 1f : 0f;
                hover += (meta - hover) * 0.25f;
                if (Math.abs(meta - hover) < 0.01f) {
                    hover = meta;
                    ((Timer) e.getSource()).stop();
                }
                repaint();
            });
            addMouseListener(new MouseAdapter() {
                @Override public void mouseEntered(MouseEvent e) { encima = true; anim.start(); }
                @Override public void mouseExited(MouseEvent e) { encima = false; presionado = false; anim.start(); }
                @Override public void mousePressed(MouseEvent e) { presionado = true; repaint(); }
                @Override public void mouseReleased(MouseEvent e) { presionado = false; repaint(); }
            });
        }

        @Override
        protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

            int w = getWidth();
            int h = getHeight();
            Color base = mezclar(new Color(60, 110, 185), new Color(33, 76, 150), hover);
            if (presionado) {
                base = base.darker();
            }
            float alza = presionado ? 1.5f : -1.5f * hover;   // se levanta al pasar el mouse
            float yCuerpo = 1 + alza;

            // sombra que se intensifica con el mouse encima
            g.setColor(new Color(0, 0, 0, (int) (16 + 24 * hover)));
            g.fill(new RoundRectangle2D.Float(1, 3, w - 2, h - 4, 12, 12));
            // cuerpo
            g.setColor(base);
            g.fill(new RoundRectangle2D.Float(0, yCuerpo, w, h - 4, 12, 12));

            g.setFont(getFont());
            FontMetrics fm = g.getFontMetrics();
            int tx = (w - fm.stringWidth(getText())) / 2;
            int ty = (int) (yCuerpo + (h - 4 + fm.getAscent() - fm.getDescent()) / 2.0);
            g.setColor(Color.WHITE);
            g.drawString(getText(), tx, ty);
            g.dispose();
        }
    }

    /** Interruptor tipo "switch" con la perilla deslizándose */
    static class Interruptor extends JComponent {
        private boolean activo;
        private float pos;               // 0 = apagado, 1 = encendido
        private Timer anim;

        Interruptor(boolean inicial, Consumer<Boolean> alCambiar) {
            activo = inicial;
            pos = inicial ? 1f : 0f;
            setPreferredSize(new Dimension(44, 22));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

            anim = new Timer(15, e -> {
                float meta = activo ? 1f : 0f;
                pos += (meta - pos) * 0.3f;
                if (Math.abs(meta - pos) < 0.02f) {
                    pos = meta;
                    ((Timer) e.getSource()).stop();
                }
                repaint();
            });
            addMouseListener(new MouseAdapter() {
                @Override public void mousePressed(MouseEvent e) {
                    activo = !activo;
                    anim.start();
                    alCambiar.accept(activo);
                }
            });
        }

        @Override
        protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int w = getWidth();
            int h = getHeight();
            g.setColor(mezclar(new Color(190, 197, 210), new Color(60, 110, 185), pos));
            g.fillRoundRect(0, 0, w, h, h, h);
            int d = h - 6;
            int x = 3 + Math.round(pos * (w - d - 6));
            g.setColor(new Color(0, 0, 0, 40));
            g.fillOval(x, 4, d, d);
            g.setColor(Color.WHITE);
            g.fillOval(x, 3, d, d);
            g.dispose();
        }
    }

    // =====================================================
    //  LIENZO PRINCIPAL
    // =====================================================

    static class PanelSimulacion extends JPanel {

        // ---- Valores del caso de prueba (Avance 1) ----
        double h1 = 5.0;    // altura de A sobre la frontera (cm)
        double h2 = 8.0;    // profundidad de B bajo la frontera (cm)
        double W  = 15.0;   // separación horizontal total (cm)
        double v1 = 1.0;    // velocidad en el medio de arriba (múltiplo de c)
        double v2 = 0.75;   // velocidad en el medio de abajo (múltiplo de c)

        // ---- Estado de la animación (opcional) ----
        boolean animar = false;
        double tau = 0;     // "reloj" de la animación, en unidades de c·t (cm)

        PanelSimulacion() {
            setPreferredSize(new Dimension(1100, 520));
            setBackground(Color.WHITE);

            // Temporizador: ~60 cuadros por segundo, solo repinta si la animación está activa
            Timer timer = new Timer(16, e -> {
                if (animar) {
                    double td = T(W * h1 / (h1 + h2));   // tiempo de la recta (el más lento)
                    tau += td / 200.0;
                    if (tau > td * 1.4) tau = 0;         // pausa corta y reinicio
                    repaint();
                }
            });
            timer.start();
        }

        void setAnimar(boolean valor) {
            animar = valor;
            tau = 0;
            repaint();
        }

        void reiniciarAnimacion() {
            tau = 0;
        }

        // =====================================================
        //  CÁLCULO (aquí está el Cálculo Diferencial)
        // =====================================================

        /** Función de tiempo: c·T(x) = sqrt(x²+h1²)/v1 + sqrt((W-x)²+h2²)/v2 */
        double T(double x) {
            return Math.sqrt(x * x + h1 * h1) / v1
                    + Math.sqrt((W - x) * (W - x) + h2 * h2) / v2;
        }

        /** Derivada: T'(x) = x/(v1·sqrt(x²+h1²)) - (W-x)/(v2·sqrt((W-x)²+h2²)) */
        double Tprima(double x) {
            return x / (v1 * Math.sqrt(x * x + h1 * h1))
                    - (W - x) / (v2 * Math.sqrt((W - x) * (W - x) + h2 * h2));
        }

        /**
         * Método de bisección sobre T'(x) = 0 en el intervalo [0, W].
         * T'(0) < 0 y T'(W) > 0, y T' es creciente, así que hay una sola raíz.
         * 100 iteraciones dan precisión de sobra (el intervalo se reduce a la mitad cada vez).
         */
        double calcularXOptimo() {
            double a = 0.0;
            double b = W;
            for (int i = 0; i < 100; i++) {
                double medio = (a + b) / 2.0;
                if (Tprima(medio) < 0) {
                    a = medio;   // la raíz está a la derecha
                } else {
                    b = medio;   // la raíz está a la izquierda
                }
            }
            return (a + b) / 2.0;
        }

        // =====================================================
        //  DIBUJO
        // =====================================================

        @Override
        protected void paintComponent(Graphics g0) {
            super.paintComponent(g0);
            Graphics2D g = (Graphics2D) g0.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);

            int ancho = getWidth();
            int alto = getHeight();
            int hudW = 290;                 // ancho del panel de resultados (derecha)
            int escenaW = ancho - hudW;     // ancho de la escena (medio 1 + medio 2)

            // ---- Escala: cuántos píxeles vale 1 cm ----
            double escala = Math.min((escenaW - 260.0) / W, (alto - 180.0) / (h1 + h2));
            double x0 = (escenaW - W * escala) / 2.0;                 // x de A en pantalla
            double yArriba = (alto - (h1 + h2) * escala) / 2.0;
            double yF = yArriba + h1 * escala;                        // y de la frontera

            // ---- Posiciones en pantalla ----
            double ax = x0, ay = yF - h1 * escala;
            double bx = x0 + W * escala, by = yF + h2 * escala;

            // ---- Resultados del cálculo ----
            double xOpt = calcularXOptimo();
            double tOpt = T(xOpt);
            double th1 = Math.toDegrees(Math.atan(xOpt / h1));
            double th2 = Math.toDegrees(Math.atan((W - xOpt) / h2));

            // Trayectoria recta A -> B: cruza la frontera en x = W·h1/(h1+h2)
            double xDir = W * h1 / (h1 + h2);
            double tDir = T(xDir);
            double ahorro = Math.max(0.0, tDir - tOpt);
            double pct = tDir > 1e-9 ? 100.0 * ahorro / tDir : 0.0;

            double cx = x0 + xOpt * escala, cy = yF;   // punto de cruce óptimo C
            double cxD = x0 + xDir * escala;           // cruce de la recta directa

            Shape clipOriginal = g.getClip();
            g.setClip(0, 0, escenaW, alto);

            // ---- Medios (colores planos) y frontera ----
            g.setColor(new Color(232, 243, 252));
            g.fill(new Rectangle2D.Double(0, 0, escenaW, yF));
            g.setColor(new Color(181, 213, 240));
            g.fill(new Rectangle2D.Double(0, yF, escenaW, alto - yF));
            g.setStroke(new BasicStroke(2.2f));
            g.setColor(TINTA);
            g.draw(new Line2D.Double(0, yF, escenaW, yF));

            // Nombres de los medios
            Font fMedio = new Font("SansSerif", Font.BOLD, 14);
            String n1 = v1 > v2 ? "AIRE" : "MEDIO 1";
            String n2 = v1 > v2 ? "AGUA" : "MEDIO 2";
            texto(g, String.format(Locale.US, "%s  (v1 = %.2fc)", n1, v1), 20, 30, fMedio, TINTA);
            texto(g, String.format(Locale.US, "%s  (v2 = %.2fc)", n2, v2), 20, alto - 20, fMedio, TINTA);

            // ---- Cotas: h1, h2, x y (W - x) ----
            Font fCota = new Font("SansSerif", Font.PLAIN, 12);
            g.setStroke(trazo(1f, 3f, 4f));
            g.setColor(GRIS);
            g.draw(new Line2D.Double(ax, ay, ax, yF));
            g.draw(new Line2D.Double(bx, yF, bx, by));
            texto(g, String.format(Locale.US, "h1 = %.2f cm", h1), ax - 10, (ay + yF) / 2 + 4,
                    fCota, TINTA, 1, null);
            texto(g, String.format(Locale.US, "h2 = %.2f cm", h2), bx + 10, (by + yF) / 2 + 4,
                    fCota, TINTA, -1, null);

            cota(g, ax, cx, yF + 28);
            texto(g, String.format(Locale.US, "x = %.3f cm", xOpt), (ax + cx) / 2, yF + 46,
                    fCota, TINTA, 0, null);
            cota(g, cx, bx, yF - 28);
            texto(g, String.format(Locale.US, "W − x = %.3f cm", W - xOpt), (cx + bx) / 2, yF - 36,
                    fCota, TINTA, 0, null);

            // ---- Trayectoria recta directa A -> B (punteada) ----
            g.setStroke(trazo(1.8f, 8f, 6f));
            g.setColor(VIOLETA);
            g.draw(new Line2D.Double(ax, ay, bx, by));

            // ---- Normal punteada simétrica en el punto de cruce ----
            double yNormSup = yF - h1 * escala * 0.92;
            double yNormInf = yF + h1 * escala * 0.92;
            g.setStroke(trazo(1.2f, 6f, 5f));
            g.setColor(new Color(70, 75, 90));
            g.draw(new Line2D.Double(cx, yNormSup, cx, yNormInf));
            double yEtNormal = Math.max(46.0, yNormSup + 4);
            texto(g, "Normal", cx + 7, yEtNormal,
                    new Font("SansSerif", Font.ITALIC, 12), TINTA);

            // ---- Rayo refractado A -> C -> B ----
            g.setStroke(new BasicStroke(2.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.setColor(ROJO);
            g.draw(new Line2D.Double(ax, ay, cx, cy));
            g.draw(new Line2D.Double(cx, cy, bx, by));
            flecha(g, ax, ay, cx, cy, 0.5, 8);
            flecha(g, cx, cy, bx, by, 0.55, 8);

            // ---- Ángulos θ1 y θ2 ----
            double r = Math.min(55.0, 0.42 * Math.min(Math.hypot(cx - ax, cy - ay),
                    Math.hypot(bx - cx, by - cy)));
            g.setColor(new Color(230, 150, 20, 70));
            g.fill(new Arc2D.Double(cx - r, cy - r, 2 * r, 2 * r, 90, th1, Arc2D.PIE));
            g.fill(new Arc2D.Double(cx - r, cy - r, 2 * r, 2 * r, 270, th2, Arc2D.PIE));
            g.setStroke(new BasicStroke(1.6f));
            g.setColor(new Color(190, 110, 0));
            g.draw(new Arc2D.Double(cx - r, cy - r, 2 * r, 2 * r, 90, th1, Arc2D.OPEN));
            g.draw(new Arc2D.Double(cx - r, cy - r, 2 * r, 2 * r, 270, th2, Arc2D.OPEN));

            Font fAng = new Font("SansSerif", Font.BOLD, 14);
            double m1 = Math.toRadians(90 + th1 / 2.0);
            double m2 = Math.toRadians(270 + th2 / 2.0);
            texto(g, "θ1", cx + (r + 16) * Math.cos(m1), cy - (r + 16) * Math.sin(m1) + 5,
                    fAng, new Color(150, 85, 0), 0, null);
            texto(g, "θ2", cx + (r + 16) * Math.cos(m2), cy - (r + 16) * Math.sin(m2) + 5,
                    fAng, new Color(120, 65, 0), 0, null);

            // ---- Fotones (opcional): salen juntos desde A ----
            if (animar) {
                double t1 = Math.hypot(xOpt, h1) / v1;
                double t2 = Math.hypot(W - xOpt, h2) / v2;
                double d1 = Math.hypot(xDir, h1) / v1;
                double d2 = Math.hypot(W - xDir, h2) / v2;
                dibujarFoton(g, foton(tau, d1, d2, ax, ay, cxD, yF, bx, by), VIOLETA);
                dibujarFoton(g, foton(tau, t1, t2, ax, ay, cx, cy, bx, by), ROJO);
            }

            // ---- Puntos A, B y C ----
            punto(g, ax, ay, "A", ROJO, ax - 20, ay - 10);
            punto(g, bx, by, "B", VERDE, bx + 20, by + 22);
            g.setColor(TINTA);
            g.fill(new Ellipse2D.Double(cx - 4, cy - 4, 8, 8));

            // ---- Barra de escala ----
            double barraCm = W >= 10 ? 5 : 1;
            double barraPx = barraCm * escala;
            double bxFin = escenaW - 30, byBarra = alto - 26;
            g.setColor(TINTA);
            g.setStroke(new BasicStroke(1.6f));
            g.draw(new Line2D.Double(bxFin - barraPx, byBarra, bxFin, byBarra));
            g.draw(new Line2D.Double(bxFin - barraPx, byBarra - 5, bxFin - barraPx, byBarra + 5));
            g.draw(new Line2D.Double(bxFin, byBarra - 5, bxFin, byBarra + 5));
            texto(g, String.format(Locale.US, "%.0f cm", barraCm), bxFin - barraPx / 2, byBarra - 8,
                    fCota, TINTA, 0, null);

            g.setClip(clipOriginal);

            dibujarHud(g, escenaW, hudW, alto, xOpt, th1, th2, tOpt, tDir, ahorro, pct);
            g.dispose();
        }

        // ---------- Panel de resultados (HUD) ----------

        private void dibujarHud(Graphics2D g, int hx, int hudW, int alto, double xOpt,
                                double th1, double th2, double tOpt, double tDir,
                                double ahorro, double pct) {
            g.setColor(new Color(247, 248, 250));
            g.fillRect(hx, 0, hudW, alto);
            g.setColor(new Color(200, 205, 215));
            g.setStroke(new BasicStroke(1f));
            g.drawLine(hx, 0, hx, alto);

            int px = hx + 20;
            int px2 = hx + hudW - 20;
            Font fEt = new Font("SansSerif", Font.PLAIN, 13);
            Font fVal = new Font("SansSerif", Font.BOLD, 13);

            texto(g, "Principio de Fermat", px, 34, new Font("SansSerif", Font.BOLD, 18), TINTA);
            texto(g, "Cálculo Diferencial · Avance 2", px, 53, new Font("SansSerif", Font.PLAIN, 12), GRIS);
            linea(g, px, px2, 66);

            texto(g, "Resultados", px, 88, new Font("SansSerif", Font.BOLD, 12), GRIS);
            filaDato(g, px, px2, 112, "x óptimo", String.format(Locale.US, "%.3f cm", xOpt),
                    fEt, new Font("SansSerif", Font.BOLD, 16), TINTA);
            filaDato(g, px, px2, 138, "θ1", String.format(Locale.US, "%.2f°", th1), fEt, fVal, TINTA);
            filaDato(g, px, px2, 164, "θ2", String.format(Locale.US, "%.2f°", th2), fEt, fVal, TINTA);
            linea(g, px, px2, 178);

            filaDato(g, px, px2, 202, "c·T(x_opt)  refractado", String.format(Locale.US, "%.4f cm", tOpt), fEt, fVal, ROJO);
            filaDato(g, px, px2, 228, "c·T  recta A–B", String.format(Locale.US, "%.4f cm", tDir), fEt, fVal, VIOLETA);
            filaDato(g, px, px2, 254, "Ahorro", String.format(Locale.US, "%.4f cm (%.2f%%)", ahorro, pct), fEt, fVal, VERDE);
            linea(g, px, px2, 268);

            // Verificación con la derivada y con la Ley de Snell
            double s1 = Math.sin(Math.toRadians(th1)) / v1;
            double s2 = Math.sin(Math.toRadians(th2)) / v2;
            texto(g, "Verificación", px, 290, new Font("SansSerif", Font.BOLD, 12), GRIS);
            Font fMono = new Font("Monospaced", Font.PLAIN, 12);
            texto(g, String.format(Locale.US, "T'(x_opt)   = %.6f", Math.abs(Tprima(xOpt))), px, 312, fMono, TINTA);
            texto(g, String.format(Locale.US, "sen θ1 / v1 = %.4f", s1), px, 332, fMono, TINTA);
            texto(g, String.format(Locale.US, "sen θ2 / v2 = %.4f", s2), px, 352, fMono, TINTA);
            linea(g, px, px2, 368);

            // Leyenda
            int ly = 392;
            g.setStroke(new BasicStroke(2.8f));
            g.setColor(ROJO);
            g.drawLine(px, ly, px + 30, ly);
            texto(g, "Rayo refractado (tiempo mínimo)", px + 40, ly + 4, fEt, TINTA);

            g.setStroke(trazo(1.8f, 7f, 5f));
            g.setColor(VIOLETA);
            g.drawLine(px, ly + 24, px + 30, ly + 24);
            texto(g, "Recta directa A–B", px + 40, ly + 28, fEt, TINTA);

            g.setStroke(trazo(1.2f, 5f, 4f));
            g.setColor(new Color(70, 75, 90));
            g.drawLine(px, ly + 48, px + 30, ly + 48);
            texto(g, "Normal", px + 40, ly + 52, fEt, TINTA);

            if (animar) {
                Font fNota = new Font("SansSerif", Font.ITALIC, 11);
                texto(g, "Los dos fotones salen a la vez desde A.", px, ly + 82, fNota, GRIS);
                texto(g, ahorro > 1e-9 ? "Llega primero el del rayo refractado."
                        : "Con v1 = v2 llegan juntos.", px, ly + 97, fNota, GRIS);
            }
        }

        private void filaDato(Graphics2D g, int x1, int x2, int y, String etiqueta, String valor,
                              Font fe, Font fv, Color cv) {
            texto(g, etiqueta, x1, y, fe, TINTA);
            texto(g, valor, x2, y, fv, cv, 1, null);
        }

        private void linea(Graphics2D g, int x1, int x2, int y) {
            g.setStroke(new BasicStroke(1f));
            g.setColor(new Color(215, 219, 228));
            g.drawLine(x1, y, x2, y);
        }

        // ---------- Utilidades de dibujo ----------

        /** Posición del fotón en el instante tau, sobre un camino A -> C -> B */
        private Point2D.Double foton(double tau, double t1, double t2,
                                     double ax, double ay, double cx, double cy,
                                     double bx, double by) {
            if (t1 > 1e-9 && tau <= t1) {
                double f = Math.max(0.0, Math.min(1.0, tau / t1));
                return new Point2D.Double(ax + (cx - ax) * f, ay + (cy - ay) * f);
            }
            if (t2 > 1e-9) {
                double f = Math.max(0.0, Math.min(1.0, (tau - t1) / t2));
                return new Point2D.Double(cx + (bx - cx) * f, cy + (by - cy) * f);
            }
            return new Point2D.Double(bx, by);
        }

        private void dibujarFoton(Graphics2D g, Point2D.Double p, Color c) {
            g.setColor(Color.WHITE);
            g.fill(new Ellipse2D.Double(p.x - 6, p.y - 6, 12, 12));
            g.setColor(c);
            g.setStroke(new BasicStroke(2.2f));
            g.draw(new Ellipse2D.Double(p.x - 6, p.y - 6, 12, 12));
        }

        /** Punta de flecha a una fracción f del segmento (x1,y1)-(x2,y2) */
        private void flecha(Graphics2D g, double x1, double y1, double x2, double y2,
                            double f, double tam) {
            double ang = Math.atan2(y2 - y1, x2 - x1);
            double px = x1 + (x2 - x1) * f;
            double py = y1 + (y2 - y1) * f;
            Path2D.Double p = new Path2D.Double();
            p.moveTo(px + tam * Math.cos(ang), py + tam * Math.sin(ang));
            p.lineTo(px + tam * Math.cos(ang + 2.5), py + tam * Math.sin(ang + 2.5));
            p.lineTo(px + tam * Math.cos(ang - 2.5), py + tam * Math.sin(ang - 2.5));
            p.closePath();
            g.fill(p);
        }

        /** Cota horizontal con topes en los extremos */
        private void cota(Graphics2D g, double x1, double x2, double y) {
            g.setColor(GRIS);
            g.setStroke(new BasicStroke(1.2f));
            g.draw(new Line2D.Double(x1, y, x2, y));
            g.draw(new Line2D.Double(x1, y - 5, x1, y + 5));
            g.draw(new Line2D.Double(x2, y - 5, x2, y + 5));
        }

        /** Punto con su letra (la letra se centra en (lx, ly)) */
        private void punto(Graphics2D g, double x, double y, String nombre, Color c,
                           double lx, double ly) {
            g.setColor(c);
            g.fill(new Ellipse2D.Double(x - 6, y - 6, 12, 12));
            g.setColor(Color.WHITE);
            g.setStroke(new BasicStroke(1.5f));
            g.draw(new Ellipse2D.Double(x - 6, y - 6, 12, 12));
            texto(g, nombre, lx, ly, new Font("SansSerif", Font.BOLD, 18), c.darker(), 0, null);
        }

        private BasicStroke trazo(float ancho, float on, float off) {
            return new BasicStroke(ancho, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER,
                    10f, new float[]{on, off}, 0f);
        }

        /** Texto alineado (alin: -1 izquierda, 0 centro, 1 derecha) con sombra opcional */
        private void texto(Graphics2D g, String s, double x, double y, Font f, Color c,
                           int alin, Color sombra) {
            g.setFont(f);
            int w = g.getFontMetrics().stringWidth(s);
            double xx = (alin == 0) ? x - w / 2.0 : (alin > 0 ? x - w : x);
            if (sombra != null) {
                g.setColor(sombra);
                g.drawString(s, (float) (xx + 1), (float) (y + 1));
            }
            g.setColor(c);
            g.drawString(s, (float) xx, (float) y);
        }

        private void texto(Graphics2D g, String s, double x, double y, Font f, Color c) {
            texto(g, s, x, y, f, c, -1, null);
        }
    }
}