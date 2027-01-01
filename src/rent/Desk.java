package rent;

import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.sql.*;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.*;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/** The rules of the rental desk, kept in MySQL. */
public final class Desk {
    /** Rupees for each day a car comes back late. */
    public static final int FINE = 100;

    public record Staff(String username, String name) {}
    public record Customer(int id, String name, String phone, String address) {
        @Override public String toString() { return name + ", " + phone; }
    }
    public record Rental(int id, int car, String plate, String carName, Customer customer, LocalDate starts, LocalDate due, int fee, LocalDate returned, int fine) {
        public int lateDays(LocalDate day) { return (int) Math.max(0, ChronoUnit.DAYS.between(due, day)); }
    }
    /** `out` is the open rental, or null while the key is on the board. */
    public record Car(int id, String plate, String make, String model, String body, String colour, int rate, Rental out) {
        public String name() { return make + " " + model; }
    }

    /** Something the person can put right. The message is shown to them. */
    public static final class Problem extends RuntimeException {
        public Problem(String message) { super(message); }
    }

    private final String url = setting("DB_URL", "jdbc:mysql://localhost:3306/car_desk"), user = setting("DB_USER", "root"), password = setting("DB_PASSWORD", "");

    private static String setting(String name, String otherwise) {
        String value = System.getenv(name);
        return value == null || value.isEmpty() ? otherwise : value;
    }

    private interface Work<T> { T with(Connection c) throws SQLException; }
    private interface Row<T> { T read(ResultSet r) throws SQLException; }

    /** Opens a connection, does the work all or nothing, and closes it. */
    private <T> T ask(Work<T> work) {
        Properties p = new Properties();
        p.put("user", user);
        p.put("password", password);
        p.put("connectTimeout", "4000");
        try (Connection c = DriverManager.getConnection(url, p)) {
            c.setAutoCommit(false);
            try {
                T answer = work.with(c);
                c.commit();
                return answer;
            } catch (SQLException | RuntimeException e) {
                c.rollback();
                throw e;
            }
        } catch (SQLException e) {
            System.err.println(e);
            throw new Problem(switch (e.getErrorCode()) {
                case 1045 -> "MySQL refused the login. Set DB_USER and DB_PASSWORD.";
                case 1049, 1146 -> "The database isn't there yet. Run database/car_desk.sql once.";
                case 1062 -> "That one is already in the book.";
                case 0 -> "MySQL didn't answer. Start it and try again.";
                default -> "The database could not do that.";
            });
        }
    }
    private static PreparedStatement fill(Connection c, String sql, Object... values) throws SQLException {
        PreparedStatement s = c.prepareStatement(sql);
        for (int i = 0; i < values.length; i++) s.setObject(i + 1, values[i]);
        return s;
    }
    private static <T> List<T> list(Connection c, Row<T> row, String sql, Object... values) throws SQLException {
        try (PreparedStatement s = fill(c, sql, values); ResultSet r = s.executeQuery()) {
            List<T> all = new ArrayList<>();
            while (r.next()) all.add(row.read(r));
            return all;
        }
    }
    private static int run(Connection c, String sql, Object... values) throws SQLException {
        try (PreparedStatement s = fill(c, sql, values)) { return s.executeUpdate(); }
    }
    private static String text(String value, String name, int longest) {
        value = value == null ? "" : value.strip().replaceAll("\\s+", " ");
        if (value.isEmpty()) throw new Problem("Fill in " + name);
        if (value.length() > longest) throw new Problem("Make " + name + " shorter");
        return value;
    }

    // Staff

    private static byte[] hash(char[] secret, byte[] salt) {
        try {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(new PBEKeySpec(secret, salt, 600_000, 256)).getEncoded();
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(e);
        }
    }
    public boolean isNew() { return ask(c -> list(c, r -> 1, "SELECT 1 FROM staff LIMIT 1").isEmpty()); }

    /** Anyone can make the first account. After that, only someone who works here can add a colleague. */
    public Staff hire(Staff by, String username, String name, char[] secret) {
        String u = text(username, "a username", 50), n = text(name, "the name", 100);
        if (secret.length < 8) throw new Problem("Use a password of 8 letters or more");
        byte[] salt = new byte[16];
        new SecureRandom().nextBytes(salt);
        byte[] kept = hash(secret, salt);
        return ask(c -> {
            boolean first = list(c, r -> 1, "SELECT 1 FROM staff LIMIT 1 FOR UPDATE").isEmpty();
            if (!first && (by == null || list(c, r -> 1, "SELECT 1 FROM staff WHERE username = ?", by.username).isEmpty())) throw new Problem("Ask someone who works here to add you");
            run(c, "INSERT INTO staff VALUES (?,?,?,?)", u, n, salt, kept);
            return new Staff(u, n);
        });
    }
    private record Locked(Staff staff, byte[] salt, byte[] password) {}
    public Staff enter(String username, char[] secret) {
        Locked l = ask(c -> list(c, r -> new Locked(new Staff(r.getString("username"), r.getString("name")), r.getBytes("salt"), r.getBytes("password")), "SELECT * FROM staff WHERE username = ?", username.strip())).stream().findFirst().orElse(null);
        byte[] tried = hash(secret.length == 0 ? new char[] {' '} : secret, l == null ? new byte[16] : l.salt);
        if (l == null || !MessageDigest.isEqual(tried, l.password)) throw new Problem("That username and password don't match");
        return l.staff;
    }

    // Cars

    private static final String RENTALS = "SELECT r.*, k.plate, k.make, k.model, c.name, c.phone, c.address FROM rental r JOIN car k ON k.id = r.car JOIN customer c ON c.id = r.customer ";
    private static Rental rental(ResultSet r) throws SQLException {
        java.sql.Date back = r.getDate("returned");
        return new Rental(r.getInt("id"), r.getInt("car"), r.getString("plate"), r.getString("make") + " " + r.getString("model"), new Customer(r.getInt("customer"), r.getString("name"), r.getString("phone"), r.getString("address")),
                r.getDate("starts").toLocalDate(), r.getDate("due").toLocalDate(), r.getInt("fee"), back == null ? null : back.toLocalDate(), r.getInt("fine"));
    }
    public List<Car> cars() {
        return ask(c -> {
            Map<Integer, Rental> out = new HashMap<>();
            for (Rental r : list(c, Desk::rental, RENTALS + "WHERE r.returned IS NULL")) out.put(r.car, r);
            return list(c, r -> new Car(r.getInt("id"), r.getString("plate"), r.getString("make"), r.getString("model"), r.getString("body"), r.getString("colour"), r.getInt("rate"), out.get(r.getInt("id"))), "SELECT * FROM car WHERE NOT sold ORDER BY id");
        });
    }
    /** An id of 0 adds a new car. */
    public void saveCar(int id, String plate, String make, String model, String body, String colour, String rate) {
        String p = text(plate, "the number plate", 20).toUpperCase(Locale.ROOT), a = text(make, "the make", 40), m = text(model, "the model", 40);
        int r;
        try { r = Integer.parseInt(rate.strip()); } catch (NumberFormatException e) { r = 0; }
        if (r < 1 || r > 100_000) throw new Problem("The price for a day must be a number from 1 to 100000");
        int price = r;
        ask(c -> id == 0 ? run(c, "INSERT INTO car (plate, make, model, body, colour, rate) VALUES (?,?,?,?,?,?)", p, a, m, body, colour, price)
                : run(c, "UPDATE car SET plate=?, make=?, model=?, body=?, colour=?, rate=? WHERE id=?", p, a, m, body, colour, price, id));
    }
    public void sell(Car car) {
        ask(c -> {
            lock(c, car.id);
            if (isOut(c, car.id)) throw new Problem("Take the key back before you remove the car");
            return list(c, r -> 1, "SELECT 1 FROM rental WHERE car = ? LIMIT 1", car.id).isEmpty() ? run(c, "DELETE FROM car WHERE id = ?", car.id) : run(c, "UPDATE car SET sold = TRUE WHERE id = ?", car.id);
        });
    }
    private static void lock(Connection c, int car) throws SQLException {
        if (list(c, r -> 1, "SELECT 1 FROM car WHERE id = ? AND NOT sold FOR UPDATE", car).isEmpty()) throw new Problem("That car is no longer on the board");
    }
    private static boolean isOut(Connection c, int car) throws SQLException { return !list(c, r -> 1, "SELECT 1 FROM rental WHERE car = ? AND returned IS NULL", car).isEmpty(); }

    // Customers

    public List<Customer> customers() { return ask(c -> list(c, r -> new Customer(r.getInt("id"), r.getString("name"), r.getString("phone"), r.getString("address")), "SELECT * FROM customer WHERE NOT gone ORDER BY name")); }
    public int saveCustomer(int id, String name, String phone, String address) {
        String n = text(name, "the name", 100), p = text(phone, "the phone", 20).replaceAll("[ -]", ""), a = address == null ? "" : address.strip();
        if (!p.matches("\\+?\\d{7,15}")) throw new Problem("A phone has only numbers, at least 7");
        if (a.length() > 200) throw new Problem("Make the address shorter");
        return ask(c -> {
            if (id == 0) run(c, "INSERT INTO customer (name, phone, address) VALUES (?,?,?)", n, p, a); else run(c, "UPDATE customer SET name=?, phone=?, address=? WHERE id=?", n, p, a, id);
            return list(c, r -> r.getInt(1), "SELECT id FROM customer WHERE phone = ?", p).get(0);
        });
    }
    public void removeCustomer(Customer who) {
        ask(c -> {
            if (!list(c, r -> 1, "SELECT 1 FROM rental WHERE customer = ? AND returned IS NULL", who.id).isEmpty()) throw new Problem(who.name + " still has a car");
            return list(c, r -> 1, "SELECT 1 FROM rental WHERE customer = ? LIMIT 1", who.id).isEmpty() ? run(c, "DELETE FROM customer WHERE id = ?", who.id)
                    : run(c, "UPDATE customer SET gone = TRUE, phone = CONCAT('old ', id), address = '' WHERE id = ?", who.id);
        });
    }

    // Keys going out and coming back

    public void handOver(Car car, Customer who, LocalDate starts, int days) {
        if (who == null) throw new Problem("Pick a customer first");
        if (days < 1 || days > 60) throw new Problem("Rent for 1 to 60 days");
        ask(c -> {
            lock(c, car.id);
            if (isOut(c, car.id)) throw new Problem("Someone already has that key");
            int rate = list(c, r -> r.getInt(1), "SELECT rate FROM car WHERE id = ?", car.id).get(0);
            return run(c, "INSERT INTO rental (car, customer, starts, due, fee) VALUES (?,?,?,?,?)", car.id, who.id, java.sql.Date.valueOf(starts), java.sql.Date.valueOf(starts.plusDays(days)), rate * days);
        });
    }
    /** Returns the fine. */
    public int takeBack(Rental r, LocalDate day) {
        int fine = r.lateDays(day) * FINE;
        if (ask(c -> run(c, "UPDATE rental SET returned = ?, fine = ? WHERE id = ? AND returned IS NULL", java.sql.Date.valueOf(day), fine, r.id)) == 0) throw new Problem("That key is already back");
        return fine;
    }
    public List<Rental> book() { return ask(c -> list(c, Desk::rental, RENTALS + "ORDER BY r.id DESC LIMIT 500")); }
}
