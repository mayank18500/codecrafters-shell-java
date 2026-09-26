import java.util.Optional;
import java.util.function.Consumer;
import java.util.stream.Stream;

public enum Command {
    ECHO(params -> System.out.println(String.join(" ", params))),
    EXIT(params -> {
        int exitCode = params.length > 0 ? Integer.parseInt(params[0]) : 0;
        LineReader.disableRawMode();
        System.exit(exitCode);
    }),
    TYPE(params -> {
        if (params.length > 0) {
            Builtins.handleType(params, System.out);
        }
    }),
    PWD(params -> System.out.println(System.getProperty("user.dir"))),
    CD(Builtins::handleCd);

    private final Consumer<String[]> consumer;

    Command(Consumer<String[]> consumer) {
        this.consumer = consumer;
    }

    private String getValue() {
        return this.name().toLowerCase();
    }

    public static Optional<Command> getCommand(String command) {
        return Stream.of(Command.values())
                .filter(c -> c.getValue().equalsIgnoreCase(command))
                .findFirst();
    }

    public void execute(String[] params) {
        this.consumer.accept(params);
    }

    public static boolean isBuiltIn(String command) {
        if (command == null) {
            return false;
        }
        return Stream.of(Command.values())
                .map(Command::getValue)
                .anyMatch(command::equalsIgnoreCase);
    }
}
