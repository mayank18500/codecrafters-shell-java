import java.io.File;
import java.io.FileOutputStream;
import java.io.PrintStream;

public class CommandExecutor {

    public static void execute(ParsedCommand command) {
        if (command.isEmpty()) {
            return;
        }

        String cmd = command.getCommand();
        String[] args = command.getArgs();
        File outFile = command.getOutFile();
        boolean appendStdout = command.isAppendStdout();
        File errFile = command.getErrFile();
        boolean appendStderr = command.isAppendStderr();

        if (Builtins.isBuiltin(cmd)) {
            executeBuiltin(cmd, args, outFile, appendStdout, errFile, appendStderr);
        } else {
            executeExternal(command.getParts(), outFile, appendStdout, errFile, appendStderr);
        }
    }

    private static void executeBuiltin(String cmd, String[] args, File outFile, boolean appendStdout, File errFile, boolean appendStderr) {
        PrintStream outStream = System.out;
        FileOutputStream fos = null;
        FileOutputStream errFos = null;

        if (outFile != null) {
            try {
                fos = new FileOutputStream(outFile, appendStdout);
                outStream = new PrintStream(fos);
            } catch (Exception e) {
                System.out.println("Error: " + e.getMessage());
                return;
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
            Builtins.execute(cmd, args, outStream);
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
    }

    private static void executeExternal(String[] parts, File outFile, boolean appendStdout, File errFile, boolean appendStderr) {
        String cmd = parts[0];
        String execPath = PathResolver.findExecutable(cmd);

        if (execPath != null) {
            LineReader.disableRawMode();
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
            } finally {
                LineReader.enableRawMode();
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
}
