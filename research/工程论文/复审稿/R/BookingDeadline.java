import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

public class BookingDeadline {
    static String confirmOld(Clock clock, Instant deadline) {
        Instant now = clock.instant();
        if (now.isAfter(deadline)) {
            return "RELEASED";
        }
        return "CONFIRMED";
    }

    static String confirmBefore(Clock clock, Instant deadline) {
        Instant now = clock.instant();
        if (now.isBefore(deadline)) {
            return "CONFIRMED";
        }
        return "RELEASED";
    }

    static void report(String version, String actual, String expected) {
        if (expected.equals(actual)) {
            System.out.println("  " + version + " " + actual + " PASS");
        } else {
            System.out.println("  " + version + " " + actual + " FAIL");
        }
    }

    static void check(Instant deadline, String time, String expected) {
        Clock clock = Clock.fixed(Instant.parse(time), ZoneOffset.UTC);
        System.out.println(time + " expected=" + expected);
        report("old", confirmOld(clock, deadline), expected);
        report("new", confirmBefore(clock, deadline), expected);
    }

    public static void main(String[] args) {
        Instant deadline = Instant.parse("2026-01-01T10:00:00Z");
        check(deadline, "2026-01-01T09:59:59Z", "CONFIRMED");
        check(deadline, "2026-01-01T10:00:00Z", "RELEASED");
        check(deadline, "2026-01-01T10:00:01Z", "RELEASED");
    }
}
