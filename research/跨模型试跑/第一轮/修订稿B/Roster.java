import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class Roster {
    public static void main(String[] args) {
        ArrayList<String> source = new ArrayList<>();
        source.add("Lin");
        List<String> live = Collections.unmodifiableList(source);
        if (args.length > 0) {
            source.add("He");
        }
        List<String> saved = List.copyOf(source);
        if (args.length == 0) {
            source.add("He");
        }
        System.out.println("source " + source);
        System.out.println("live   " + live);
        System.out.println("saved  " + saved);
        tryAdd("live", live);
        tryAdd("saved", saved);
    }

    private static void tryAdd(String label, List<String> list) {
        try {
            list.add("Wu");
            System.out.println(label + " add succeeded");
        } catch (UnsupportedOperationException e) {
            System.out.println(label + " add " + e.getClass().getSimpleName());
        }
    }
}
