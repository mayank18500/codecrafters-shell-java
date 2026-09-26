import java.util.Scanner;

public class Main {
    public static void main(String[] args) throws Exception {
        Scanner sc = new Scanner(System.in);
        LineReader.enableRawMode();
        Runtime.getRuntime().addShutdownHook(new Thread(LineReader::disableRawMode));

        while (true) {
            System.out.print("$ ");
            System.out.flush();

            String line = LineReader.readLine(sc);
            if (line == null) {
                break;
            }

            line = line.trim();
            if (line.isEmpty()) {
                continue;
            }

            ParsedCommand command = InputParser.parse(line);
            if (command.isEmpty()) {
                continue;
            }

            CommandExecutor.execute(command);
        }

        LineReader.disableRawMode();
        sc.close();
    }
}
