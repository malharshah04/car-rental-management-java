import java.time.LocalDate;
import rent.Desk;
import rent.Desk.*;

/** Needs an empty car_desk database. Point DB_URL at a test copy first. */
public class DeskTest {
    static int done;
    static void same(Object want, Object got) { if (!want.equals(got)) throw new AssertionError("wanted " + want + ", got " + got); done++; }
    static void refused(String part, Runnable r) {
        try { r.run(); } catch (Problem p) { if (!p.getMessage().contains(part)) throw new AssertionError(p.getMessage()); done++; return; }
        throw new AssertionError("should be refused: " + part);
    }
    public static void main(String[] args) {
        Desk d = new Desk();
        LocalDate today = LocalDate.now();
        same(true, d.isNew());
        refused("8 letters", () -> d.hire(null, "a", "A", "short".toCharArray()));
        Staff a = d.hire(null, "a", "A", "test-password-1".toCharArray());
        refused("works here", () -> d.hire(null, "b", "B", "test-password-2".toCharArray()));
        refused("works here", () -> d.hire(new Staff("ghost", ""), "b", "B", "test-password-2".toCharArray()));
        d.hire(a, "b", "B", "test-password-2".toCharArray());
        refused("already", () -> d.hire(a, "b", "B", "test-password-2".toCharArray()));
        refused("don't match", () -> d.enter("a", "test-password-2".toCharArray()));
        refused("don't match", () -> d.enter("' OR 1=1 -- ", "x".toCharArray()));
        same(a, d.enter("a", "test-password-1".toCharArray()));

        refused("phone", () -> d.saveCustomer(0, "Asha", "abc", ""));
        int id = d.saveCustomer(0, "Asha", "90000 00000", "x'; DROP TABLE rental; --");
        refused("already", () -> d.saveCustomer(0, "Other", "9000000000", ""));
        Customer asha = d.customers().get(0);
        same(id, asha.id());
        Car swift = d.cars().get(0);
        refused("customer", () -> d.handOver(swift, null, today, 2));
        refused("days", () -> d.handOver(swift, asha, today, 0));
        d.handOver(swift, asha, today.minusDays(5), 2);
        refused("already has", () -> d.handOver(swift, asha, today, 2));
        Rental r = d.cars().get(0).out();
        same(2800, r.fee());
        same(3, r.lateDays(today));
        same(0, r.lateDays(r.due()));
        refused("still has", () -> d.removeCustomer(asha));
        refused("Take the key back", () -> d.sell(swift));
        same(300, d.takeBack(r, today));
        refused("already back", () -> d.takeBack(r, today));
        same(true, d.cars().get(0).out() == null);
        refused("day must", () -> d.saveCar(0, "X", "Y", "Z", "SUV", "Red", "free"));
        refused("already", () -> d.saveCar(0, "mh 01 ab 1204", "Y", "Z", "SUV", "Red", "5"));
        d.saveCar(0, "mh 99 zz 1", "Y", "Z", "SUV", "Red", "500");
        same(9, d.cars().size());
        d.sell(swift);
        d.removeCustomer(asha);
        same(8, d.cars().size());
        same(true, d.customers().isEmpty());
        same("Asha", d.book().get(0).customer().name());
        same("", d.book().get(0).customer().address());
        System.out.println(done + " checks passed");
    }
}
