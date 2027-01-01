package rent;

import java.awt.*;
import java.awt.geom.*;
import java.util.LinkedHashMap;
import java.util.Map;

/** Draws the cars and the keys. */
final class Cars {
    static final Map<String, Color> PAINT = new LinkedHashMap<>();
    static {
        PAINT.put("Red", new Color(0xD3202F));
        PAINT.put("Blue", new Color(0x1F5FC4));
        PAINT.put("White", new Color(0xF4F4F0));
        PAINT.put("Black", new Color(0x23272E));
        PAINT.put("Silver", new Color(0xA9B2BA));
        PAINT.put("Green", new Color(0x1C8A54));
        PAINT.put("Yellow", new Color(0xF7C51E));
        PAINT.put("Brown", new Color(0x7A4A2B));
    }
    private Cars() {}
    static Color paint(String colour) { return PAINT.getOrDefault(colour, PAINT.get("Silver")); }

    private static Path2D path(double... p) { Path2D s = new Path2D.Double(); s.moveTo(p[0], p[1]); for (int i = 2; i + 3 < p.length; i += 4) s.quadTo(p[i], p[i + 1], p[i + 2], p[i + 3]); s.closePath(); return s; }

    /** A car from the side, 300 wide and 120 tall before scaling. `roll` turns the wheels. */
    static void side(Graphics2D g0, String body, Color paint, double x, double y, double width, double roll) {
        Graphics2D g = (Graphics2D) g0.create();
        g.translate(x, y);
        g.scale(width / 300, width / 300);
        boolean suv = body.equals("SUV"), sedan = body.equals("Sedan");
        double roof = suv ? 8 : sedan ? 24 : 18;
        g.setColor(new Color(0, 0, 0, 60));
        g.fill(new Ellipse2D.Double(12, 108, 278, 14));
        g.setColor(paint);
        if (suv) g.fill(path(10, 98, 6, 62, 14, 52, 20, 22, 36, roof, 110, roof - 7, 176, roof, 200, 24, 222, 48, 272, 52, 286, 66, 294, 80, 290, 100, 150, 104, 10, 98));
        else if (sedan) g.fill(path(8, 98, 4, 70, 14, 60, 40, 54, 62, 52, 88, 26, 112, roof, 160, roof - 6, 182, 30, 204, 42, 222, 56, 276, 60, 288, 74, 294, 88, 290, 100, 150, 104, 8, 98));
        else g.fill(path(14, 98, 8, 66, 20, 54, 32, 26, 54, roof, 110, roof - 8, 160, roof + 4, 188, 30, 212, 54, 268, 58, 282, 74, 288, 86, 284, 100, 150, 104, 14, 98));
        g.setColor(new Color(0x9ED3DE));
        double top = roof + 8, front = suv ? 205 : 198, rear = suv ? 30 : sedan ? 84 : 42;
        g.fill(path(rear, 52, rear + 8, top + 6, rear + 24, top, 84, top - 1, 116, top, 117, 30, 117, 52, 80, 53, rear, 52));
        g.fill(path(125, 52, 125, 30, 125, top, 150, top - 1, 166, top + 3, 184, 30, front, 52, 160, 53, 125, 52));
        g.setColor(Kit.mix(paint, Color.BLACK, .25));
        g.setStroke(new BasicStroke(2.4f));
        g.draw(new Line2D.Double(121, 54, 121, 94));
        g.draw(new Line2D.Double(20, 80, 282, 80));
        g.fill(new RoundRectangle2D.Double(96, 62, 17, 5, 4, 4));
        g.fill(new RoundRectangle2D.Double(178, 62, 17, 5, 4, 4));
        g.setColor(new Color(0xFFF2B0));
        g.fill(new RoundRectangle2D.Double(272, 64, 16, 11, 8, 8));
        g.setColor(new Color(0xFF3B3B));
        g.fill(new RoundRectangle2D.Double(10, 62, 9, 15, 5, 5));
        for (double w : new double[] {66, 232}) {
            g.setColor(Kit.INK);
            g.fill(new Ellipse2D.Double(w - 25, 72, 50, 50));
            g.setColor(new Color(0xD7DCE1));
            g.fill(new Ellipse2D.Double(w - 15, 82, 30, 30));
            g.setColor(Kit.INK);
            g.setStroke(new BasicStroke(3.4f));
            for (int i = 0; i < 5; i++) { double a = roll + i * Math.PI * 2 / 5; g.draw(new Line2D.Double(w, 97, w + Math.cos(a) * 14, 97 + Math.sin(a) * 14)); }
        }
        g.dispose();
    }

    /** A key and its tag, hanging from (x, y). `swing` is in radians. */
    static void key(Graphics2D g0, Desk.Car car, double x, double y, double swing, boolean lit) {
        Graphics2D g = (Graphics2D) g0.create();
        g.translate(x, y);
        g.rotate(swing);
        Color steel = new Color(0xDDE3E8), dark = new Color(0x8C97A1), paint = paint(car.colour());
        g.setStroke(new BasicStroke(4));
        g.setColor(dark);
        g.draw(new Ellipse2D.Double(-15, -4, 30, 32));
        // Key
        Graphics2D k = (Graphics2D) g.create();
        k.translate(-7, 24);
        k.rotate(.34 - swing * .6);
        k.setColor(Kit.INK);
        k.fill(new RoundRectangle2D.Double(-17, 0, 34, 44, 17, 17));
        k.setColor(dark);
        k.fill(new Ellipse2D.Double(-6, 5, 12, 12));
        k.setColor(steel);
        Path2D blade = new Path2D.Double();
        double[] b = {-7, 44, -7, 100, 0, 108, 7, 100, 7, 92, 2, 88, 7, 83, 7, 76, 3, 72, 7, 67, 7, 44};
        blade.moveTo(b[0], b[1]);
        for (int i = 2; i < b.length; i += 2) blade.lineTo(b[i], b[i + 1]);
        blade.closePath();
        k.fill(blade);
        k.setColor(dark);
        k.fill(new Rectangle2D.Double(-2, 46, 3, 50));
        k.dispose();
        // Tag, in the colour of the car
        g.rotate(-.2 - swing * .25);
        g.translate(10, 26);
        g.setColor(Kit.mix(paint, Color.BLACK, .35));
        g.fill(new RoundRectangle2D.Double(-25, 3, 62, 96, 18, 18));
        g.setColor(lit ? Kit.mix(paint, Color.WHITE, .25) : paint);
        g.fill(new RoundRectangle2D.Double(-27, 0, 62, 96, 18, 18));
        g.setColor(Kit.INK);
        g.fill(new Ellipse2D.Double(-1, 5, 10, 10));
        g.setColor(Color.WHITE);
        g.fill(new RoundRectangle2D.Double(-21, 22, 50, 66, 7, 7));
        g.setColor(Kit.INK);
        String[] p = car.plate().split(" ");
        g.setFont(Kit.tape(15));
        Kit.middle(g, p.length > 2 ? p[0] + " " + p[1] : p[0], 4, 42);
        g.setFont(Kit.tape(19));
        Kit.middle(g, p.length > 1 ? p[p.length - 1] : "", 4, 64);
        if (p.length > 3) { g.setFont(Kit.tape(13)); Kit.middle(g, p[2], 4, 80); }
        g.dispose();
    }
}
