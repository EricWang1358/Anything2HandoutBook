import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

public class RoomBooking {
    static String oldDecision(Clock clock, Instant deadline) {
        Instant now = clock.instant();
        if (now.isAfter(deadline)) {
            return "RELEASE";
        } else {
            return "CONFIRM";
        }
    }

    static String newDecision(Clock clock, Instant deadline) {
        Instant now = clock.instant();
        if (now.isBefore(deadline)) {
            return "CONFIRM";
        } else {
            return "RELEASE";
        }
    }

    static void show(Instant now, Instant deadline, String expected) {
        Clock clock = Clock.fixed(now, ZoneOffset.UTC);
        System.out.println(now + " expected=" + expected
                + " old=" + oldDecision(clock, deadline)
                + " new=" + newDecision(clock, deadline));
    }

    public static void main(String[] args) {
        Instant deadline = Instant.parse("2026-01-01T10:00:00Z");
        show(Instant.parse("2026-01-01T09:59:59Z"), deadline, "CONFIRM");
        show(Instant.parse("2026-01-01T10:00:00Z"), deadline, "RELEASE");
        show(Instant.parse("2026-01-01T10:00:01Z"), deadline, "RELEASE");
    }
}
