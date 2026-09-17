import java.io.File;
import java.util.Arrays;
import java.util.Scanner;

public class Main {
    private static final String[] BUILTINS = { "exit", "echo", "type", "pwd", "cd" };

    public static void main(String[] args) throws Exception {
        Scanner sc = new Scanner(System.in);

        while (true) {
            System.out.print("$ ");
            if (!sc.hasNextLine())
                break;

            String line = sc.nextLine().trim();
            if (line.isEmpty())
                continue;

            String[] parts = line.split("\\s+");
            String cmd = parts[0];
            String[] cmdArgs = Arrays.copyOfRange(parts, 1, parts.length);

            // 1. exit
            if (cmd.equals("exit")) {
                int exitCode = cmdArgs.length > 0 ? Integer.parseInt(cmdArgs[0]) : 0;
                System.exit(exitCode);
            }
            // 2. echo
            else if (cmd.equals("echo")) {
                System.out.println(String.join(" ", cmdArgs));
            }
            // 3. pwd
            else if (cmd.equals("pwd")) {
                System.out.println(System.getProperty("user.dir"));
            }
            // 4. cd
            else if (cmd.equals("cd")) {
                handleCd(cmdArgs);
            }
            // 5. type
            else if (cmd.equals("type")) {
                handleType(cmdArgs);
            }
            // 6. External executable
            else {
                handleExternal(parts);
            }
        }
        sc.close();
    }

    static void handleCd(String[] args) {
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

    static void handleType(String[] args) {
        if (args.length == 0)
            return;
        String target = args[0];

        // Check built-in
        for (String b : BUILTINS) {
            if (b.equals(target)) {
                System.out.println(target + " is a shell builtin");
                return;
            }
        }

        // Check PATH
        String execPath = findExecutable(target);
        if (execPath != null) {
            System.out.println(target + " is " + execPath);
        } else {
            System.out.println(target + ": not found");
        }
    }

    private static void handleExternal(String[] parts) {
        String cmd = parts[0];
        String execPath = findExecutable(cmd);

        if (execPath != null) {
            try {
                Process proc = new ProcessBuilder(parts)
                        .inheritIO()
                        .start();
                proc.waitFor();
            } catch (Exception e) {
                System.out.println(cmd + ": " + e.getMessage());
            }
        } else {
            System.out.println(cmd + ": command not found");
        }
    }

    private static String findExecutable(String cmd) {
        String pathEnv = System.getenv("PATH");
        if (pathEnv == null)
            return null;

        String[] dirs = pathEnv.split(":");
        for (String dir : dirs) {
            File file = new File(dir, cmd);
            if (file.exists() && file.canExecute()) {
                return file.getAbsolutePath();
            }
        }
        return null;
    }
}
