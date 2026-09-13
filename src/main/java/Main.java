import java.util.Scanner;

public class Main {
    public static void main(String[] args) throws Exception {
        System.out.print("$ ");
        Scanner in = new Scanner(System.in);
        String input = in.nextLine();
        System.out.println(input + ": command not found");
    }
}
