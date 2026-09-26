import java.io.File;
import java.io.FileOutputStream;
import java.io.PrintStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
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

            List<String> parsed = parseLine(line);
            if (parsed.isEmpty())
                continue;

            List<String> cmdTokens = new ArrayList<>();
            String stdoutFile = null;
            boolean appendStdout = false;
            String stderrFile = null;
            boolean appendStderr = false;

            for (int i = 0; i < parsed.size(); i++) {
                String token = parsed.get(i);
                if (token.equals(">") || token.equals("1>")) {
                    if (i + 1 < parsed.size()) {
                        stdoutFile = parsed.get(i + 1);
                        appendStdout = false;
                        i++;
                    }
                } else if (token.equals(">>") || token.equals("1>>")) {
                    if (i + 1 < parsed.size()) {
                        stdoutFile = parsed.get(i + 1);
                        appendStdout = true;
                        i++;
                    }
                } else if (token.equals("2>")) {
                    if (i + 1 < parsed.size()) {
                        stderrFile = parsed.get(i + 1);
                        appendStderr = false;
                        i++;
                    }
                } else if (token.equals("2>>")) {
                    if (i + 1 < parsed.size()) {
                        stderrFile = parsed.get(i + 1);
                        appendStderr = true;
                        i++;
                    }
                } else {
                    cmdTokens.add(token);
                }
            }

            if (cmdTokens.isEmpty())
                continue;

            String[] parts = cmdTokens.toArray(new String[0]);
            String cmd = parts[0];
            String[] cmdArgs = Arrays.copyOfRange(parts, 1, parts.length);

            File outFile = null;
            if (stdoutFile != null) {
                outFile = new File(stdoutFile);
                if (!outFile.isAbsolute()) {
                    outFile = new File(System.getProperty("user.dir"), stdoutFile);
                }
                if (outFile.getParentFile() != null) {
                    outFile.getParentFile().mkdirs();
                }
            }

            File errFile = null;
            if (stderrFile != null) {
                errFile = new File(stderrFile);
                if (!errFile.isAbsolute()) {
                    errFile = new File(System.getProperty("user.dir"), stderrFile);
                }
                if (errFile.getParentFile() != null) {
                    errFile.getParentFile().mkdirs();
                }
            }

            boolean isBuiltin = cmd.equals("exit") || cmd.equals("echo") || cmd.equals("pwd") || cmd.equals("cd") || cmd.equals("type");

            if (isBuiltin) {
                PrintStream outStream = System.out;
                FileOutputStream fos = null;
                FileOutputStream errFos = null;

                if (outFile != null) {
                    try {
                        fos = new FileOutputStream(outFile, appendStdout);
                        outStream = new PrintStream(fos);
                    } catch (Exception e) {
                        System.out.println("Error: " + e.getMessage());
                        continue;
                    }
                }

                if (errFile != null) {
                    try {
                        errFos = new FileOutputStream(errFile, appendStderr);
                    } catch (Exception e) {
                        System.out.println("Error: " + e.getMessage());
                    }
                }

                try {
                    // 1. exit
                    if (cmd.equals("exit")) {
                        int exitCode = cmdArgs.length > 0 ? Integer.parseInt(cmdArgs[0]) : 0;
                        System.exit(exitCode);
                    }
                    // 2. echo
                    else if (cmd.equals("echo")) {
                        outStream.println(String.join(" ", cmdArgs));
                    }
                    // 3. pwd
                    else if (cmd.equals("pwd")) {
                        outStream.println(System.getProperty("user.dir"));
                    }
                    // 4. cd
                    else if (cmd.equals("cd")) {
                        handleCd(cmdArgs);
                    }
                    // 5. type
                    else if (cmd.equals("type")) {
                        handleType(cmdArgs, outStream);
                    }
                } finally {
                    if (fos != null) {
                        try {
                            outStream.flush();
                            fos.close();
                        } catch (Exception ignored) {
                        }
                    }
                    if (errFos != null) {
                        try {
                            errFos.close();
                        } catch (Exception ignored) {
                        }
                    }
                }
            } else {
                handleExternal(parts, outFile, appendStdout, errFile, appendStderr);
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
        handleType(args, System.out);
    }

    static void handleType(String[] args, PrintStream out) {
        if (args.length == 0)
            return;
        String target = args[0];

        // Check built-in
        for (String b : BUILTINS) {
            if (b.equals(target)) {
                out.println(target + " is a shell builtin");
                return;
            }
        }

        // Check PATH
        String execPath = findExecutable(target);
        if (execPath != null) {
            out.println(target + " is " + execPath);
        } else {
            out.println(target + ": not found");
        }
    }

    private static void handleExternal(String[] parts, File outFile, boolean appendStdout, File errFile, boolean appendStderr) {
        String cmd = parts[0];
        String execPath = findExecutable(cmd);

        if (execPath != null) {
            try {
                ProcessBuilder pb = new ProcessBuilder(parts);
                if (outFile != null) {
                    if (appendStdout) {
                        pb.redirectOutput(ProcessBuilder.Redirect.appendTo(outFile));
                    } else {
                        pb.redirectOutput(ProcessBuilder.Redirect.to(outFile));
                    }
                } else {
                    pb.redirectOutput(ProcessBuilder.Redirect.INHERIT);
                }

                if (errFile != null) {
                    if (appendStderr) {
                        pb.redirectError(ProcessBuilder.Redirect.appendTo(errFile));
                    } else {
                        pb.redirectError(ProcessBuilder.Redirect.to(errFile));
                    }
                } else {
                    pb.redirectError(ProcessBuilder.Redirect.INHERIT);
                }

                pb.redirectInput(ProcessBuilder.Redirect.INHERIT);

                Process proc = pb.start();
                proc.waitFor();
            } catch (Exception e) {
                System.out.println(cmd + ": " + e.getMessage());
            }
        } else {
            if (outFile != null) {
                try {
                    new FileOutputStream(outFile, appendStdout).close();
                } catch (Exception ignored) {
                }
            }
            if (errFile != null) {
                try {
                    new FileOutputStream(errFile, appendStderr).close();
                } catch (Exception ignored) {
                }
            }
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

    private static List<String> parseLine(String input) {
        List<String> tokens = new ArrayList<>();
        StringBuilder currentToken = new StringBuilder();
        boolean inSingleQuote = false;
        boolean inDoubleQuote = false;
        boolean hasToken = false;

        for (int i = 0; i < input.length(); i++) {
            char c = input.charAt(i);

            if (c == '\\') {
                if (inSingleQuote) {
                    currentToken.append('\\');
                    hasToken = true;
                } else if (inDoubleQuote) {
                    if (i + 1 < input.length()) {
                        char next = input.charAt(i + 1);
                        if (next == '\\' || next == '"' || next == '$' || next == '\n') {
                            currentToken.append(next);
                            i++;
                            hasToken = true;
                        } else {
                            currentToken.append('\\');
                            hasToken = true;
                        }
                    } else {
                        currentToken.append('\\');
                        hasToken = true;
                    }
                } else {
                    if (i + 1 < input.length()) {
                        i++;
                        currentToken.append(input.charAt(i));
                        hasToken = true;
                    } else {
                        currentToken.append('\\');
                        hasToken = true;
                    }
                }
            } else if (c == '\'' && !inDoubleQuote) {
                inSingleQuote = !inSingleQuote;
                hasToken = true;
            } else if (c == '"' && !inSingleQuote) {
                inDoubleQuote = !inDoubleQuote;
                hasToken = true;
            } else if (Character.isWhitespace(c) && !inSingleQuote && !inDoubleQuote) {
                if (hasToken) {
                    tokens.add(currentToken.toString());
                    currentToken.setLength(0);
                    hasToken = false;
                }
            } else {
                currentToken.append(c);
                hasToken = true;
            }
        }

        if (hasToken) {
            tokens.add(currentToken.toString());
        }

        return tokens;
    }
}
