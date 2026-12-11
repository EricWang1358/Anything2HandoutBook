import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class SignupLists {
    public static void main(String[] args) {
        ArrayList<String> source = new ArrayList<>();
        source.add("Lin");

        List<String> live = Collections.unmodifiableList(source);
        List<String> confirmed = List.copyOf(source);

        source.add("Chen");
        printLists("first", source, live, confirmed);

        source.add("Wu");
        printLists("second", source, live, confirmed);

        tryAdd("live", live);
        tryAdd("confirmed", confirmed);
        System.out.println("source final = " + source);
    }

    private static void printLists(String stage, List<String> source,
                                   List<String> live, List<String> confirmed) {
        System.out.println(stage + " | source=" + source + " | live=" + live
                + " | confirmed=" + confirmed);
    }

    private static void tryAdd(String label, List<String> list) {
        try {
            list.add("Guest");
            System.out.println(label + " add succeeded");
        } catch (UnsupportedOperationException e) {
            System.out.println(label + " add threw UnsupportedOperationException");
        }
    }
}
