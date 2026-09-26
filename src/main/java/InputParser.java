import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class InputParser {

    public static ParsedCommand parse(String line) {
        List<String> parsed = parseTokens(line);
        if (parsed.isEmpty()) {
            return new ParsedCommand(new String[0], null, false, null, false);
        }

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

        if (cmdTokens.isEmpty()) {
            return new ParsedCommand(new String[0], null, false, null, false);
        }

        File outFile = resolveFile(stdoutFile);
        File errFile = resolveFile(stderrFile);

        return new ParsedCommand(cmdTokens.toArray(new String[0]), outFile, appendStdout, errFile, appendStderr);
    }

    private static File resolveFile(String path) {
        if (path == null) {
            return null;
        }
        File file = new File(path);
        if (!file.isAbsolute()) {
            file = new File(System.getProperty("user.dir"), path);
        }
        if (file.getParentFile() != null) {
            file.getParentFile().mkdirs();
        }
        return file;
    }

    public static List<String> parseTokens(String input) {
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
