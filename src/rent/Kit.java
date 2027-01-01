package rent;

import java.awt.*;
import java.awt.event.*;
import java.awt.geom.*;
import java.io.IOException;
import java.io.InputStream;
import java.util.function.*;
import javax.swing.*;
import javax.swing.border.EmptyBorder;

/** Colours, fonts and the few controls the app is made of. */
final class Kit {
    static final Color WALL = new Color(0xFF7A1F), HOLE = new Color(0xD95B08), INK = new Color(0x171A1F), PAPER = new Color(0xFFFFFF), TAPE = new Color(0x0B6E78), SOFT = new Color(0xE4E8EC), RED = new Color(0xC91F2E);
    private static final Font TAPE_FONT = font("tape.ttf"), BODY = font("overpass-400.ttf"), BOLD = font("overpass-800.ttf");
    static final boolean CALM = "1".equals(System.getenv("DESK_CALM"));

    private Kit() {}

    private static Font font(String file) {
        try (InputStream in = Kit.class.getResourceAsStream("fonts/" + file)) {
            return Font.createFont(Font.TRUETYPE_FONT, in);
        } catch (IOException | FontFormatException | NullPointerException e) {
            return new Font(Font.SANS_SERIF, Font.PLAIN, 1);
        }
    }
    static Font tape(float size) { return TAPE_FONT.deriveFont(size); }
    static Font body(float size) { return BODY.deriveFont(size); }
    static Font bold(float size) { return BOLD.deriveFont(size); }
    static String rupees(int n) {
        String s = Integer.toString(n), end = s.length() > 3 ? s.substring(s.length() - 3) : s;
        StringBuilder front = new StringBuilder(s.length() > 3 ? s.substring(0, s.length() - 3) : "");
        for (int i = front.length() - 2; i > 0; i -= 2) front.insert(i, ',');
        return "Rs " + (front.length() > 0 ? front + "," : "") + end;
    }
    static Graphics2D smooth(Graphics g) {
        Graphics2D a = (Graphics2D) g.create();
        a.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        a.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        a.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        return a;
    }
    static void middle(Graphics2D g, String s, double x, double y) { g.drawString(s, (float) (x - g.getFontMetrics().stringWidth(s) / 2.0), (float) y); }

    /** A flat button. `on` keeps it pressed in, for choices. */
    static class Press extends JButton {
        private final Color back, front;
        private boolean on;
        Press(String text, Color back, Color front, Runnable then) {
            super(text);
            this.back = back;
            this.front = front;
            setFont(bold(17));
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setOpaque(false);
            setBorder(new EmptyBorder(9, 18, 7, 18));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            addActionListener(e -> then.run());
            getInputMap().put(KeyStroke.getKeyStroke("ENTER"), "pressed");
            getInputMap().put(KeyStroke.getKeyStroke("released ENTER"), "released");
        }
        Press on(boolean now) { on = now; getAccessibleContext().setAccessibleDescription(now ? "chosen" : null); repaint(); return this; }
        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = smooth(g0);
            boolean hot = getModel().isRollover() || getModel().isPressed();
            g.setColor(!isEnabled() ? SOFT : on ? WALL : hot ? mix(back, INK, .18) : back);
            g.fill(new RoundRectangle2D.Double(0, 0, getWidth(), getHeight(), 12, 12));
            if (isFocusOwner()) {
                g.setColor(on ? INK : front);
                g.setStroke(new BasicStroke(2.5f));
                g.draw(new RoundRectangle2D.Double(4, 4, getWidth() - 8, getHeight() - 8, 7, 7));
            }
            g.setFont(getFont());
            g.setColor(on ? INK : front);
            FontMetrics m = g.getFontMetrics();
            middle(g, getText(), getWidth() / 2.0, (getHeight() + m.getAscent() - m.getDescent()) / 2.0 + 1);
            g.dispose();
        }
    }
    static Press bright(String text, Runnable then) { return new Press(text, TAPE, Color.WHITE, then); }
    static Press quiet(String text, Runnable then) { return new Press(text, SOFT, INK, then); }

    static Color mix(Color a, Color b, double part) {
        return new Color((int) (a.getRed() + (b.getRed() - a.getRed()) * part), (int) (a.getGreen() + (b.getGreen() - a.getGreen()) * part), (int) (a.getBlue() + (b.getBlue() - a.getBlue()) * part));
    }
    /** Words pressed into plastic tape by a label maker. */
    static void strip(Graphics2D g, String s, double x, double y, float size, Color color) {
        g.setFont(tape(size));
        FontMetrics m = g.getFontMetrics();
        double gap = size * .1, w = gap * (s.length() - 1), pad = size * .55, h = size * 1.45;
        for (char c : s.toCharArray()) w += m.charWidth(c);
        g.setColor(color);
        g.fill(new RoundRectangle2D.Double(x, y, w + pad * 2, h, size * .2, size * .2));
        g.setColor(mix(color, Color.WHITE, .22));
        g.fill(new Rectangle2D.Double(x, y + h * .06, w + pad * 2, h * .05));
        double at = x + pad;
        for (char c : s.toCharArray()) {
            g.setColor(mix(color, Color.BLACK, .45));
            g.drawString(String.valueOf(c), (float) at + 1.5f, (float) (y + h * .72) + 1.5f);
            g.setColor(Color.WHITE);
            g.drawString(String.valueOf(c), (float) at, (float) (y + h * .72));
            at += m.charWidth(c) + gap;
        }
    }
    static JComponent strip(String s, float size, Color color) {
        return new JComponent() {
            { setToolTipText(null); setName(s); }
            @Override public Dimension getPreferredSize() { double w = getFontMetrics(tape(size)).stringWidth(s) + size * .1 * (s.length() - 1) + size * 1.1; return new Dimension((int) Math.ceil(w) + 2, (int) Math.ceil(size * 1.45) + 2); }
            @Override protected void paintComponent(Graphics g0) { Graphics2D g = smooth(g0); strip(g, s, 0, 0, size, color); g.dispose(); }
        };
    }
    static JLabel label(String text, Font font, Color color) {
        JLabel l = new JLabel(text);
        l.setFont(font);
        l.setForeground(color);
        return l;
    }
    static <T extends JComponent> T input(T field) {
        field.setFont(body(18));
        field.setForeground(INK);
        field.setBackground(Color.WHITE);
        field.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(0, 0, 3, 0, INK), new EmptyBorder(5, 9, 3, 9)));
        field.addFocusListener(new FocusAdapter() {
            @Override public void focusGained(FocusEvent e) { field.setBackground(new Color(0xFFE9DA)); }
            @Override public void focusLost(FocusEvent e) { field.setBackground(Color.WHITE); }
        });
        return field;
    }
    /** A column of labelled inputs, as wide as its panel. */
    static JPanel form(Object... parts) {
        JPanel p = new JPanel(new GridBagLayout());
        p.setOpaque(false);
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        JLabel before = null;
        for (Object part : parts) {
            if (part instanceof String s) {
                before = label(s, bold(15), INK);
                c.insets = new Insets(7, 0, 0, 0);
                p.add(before, c);
            } else {
                JComponent j = (JComponent) part;
                if (before != null) before.setLabelFor(j);
                before = null;
                c.insets = new Insets(1, 0, 0, 0);
                p.add(j, c);
            }
        }
        return p;
    }
    /** Labelled inputs side by side. */
    static JPanel pair(Object... parts) { JPanel p = new JPanel(new GridLayout(1, 0, 10, 0)); p.setOpaque(false); for (int i = 0; i < parts.length; i += 2) p.add(form(parts[i], parts[i + 1])); return p; }
    static JPanel row(JComponent... parts) {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        p.setOpaque(false);
        p.setBorder(new EmptyBorder(12, 0, 0, 0));
        for (JComponent j : parts) p.add(j);
        ((FlowLayout) p.getLayout()).setAlignOnBaseline(true);
        return p;
    }

    /** A number with a minus and a plus. */
    static final class Count extends JPanel {
        private final int least, most;
        private final JLabel shown = label("", tape(24), INK);
        private final IntFunction<String> words;
        private final Runnable changed;
        int value;
        Count(String name, int value, int least, int most, IntFunction<String> words, Runnable changed) {
            super(new BorderLayout(6, 0));
            this.least = least;
            this.most = most;
            this.words = words;
            this.changed = changed;
            setOpaque(false);
            Press less = quiet("-", () -> set(this.value - 1)), more = quiet("+", () -> set(this.value + 1));
            less.getAccessibleContext().setAccessibleName("Less: " + name);
            more.getAccessibleContext().setAccessibleName("More: " + name);
            shown.setHorizontalAlignment(SwingConstants.CENTER);
            add(label(name, bold(15), INK), BorderLayout.NORTH);
            add(less, BorderLayout.WEST);
            add(shown, BorderLayout.CENTER);
            add(more, BorderLayout.EAST);
            this.value = value;
            shown.setText(words.apply(value));
        }
        void set(int v) {
            value = Math.max(least, Math.min(most, v));
            shown.setText(words.apply(value));
            changed.run();
        }
    }

    /** Runs from 0 to 1 over `ms`, easing out. */
    static Timer slide(int ms, DoubleConsumer each, Runnable end) {
        if (CALM) { each.accept(1); end.run(); return null; }
        long start = System.nanoTime();
        Timer t = new Timer(16, null);
        t.addActionListener(e -> {
            double p = Math.min(1, (System.nanoTime() - start) / 1e6 / ms);
            each.accept(1 - Math.pow(1 - p, 3));
            if (p >= 1) { t.stop(); end.run(); }
        });
        t.start();
        return t;
    }
}
