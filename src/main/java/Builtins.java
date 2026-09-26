import java.io.File;
import java.io.PrintStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public class Builtins {
    public static final Set<String> BUILTIN_NAMES = Set.of("exit", "echo", "type", "pwd", "cd");

    public static boolean isBuiltin(String cmd) {
        return BUILTIN_NAMES.contains(cmd);
    }

    public static List<String> findMatchingBuiltins(String prefix) {
        List<String> matches = new ArrayList<>();
        for (String b : BUILTIN_NAMES) {
            if (b.startsWith(prefix)) {
                matches.add(b);
            }
        }
        return matches;
    }

    public static void execute(String cmd, String[] args, PrintStream out) {
        switch (cmd) {
            case "exit" -> handleExit(args);
            case "echo" -> handleEcho(args, out);
            case "pwd" -> handlePwd(out);
            case "cd" -> handleCd(args);
            case "type" -> handleType(args, out);
        }
    }

    private static void handleExit(String[] args) {
        int exitCode = args.length > 0 ? Integer.parseInt(args[0]) : 0;
        LineReader.disableRawMode();
        System.exit(exitCode);
    }

    private static void handleEcho(String[] args, PrintStream out) {
        out.println(String.join(" ", args));
    }

    private static void handlePwd(PrintStream out) {
        out.println(System.getProperty("user.dir"));
    }

    public static void handleCd(String[] args) {
        if (args.length == 0 || args[0].equals("~")) {
            String home = System.getenv("HOME");
            if (home != null) {
                System.setProperty("user.dir", home);
            }
            return;
        }

        String pathStr = args[0];
        File targetDir;
        if (pathStr.startsWith("/")) {
            targetDir = new File(pathStr);
        } else {
            targetDir = new File(System.getProperty("user.dir"), pathStr);
        }

        try {
            File canonical = targetDir.getCanonicalFile();
            if (canonical.exists() && canonical.isDirectory()) {
                System.setProperty("user.dir", canonical.getPath());
            } else {
                System.out.println("cd: " + pathStr + ": No such file or directory");
            }
        } catch (Exception e) {
            System.out.println("cd: " + pathStr + ": No such file or directory");
        }
    }

    public static void handleType(String[] args, PrintStream out) {
        if (args.length == 0) {
            return;
        }
        String target = args[0];

        if (isBuiltin(target)) {
            out.println(target + " is a shell builtin");
            return;
        }

        String execPath = PathResolver.findExecutable(target);
        if (execPath != null) {
            out.println(target + " is " + execPath);
        } else {
            out.println(target + ": not found");
        }
    }
}
