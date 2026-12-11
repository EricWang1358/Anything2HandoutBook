public class SeatTransfer {
    public static void main(String[] args) {
        int[][] original = {{11, 12}, {21, 22}};
        int[][] trial = original.clone();
        trial[0][0] = 90; // P
        trial[0] = trial[0].clone(); // Q
        System.out.println(original[0] == trial[0]);

        trial[0][1] = 91; // R
        trial[1][0] = 80; // S
        System.out.println(original[0][0] + " " + original[0][1]);
        System.out.println(trial[0][0] + " " + trial[0][1]);
        System.out.println(original[1][0] + " " + trial[1][0]);
    }
}
