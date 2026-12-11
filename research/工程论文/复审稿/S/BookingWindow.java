import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

public class BookingWindow {
    static String confirmInWindow(Clock clock, Instant opens, Instant deadline) {
        Instant now = clock.instant();
        if (now.isBefore(opens)) {
            return "WAIT";
        }
        if (now.isBefore(deadline)) {
            return "CONFIRMED";
        }
        return "RELEASED";
    }

    static void check(Instant opens, Instant deadline, String time, String expected) {
        Clock clock = Clock.fixed(Instant.parse(time), ZoneOffset.UTC);
        String actual = confirmInWindow(clock, opens, deadline);
        System.out.println(time + " " + actual);
        if (!expected.equals(actual)) {
            throw new AssertionError(time + " expected=" + expected + " actual=" + actual);
        }
    }

    public static void main(String[] args) {
        Instant opens = Instant.parse("2026-01-01T09:55:00Z");
        Instant deadline = Instant.parse("2026-01-01T10:00:00Z");
        check(opens, deadline, "2026-01-01T09:54:59Z", "WAIT");
        check(opens, deadline, "2026-01-01T09:55:00Z", "CONFIRMED");
        check(opens, deadline, "2026-01-01T09:59:59Z", "CONFIRMED");
        check(opens, deadline, "2026-01-01T10:00:00Z", "RELEASED");
        check(opens, deadline, "2026-01-01T10:00:01Z", "RELEASED");
        Instant extendedDeadline = deadline.plusSeconds(60);
        System.out.println("deadline=" + extendedDeadline);
        check(opens, extendedDeadline, "2026-01-01T10:00:00Z", "CONFIRMED");
    }
}
