import java.util.Scanner;

public class Main {
    public static void main(String[] args) throws Exception {
        Scanner in = new Scanner(System.in);
        while (true) {
            System.out.print("$ ");
            String input = in.nextLine();

            if (input.equals("exit"))
                return;

            String[] parts = input.split(" ", 2);

            String command = parts[0];

            String argument = parts.length > 1 ? parts[1] : "";

            if (command.contains("echo"))
                System.out.println(argument);
            else if (command.contains("type")) {
                if (argument.contains("echo") || argument.contains("type") || argument.contains("exit"))
                    System.out.println(argument + " is a shell builtin");
                else
                    System.out.println(argument + ": not found");
            } else {
                System.out.println(command + ": command not found");
            }
        }
    }
}
