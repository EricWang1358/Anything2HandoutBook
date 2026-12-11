import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

public class RoomBookingWindow {
    static String checkWindow(Clock clock, Instant opensAt, Instant deadline) {
        Instant now = clock.instant();
        if (now.isBefore(opensAt)) {
            return "WAIT";
        }
        if (now.isBefore(deadline)) {
            return "CONFIRM";
        }
        return "RELEASE";
    }

    static void show(String time, Instant opensAt, Instant deadline) {
        Instant now = Instant.parse(time);
        Clock clock = Clock.fixed(now, ZoneOffset.UTC);
        System.out.println(time + " " + checkWindow(clock, opensAt, deadline));
    }

    public static void main(String[] args) {
        Instant opensAt = Instant.parse("2026-01-01T09:58:00Z");
        Instant deadline = Instant.parse("2026-01-01T10:00:00Z");
        show("2026-01-01T09:57:59Z", opensAt, deadline);
        show("2026-01-01T09:58:00Z", opensAt, deadline);
        show("2026-01-01T09:59:59Z", opensAt, deadline);
        show("2026-01-01T10:00:00Z", opensAt, deadline);
        show("2026-01-01T10:00:01Z", opensAt, deadline);
    }
}
