public class SeatCopy {
    public static void main(String[] args) {
        int[][] original = {{11, 12}, {21, 22}};
        int[][] trial = original.clone(); // A
        System.out.println(original == trial);
        System.out.println(original[0] == trial[0]);

        trial[0][0] = 99; // B
        System.out.println(original[0][0] + " " + trial[0][0]);

        trial[0] = new int[]{31, 32}; // C
        System.out.println(original[0][0] + " " + trial[0][0]);
        System.out.println(original[0] == trial[0]);
        System.out.println(original[1] == trial[1]);
    }
}
