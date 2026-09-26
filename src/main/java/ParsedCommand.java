import java.io.File;

public class ParsedCommand {
    private final String[] parts;
    private final File outFile;
    private final boolean appendStdout;
    private final File errFile;
    private final boolean appendStderr;

    public ParsedCommand(String[] parts, File outFile, boolean appendStdout, File errFile, boolean appendStderr) {
        this.parts = parts;
        this.outFile = outFile;
        this.appendStdout = appendStdout;
        this.errFile = errFile;
        this.appendStderr = appendStderr;
    }

    public String[] getParts() {
        return parts;
    }

    public String getCommand() {
        return parts.length > 0 ? parts[0] : "";
    }

    public String[] getArgs() {
        if (parts.length <= 1) {
            return new String[0];
        }
        String[] args = new String[parts.length - 1];
        System.arraycopy(parts, 1, args, 0, args.length);
        return args;
    }

    public File getOutFile() {
        return outFile;
    }

    public boolean isAppendStdout() {
        return appendStdout;
    }

    public File getErrFile() {
        return errFile;
    }

    public boolean isAppendStderr() {
        return appendStderr;
    }

    public boolean isEmpty() {
        return parts.length == 0;
    }
}
