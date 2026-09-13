import java.util.Scanner;

public class Main {
    public static void main(String[] args) throws Exception {
        Scanner in = new Scanner(System.in);
        while (true) {
            System.out.print("$ ");
            String input = in.nextLine();
            System.out.println(input + ": command not found");
        }
    }
}
