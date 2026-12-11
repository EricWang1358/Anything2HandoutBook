import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class ActivityRoster {
    public static void main(String[] args) {
        ArrayList<String> source = new ArrayList<>();
        source.add("Lin");
        List<String> live = Collections.unmodifiableList(source);
        List<String> confirmed = List.copyOf(source);

        System.out.println("before live = " + live);
        System.out.println("before confirmed = " + confirmed);

        source.add("Zhou");
        System.out.println("after live = " + live);
        System.out.println("after confirmed = " + confirmed);

        try {
            live.add("Xu");
        } catch (UnsupportedOperationException e) {
            System.out.println("live.add: UnsupportedOperationException");
        }

        try {
            confirmed.add("Xu");
        } catch (UnsupportedOperationException e) {
            System.out.println("confirmed.add: UnsupportedOperationException");
        }

        System.out.println("final source = " + source);
    }
}
