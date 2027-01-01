package rent;

import static rent.Kit.*;

import java.awt.*;
import java.awt.event.*;
import java.awt.geom.*;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.List;
import javax.swing.*;
import javax.swing.Timer;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import rent.Desk.*;

/** The rental desk: a board of keys on the wall and a counter below it. */
public final class App extends JFrame {
    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH), SHORT = DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH);
    final Desk desk = new Desk();
    Staff me;
    private final JPanel stage = new JPanel(new BorderLayout()), nav = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
    private final JLabel says = label(" ", bold(17), Color.WHITE);
    private final Map<String, Press> tabs = new LinkedHashMap<>();
    private final Timer forget = new Timer(7000, e -> says.setText(" "));

    public static void main(String[] args) { EventQueue.invokeLater(() -> new App().setVisible(true)); }

    App() {
        super("Car Rental Desk");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(1060, 720));
        setSize(1240, 800);
        setLocationRelativeTo(null);
        forget.setRepeats(false);
        JPanel all = new JPanel(new BorderLayout()), top = new JPanel(new BorderLayout());
        setContentPane(all);
        top.setBackground(INK);
        top.setBorder(new EmptyBorder(12, 26, 12, 26));
        top.add(strip("CAR RENTAL DESK", 25, RED), BorderLayout.WEST);
        nav.setOpaque(false);
        top.add(nav, BorderLayout.EAST);
        says.setBorder(new EmptyBorder(9, 26, 5, 26));
        says.setOpaque(true);
        says.setBackground(INK);
        all.add(top, BorderLayout.NORTH);
        all.add(stage, BorderLayout.CENTER);
        all.add(says, BorderLayout.SOUTH);
        door();
        if (System.getenv("DB_PASSWORD") == null) say("Using MySQL as root with no password. Set DB_USER and DB_PASSWORD if yours is different.");
    }
    void say(String text) { says.setText(text); forget.restart(); }
    void attempt(Runnable r) {
        setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));
        try { r.run(); } catch (Problem p) { say(p.getMessage()); } finally { setCursor(null); }
    }
    private void put(JComponent page) { stage.removeAll(); stage.add(page); stage.revalidate(); stage.repaint(); }

    private static void pegs(Graphics2D g, int w, int h) {
        g.setColor(WALL);
        g.fillRect(0, 0, w, h);
        g.setColor(HOLE);
        for (int y = 15; y < h; y += 30) for (int x = 15; x < w; x += 30) g.fillOval(x - 4, y - 4, 8, 8);
    }

    // Login

    private void door() {
        boolean[] first = {false};
        attempt(() -> first[0] = desk.isNew());
        JTextField user = input(new JTextField(18)), name = input(new JTextField());
        JPasswordField pass = input(new JPasswordField());
        Press go = bright(first[0] ? "Open the desk" : "Start my shift", () -> attempt(() -> enter(first[0] ? desk.hire(null, user.getText(), name.getText(), pass.getPassword()) : desk.enter(user.getText(), pass.getPassword()))));
        JPanel card = new JPanel(new BorderLayout(0, 6)), back = new JPanel(new GridBagLayout()) {
            @Override protected void paintComponent(Graphics g0) {
                Graphics2D g = smooth(g0);
                pegs(g, getWidth(), getHeight());
                String[] tints = {"Red", "White", "Blue", "Yellow", "Green", "Black", "Silver", "Brown"};
                for (int i = 0; i < 8; i++) {
                    int x = i % 2 == 0 ? 105 + i / 2 % 2 * 150 : getWidth() - 105 - i / 2 % 2 * 150, y = 75 + i / 4 * 270;
                    hook(g, x, y);
                    Cars.key(g, new Car(0, "KEY " + (i + 1), "", "", "SUV", tints[i], 0, null), x, y + 6, 0, false);
                }
                g.dispose();
            }
        };
        card.setBackground(PAPER);
        card.setBorder(new EmptyBorder(26, 34, 28, 34));
        JPanel head = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        head.setOpaque(false);
        head.add(strip(first[0] ? "FIRST DAY" : "STAFF ONLY", 26, TAPE));
        card.add(head, BorderLayout.NORTH);
        card.add(first[0] ? form("Your name", name, "Choose a username", user, "Choose a password (8 or more)", pass) : form("Username", user, "Password", pass), BorderLayout.CENTER);
        card.add(row(go), BorderLayout.SOUTH);
        back.add(card);
        put(back);
        SwingUtilities.invokeLater(() -> { getRootPane().setDefaultButton(go); (first[0] ? name : user).requestFocusInWindow(); });
    }
    private void enter(Staff s) {
        me = s;
        getRootPane().setDefaultButton(null);
        nav.removeAll();
        tabs.clear();
        for (String n : List.of("Board", "Customers", "Rental book")) { Press p = new Press(n, INK, Color.WHITE, () -> open(n)); tabs.put(n, p); nav.add(p); }
        nav.add(new Press("New colleague", INK, Color.WHITE, this::hire));
        nav.add(new Press("End shift", new Color(0x3A4048), Color.WHITE, () -> { me = null; nav.removeAll(); nav.revalidate(); nav.repaint(); door(); }));
        open("Board");
        say("Welcome, " + s.name() + ". Press a key, or drag it down to the counter.");
    }
    void open(String name) {
        attempt(() -> {
            JComponent page = switch (name) { case "Customers" -> new People(); case "Rental book" -> new Book(); default -> new Board(); };
            tabs.forEach((k, t) -> t.on(k.equals(name)));
            put(page);
            page.requestFocusInWindow();
        });
    }
    private boolean ask(String title, JPanel form, String yes) {
        form.setBorder(new EmptyBorder(6, 8, 10, 8));
        form.setPreferredSize(new Dimension(400, form.getPreferredSize().height));
        Object[] can = {yes, "Close"};
        return JOptionPane.showOptionDialog(this, form, title, JOptionPane.DEFAULT_OPTION, JOptionPane.PLAIN_MESSAGE, null, can, can[0]) == 0;
    }
    private boolean sure(String q) { Object[] can = {"Remove", "Keep"}; return JOptionPane.showOptionDialog(this, q, "Are you sure?", JOptionPane.DEFAULT_OPTION, JOptionPane.PLAIN_MESSAGE, null, can, can[1]) == 0; }
    private void hire() {
        JTextField name = input(new JTextField()), user = input(new JTextField());
        JPasswordField pass = input(new JPasswordField());
        if (ask("New colleague", form("Name", name, "Username", user, "Password (8 or more)", pass), "Add")) attempt(() -> say(desk.hire(me, user.getText(), name.getText(), pass.getPassword()).name() + " can log in now."));
    }

    private static void hook(Graphics2D g, double x, double y) {
        g.setColor(INK);
        g.fill(new Ellipse2D.Double(x - 9, y - 16, 18, 18));
        g.setStroke(new BasicStroke(6, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(new Line2D.Double(x, y - 8, x, y + 6));
        g.setColor(new Color(0xDDE3E8));
        g.fill(new Ellipse2D.Double(x - 3.5, y - 11, 7, 7));
    }

    /** The wall of keys and the counter. */
    private final class Board extends JPanel {
        private List<Car> cars = desk.cars();
        private Car held;
        private double lie;                 // 0 on the hook, 1 on the counter
        private final Map<Integer, Double> push = new HashMap<>();      // how hard each key swings
        private Point drag;
        private int first = -1;
        private double roll;
        private final long born = System.nanoTime();
        private final Wall wall = new Wall();
        private final JScrollPane scroll = new JScrollPane(wall, ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED, ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        private final JPanel counter = new JPanel(new BorderLayout(20, 0));
        private final Timer clock = new Timer(25, e -> tick());

        Board() {
            super(new BorderLayout());
            scroll.setBorder(null);
            scroll.getVerticalScrollBar().setUnitIncrement(30);
            add(scroll, BorderLayout.CENTER);
            counter.setBackground(PAPER);
            counter.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(14, 0, 0, 0, INK), new EmptyBorder(12, 26, 14, 26)));
            counter.setPreferredSize(new Dimension(0, 236));
            add(counter, BorderLayout.SOUTH);
            fill();
        }
        @Override public void addNotify() { super.addNotify(); clock.start(); }
        @Override public void removeNotify() { clock.stop(); super.removeNotify(); }
        private double now() { return CALM ? 0 : (System.nanoTime() - born) / 1e9; }
        private void tick() {
            if (push.isEmpty() && drag == null) return;
            push.replaceAll((k, v) -> v * .965);
            push.values().removeIf(v -> v < .004);
            wall.repaint();
        }
        private void pick(Car car) {
            held = car;
            lie = 0;
            fill();
            slide(420, p -> { lie = p; roll = p * 9; counter.repaint(); wall.repaint(); }, () -> {});
        }
        private void refresh(String said) { cars = desk.cars(); held = null; fill(); wall.revalidate(); wall.repaint(); say(said); }

        private void fill() {
            counter.removeAll();
            if (held == null) {
                long out = cars.stream().filter(c -> c.out() != null).count(), late = cars.stream().filter(c -> c.out() != null && c.out().lateDays(LocalDate.now()) > 0).count();
                JPanel left = column(strip((cars.size() - out) + " ON THE BOARD   " + out + " OUT" + (late > 0 ? "   " + late + " LATE" : ""), 24, late > 0 ? RED : TAPE), label("Press a key to rent the car. Press a slip to take the key back.", body(19), INK));
                counter.add(left, BorderLayout.CENTER);
                counter.add(row(bright("New car", () -> edit(null)), quiet("New customer", () -> customer(null, () -> say("The customer is in the book.")))), BorderLayout.EAST);
            } else if (held.out() == null) rent(); else back();
            counter.revalidate();
            counter.repaint();
        }
        private JPanel column(JComponent... parts) {
            JPanel p = new JPanel();
            p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
            p.setOpaque(false);
            for (JComponent c : parts) { c.setAlignmentX(0); c.setMaximumSize(new Dimension(c.getPreferredSize().width + 6, c.getPreferredSize().height)); p.add(c); p.add(Box.createVerticalStrut(8)); }
            return p;
        }
        private JComponent model(Car car) {
            JComponent c = new JComponent() {
                @Override protected void paintComponent(Graphics g0) {
                    Graphics2D g = smooth(g0);
                    Cars.side(g, car.body(), Cars.paint(car.colour()), 6 - (1 - lie) * 420, 58, Math.min(320, getWidth() - 12), roll);
                    strip(g, car.name().toUpperCase(Locale.ROOT), 0, 0, 23, TAPE);
                    g.setColor(INK);
                    g.dispose();
                }
            };
            c.setPreferredSize(new Dimension(Board.this.getWidth() < 1180 ? 240 : 340, 190));
            return c;
        }
        private void rent() {
            Car car = held;
            List<Customer> people = desk.customers();
            JComboBox<Customer> who = new JComboBox<>(people.toArray(Customer[]::new));
            who.setFont(body(18));
            JLabel due = label("", body(18), INK), price = label("", tape(34), INK);
            Count[] days = new Count[1];
            Runnable sum = () -> { price.setText(rupees(car.rate() * days[0].value)); due.setText("Back by " + LocalDate.now().plusDays(days[0].value).format(DAY)); };
            days[0] = new Count("Days", 2, 1, 60, n -> Integer.toString(n), sum);
            sum.run();
            JPanel choose = new JPanel(new BorderLayout(8, 0)), middle = new JPanel(new BorderLayout(0, 4)), right = new JPanel(new BorderLayout());
            for (JPanel p : List.of(choose, middle, right)) p.setOpaque(false);
            choose.add(who, BorderLayout.CENTER);
            choose.add(quiet("New", () -> customer(null, this::fill)), BorderLayout.EAST);
            middle.add(form("Customer", choose, days[0]), BorderLayout.NORTH);
            right.add(column(price, due, label(car.plate() + ", " + rupees(car.rate()) + " a day", body(16), INK)), BorderLayout.NORTH);
            right.add(row(bright("Hand over the key", () -> attempt(() -> {
                desk.handOver(car, (Customer) who.getSelectedItem(), LocalDate.now(), days[0].value);
                refresh(car.name() + " is out with " + ((Customer) who.getSelectedItem()).name() + ".");
            })), quiet("Change car", () -> edit(car)), quiet("Put back", () -> { held = null; fill(); wall.repaint(); })), BorderLayout.SOUTH);
            counter.add(model(car), BorderLayout.WEST);
            counter.add(middle, BorderLayout.CENTER);
            counter.add(right, BorderLayout.EAST);
        }
        private void back() {
            Car car = held;
            Rental r = car.out();
            int late = r.lateDays(LocalDate.now());
            JPanel right = new JPanel(new BorderLayout());
            right.setOpaque(false);
            counter.add(model(car), BorderLayout.WEST);
            counter.add(column(strip("WITH " + r.customer().name().toUpperCase(Locale.ROOT), 21, late > 0 ? RED : TAPE), label(r.customer().phone(), bold(19), INK), label("Out since " + r.starts().format(SHORT) + ", due " + r.due().format(DAY), body(18), INK), label("Rent " + rupees(r.fee()), body(18), INK)), BorderLayout.CENTER);
            right.add(column(label(late == 0 ? "No fine" : "Fine " + rupees(late * Desk.FINE), tape(32), late > 0 ? RED : INK), label(late == 0 ? "It is on time." : late + (late == 1 ? " day late, " : " days late, ") + rupees(Desk.FINE) + " a day", body(18), INK)), BorderLayout.NORTH);
            right.add(row(bright("Take the key back", () -> attempt(() -> { int fine = desk.takeBack(r, LocalDate.now()); refresh(car.name() + " is back on the board." + (fine > 0 ? " Collect " + rupees(fine) + "." : "")); push.put(car.id(), .5); })), quiet("Not now", () -> { held = null; fill(); wall.repaint(); })), BorderLayout.SOUTH);
            counter.add(right, BorderLayout.EAST);
        }
        private void edit(Car car) {
            JTextField plate = input(new JTextField(car == null ? "" : car.plate())), make = input(new JTextField(car == null ? "" : car.make())), model = input(new JTextField(car == null ? "" : car.model())), rate = input(new JTextField(car == null ? "" : "" + car.rate()));
            JComboBox<String> body = new JComboBox<>(new String[] {"Hatchback", "Sedan", "SUV"}), colour = new JComboBox<>(Cars.PAINT.keySet().toArray(String[]::new));
            if (car != null) { body.setSelectedItem(car.body()); colour.setSelectedItem(car.colour()); }
            JCheckBox gone = new JCheckBox("Remove this car from the board");
            JPanel f = car == null ? form("Number plate", plate, pair("Make", make, "Model", model), pair("Body", body, "Colour", colour), "Rupees for a day", rate) : form("Number plate", plate, pair("Make", make, "Model", model), pair("Body", body, "Colour", colour), "Rupees for a day", rate, gone);
            if (!ask(car == null ? "New car" : "Change " + car.name(), f, "Save")) return;
            attempt(() -> {
                if (gone.isSelected()) { if (sure("Remove " + car.name() + " from the board? Its old rentals stay in the book.")) { desk.sell(car); refresh(car.name() + " is off the board."); } return; }
                desk.saveCar(car == null ? 0 : car.id(), plate.getText(), make.getText(), model.getText(), (String) body.getSelectedItem(), (String) colour.getSelectedItem(), rate.getText());
                refresh(make.getText().strip() + " " + model.getText().strip() + " is on the board.");
            });
        }

        /** Pegboard with a hook for each car. Arrow keys move, Enter picks. */
        private final class Wall extends JPanel implements Scrollable {
            private int focus;
            Wall() {
                setFocusable(true);
                getAccessibleContext().setAccessibleName("Board of keys");
                MouseAdapter m = new MouseAdapter() {
                    @Override public void mouseMoved(MouseEvent e) { int i = at(e.getPoint()); setCursor(i < 0 ? null : Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)); if (i >= 0 && i != first) push.merge(cars.get(i).id(), .16, Math::max); first = i; }
                    @Override public void mousePressed(MouseEvent e) { int i = at(e.getPoint()); requestFocusInWindow(); if (i >= 0) { focus = i; drag = e.getPoint(); first = i; } }
                    @Override public void mouseDragged(MouseEvent e) { if (drag != null) { drag = e.getPoint(); repaint(); } }
                    @Override public void mouseReleased(MouseEvent e) { if (drag == null) return; drag = null; int i = at(e.getPoint()); Rectangle v = scroll.getViewport().getViewRect(); if (i == focus || e.getY() > v.y + v.height - 20) pick(cars.get(focus)); else push.put(cars.get(focus).id(), .5); repaint(); }
                };
                addMouseListener(m);
                addMouseMotionListener(m);
                addFocusListener(new FocusAdapter() { @Override public void focusGained(FocusEvent e) { repaint(); } @Override public void focusLost(FocusEvent e) { repaint(); } });
                for (String k : List.of("LEFT", "RIGHT", "UP", "DOWN")) bind(k, () -> move(switch (k) { case "LEFT" -> -1; case "RIGHT" -> 1; case "UP" -> -columns(); default -> columns(); }));
                bind("ENTER", () -> { if (!cars.isEmpty()) pick(cars.get(focus)); });
                bind("SPACE", () -> { if (!cars.isEmpty()) pick(cars.get(focus)); });
            }
            private void bind(String k, Runnable r) { getInputMap().put(KeyStroke.getKeyStroke(k), k); getActionMap().put(k, new AbstractAction() { @Override public void actionPerformed(ActionEvent e) { r.run(); } }); }
            private void move(int by) { if (focus + by < 0 || focus + by >= cars.size()) return; focus += by; push.put(cars.get(focus).id(), .3); scrollRectToVisible(spot(focus)); repaint(); }
            private int columns() { return Math.max(1, (getWidth() - 30) / 180); }
            private Rectangle spot(int i) { int n = columns(), w = (getWidth() - 30) / n; return new Rectangle(15 + i % n * w, 14 + i / n * 214, w, 212); }
            private int at(Point p) { for (int i = 0; i < cars.size(); i++) { Rectangle r = spot(i); if (r.contains(p) && Math.abs(p.x - r.getCenterX()) < 72) return i; } return -1; }
            @Override public Dimension getPreferredSize() { int n = Math.max(1, (scroll.getViewport().getWidth() - 30) / 180); return new Dimension(200, 20 + (cars.size() + n - 1) / n * 214); }
            @Override protected void paintComponent(Graphics g0) {
                Graphics2D g = smooth(g0);
                pegs(g, getWidth(), getHeight());
                double t = now();
                for (int i = 0; i < cars.size(); i++) {
                    Car car = cars.get(i);
                    Rectangle r = spot(i);
                    double x = Math.round((r.getCenterX() - 15) / 30) * 30 + 15, y = r.y + 31, swing = push.getOrDefault(car.id(), 0.0) * Math.sin(t * 7 + i);
                    boolean here = isFocusOwner() && i == focus, up = held != null && held.id() == car.id();
                    if (here) { g.setColor(Color.WHITE); g.setStroke(new BasicStroke(4)); g.draw(new RoundRectangle2D.Double(x - 78, y - 24, 156, 206, 20, 20)); }
                    hook(g, x, y);
                    if (car.out() != null) slip(g, car.out(), x, y, swing);
                    else if (up) { g.setColor(HOLE); g.setStroke(new BasicStroke(3, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 1, new float[] {2, 8}, 0)); g.draw(new RoundRectangle2D.Double(x - 34, y + 20, 68, 110, 18, 18)); }
                    else if (drag == null || i != focus) Cars.key(g, car, x, y + 6, swing, here);
                    g.setFont(bold(16));
                    g.setColor(INK);
                    String n = car.name();
                    int w = g.getFontMetrics().stringWidth(n) + 20;
                    g.setColor(Color.WHITE);
                    g.fill(new RoundRectangle2D.Double(x - w / 2.0, y + 152, w, 28, 6, 6));
                    g.setColor(INK);
                    middle(g, n, x, y + 172);
                }
                if (drag != null && focus < cars.size() && cars.get(focus).out() == null) Cars.key(g, cars.get(focus), drag.x, drag.y - 30, .1, true);
                g.dispose();
            }
            private void slip(Graphics2D g0, Rental r, double x, double y, double swing) {
                Graphics2D g = (Graphics2D) g0.create();
                int late = r.lateDays(LocalDate.now());
                g.translate(x, y);
                g.rotate(swing * .7 + (r.id() % 3 - 1) * .05);
                g.setColor(HOLE);
                g.fill(new Rectangle2D.Double(-50, 6, 108, 136));
                g.setColor(late > 0 ? RED : Color.WHITE);
                g.fill(new Rectangle2D.Double(-54, 2, 108, 136));
                g.setColor(INK);
                g.fill(new Ellipse2D.Double(-6, 6, 12, 12));
                g.setColor(late > 0 ? Color.WHITE : INK);
                g.setFont(bold(17));
                String[] n = r.customer().name().split(" ", 2);
                for (int i = 0; i < n.length; i++) { String s = n[i]; while (g.getFontMetrics().stringWidth(s) > 94) s = s.substring(0, s.length() - 1); g.drawString(s, -46, 42 + i * 20); }
                g.setFont(body(15));
                g.drawString(late > 0 ? "was due" : "back by", -46, 90);
                g.setFont(tape(19));
                g.drawString(r.due().format(SHORT), -46, 110);
                if (late > 0) { g.setFont(bold(15)); g.drawString(late + (late == 1 ? " day late" : " days late"), -46, 129); }
                g.dispose();
            }
            @Override public Dimension getPreferredScrollableViewportSize() { return new Dimension(900, 400); }
            @Override public int getScrollableUnitIncrement(Rectangle v, int o, int d) { return 30; }
            @Override public int getScrollableBlockIncrement(Rectangle v, int o, int d) { return 214; }
            @Override public boolean getScrollableTracksViewportWidth() { return true; }
            @Override public boolean getScrollableTracksViewportHeight() { return getParent().getHeight() > getPreferredSize().height; }
        }
    }

    private void customer(Customer c, Runnable then) {
        JTextField name = input(new JTextField(c == null ? "" : c.name())), phone = input(new JTextField(c == null ? "" : c.phone())), address = input(new JTextField(c == null ? "" : c.address()));
        if (ask(c == null ? "New customer" : "Change " + c.name(), form("Name", name, "Phone", phone, "Address (optional)", address), "Save")) attempt(() -> { desk.saveCustomer(c == null ? 0 : c.id(), name.getText(), phone.getText(), address.getText()); then.run(); });
    }
    private static JTable table(String[] names, List<Object[]> rows) {
        JTable t = new JTable(new DefaultTableModel(rows.toArray(Object[][]::new), names) { @Override public boolean isCellEditable(int r, int c) { return false; } });
        t.setFont(body(18));
        t.setRowHeight(38);
        t.setShowVerticalLines(false);
        t.setGridColor(SOFT);
        t.setSelectionBackground(WALL);
        t.setSelectionForeground(INK);
        t.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        t.getTableHeader().setFont(bold(16));
        t.getTableHeader().setBackground(SOFT);
        t.getTableHeader().setReorderingAllowed(false);
        return t;
    }
    private JPanel sheet(String title, JTable t, JComponent buttons) {
        JPanel p = new JPanel(new BorderLayout(0, 14)) { @Override protected void paintComponent(Graphics g) { pegs((Graphics2D) g, getWidth(), getHeight()); } }, head = new JPanel(new BorderLayout());
        p.setBorder(new EmptyBorder(20, 30, 26, 30));
        head.setOpaque(false);
        head.add(strip(title, 30, TAPE), BorderLayout.WEST);
        if (buttons != null) head.add(buttons, BorderLayout.EAST);
        JScrollPane s = new JScrollPane(t);
        s.setBorder(BorderFactory.createMatteBorder(8, 0, 0, 0, INK));
        s.getViewport().setBackground(Color.WHITE);
        p.add(head, BorderLayout.NORTH);
        p.add(s, BorderLayout.CENTER);
        return p;
    }
    private final class People extends JPanel {
        People() {
            super(new BorderLayout());
            List<Customer> all = desk.customers();
            JTable t = table(new String[] {"Name", "Phone", "Address"}, all.stream().map(c -> new Object[] {c.name(), c.phone(), c.address()}).toList());
            add(sheet("CUSTOMERS", t, row(bright("New customer", () -> customer(null, () -> open("Customers"))), new Press("Change", Color.WHITE, INK, () -> { if (t.getSelectedRow() < 0) say("Pick a customer first."); else customer(all.get(t.getSelectedRow()), () -> open("Customers")); }),
                    new Press("Remove", Color.WHITE, INK, () -> { if (t.getSelectedRow() < 0) { say("Pick a customer first."); return; } Customer c = all.get(t.getSelectedRow()); if (sure("Remove " + c.name() + "? Their phone and address are erased.")) attempt(() -> { desk.removeCustomer(c); open("Customers"); say(c.name() + " is removed."); }); }))));
        }
    }
    private final class Book extends JPanel {
        Book() {
            super(new BorderLayout());
            LocalDate today = LocalDate.now();
            add(sheet("RENTAL BOOK", table(new String[] {"Car", "Plate", "Customer", "From", "Due", "Came back", "Rent", "Fine"}, desk.book().stream().map(r -> new Object[] {r.carName(), r.plate(), r.customer().name(), r.starts().format(DAY), r.due().format(DAY),
                    r.returned() != null ? r.returned().format(DAY) : r.lateDays(today) > 0 ? "late" : "still out", rupees(r.fee()), r.fine() == 0 ? "" : rupees(r.fine())}).toList()), null));
        }
    }
}
