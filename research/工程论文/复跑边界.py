"""Probe the frozen Java and Python examples on a bounded grid."""

import importlib.util
from itertools import product
from pathlib import Path
import subprocess
import sys
from tempfile import TemporaryDirectory

ROOT = Path(__file__).resolve().parent / "匿名稿"

JAVA_PROBE = """
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

public class DeadlineProbe {
    static boolean confirmed(String result) {
        return result.equals("CONFIRM") || result.equals("CONFIRMED");
    }

    static void require(boolean condition, String context) {
        if (!condition) {
            throw new AssertionError(context);
        }
    }

    public static void main(String[] args) {
        Instant start = Instant.parse("2026-01-01T10:00:00Z");
        int cases = 0;
        for (long base : new long[]{-3600, 0, 3600}) {
            Instant deadline = start.plusSeconds(base);
            for (long offset : new long[]{-1000, -1, 0, 1, 1000}) {
                Clock clock = Clock.fixed(deadline.plusMillis(offset), ZoneOffset.UTC);
                boolean expected = offset < 0;
                String context = deadline + " offset=" + offset;
                require(confirmed(RoomBooking.newDecision(clock, deadline)) == expected, "K " + context);
                require(confirmed(BookingDeadline.confirmBefore(clock, deadline)) == expected, "L " + context);
                require(confirmed(RoomBooking.oldDecision(clock, deadline)) == (offset <= 0), "K old " + context);
                require(confirmed(BookingDeadline.confirmOld(clock, deadline)) == (offset <= 0), "L old " + context);
                cases++;
            }
        }
        System.out.println("Java K/L: " + cases + " shared cases; only equality breaks the original rule");
    }
}
"""


def java_grid():
    k = ROOT / "K" / "RoomBooking.java"
    l = ROOT / "L" / "BookingDeadline.java"
    with TemporaryDirectory(prefix="teaching-java-grid-") as work:
        probe = Path(work) / "DeadlineProbe.java"
        probe.write_text(JAVA_PROBE, encoding="utf-8")
        subprocess.run(["javac", "-encoding", "UTF-8", "-d", work, str(probe), str(k), str(l)], check=True)
        result = subprocess.run(["java", "-cp", work, "DeadlineProbe"], capture_output=True, text=True, check=True)
        print(result.stdout.strip())


def load_export(code):
    spec = importlib.util.spec_from_file_location(f"export_{code}", ROOT / code / "export_pages.py")
    module = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(module)
    return module.export_pages


def python_grid():
    reference = load_export("M")
    other = load_export("N")
    cases = 0
    old_failures = 0
    for size in range(6):
        for stamps in product(range(3), repeat=size):
            snapshot = sorted((stamp, index) for index, stamp in enumerate(stamps))
            for page_size in range(1, 5):
                good_m, output = reference(snapshot, page_size, True)
                good_n = other(snapshot, page_size, True)
                expected_pages = [snapshot[i:i + page_size] for i in range(0, size, page_size)]
                assert good_m == good_n == expected_pages and output == snapshot, (snapshot, page_size)
                bad_m, old_output = reference(snapshot, page_size, False)
                bad_n = other(snapshot, page_size, False)
                assert bad_m == bad_n, (snapshot, page_size)
                old_failures += old_output != snapshot
                cases += 1
    print(f"Python M/N: {cases} shared cases; both fixed rules match expected pages; old key fails {old_failures}")


if __name__ == "__main__":
    sys.dont_write_bytecode = True
    java_grid()
    python_grid()
