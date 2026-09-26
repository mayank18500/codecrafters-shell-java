import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

public class Completer {

    public static class Result {
        public final List<String> fullCompletions;
        public final List<String> displayMatches;
        public final String word;

        public Result(List<String> fullCompletions, List<String> displayMatches, String word) {
            this.fullCompletions = fullCompletions;
            this.displayMatches = displayMatches;
            this.word = word;
        }

        public boolean isEmpty() {
            return fullCompletions.isEmpty();
        }

        public int size() {
            return fullCompletions.size();
        }
    }

    public static Result complete(String lineBuffer) {
        int lastSpaceIndex = -1;
        boolean inSingleQuote = false;
        boolean inDoubleQuote = false;

        for (int i = 0; i < lineBuffer.length(); i++) {
            char c = lineBuffer.charAt(i);
            if (c == '\'' && !inDoubleQuote) {
                inSingleQuote = !inSingleQuote;
            } else if (c == '"' && !inSingleQuote) {
                inDoubleQuote = !inDoubleQuote;
            } else if (c == ' ' && !inSingleQuote && !inDoubleQuote) {
                lastSpaceIndex = i;
            }
        }

        if (lastSpaceIndex == -1) {
            // Completing command name
            String prefix = lineBuffer;
            Set<String> matches = new TreeSet<>();
            matches.addAll(Builtins.findMatchingBuiltins(prefix));
            matches.addAll(PathResolver.findMatchingExecutables(prefix));

            List<String> full = new ArrayList<>();
            List<String> display = new ArrayList<>();
            for (String m : matches) {
                full.add(m + " ");
                display.add(m);
            }
            return new Result(full, display, prefix);
        } else {
            // Completing filename / path argument
            String word = lineBuffer.substring(lastSpaceIndex + 1);
            return completePath(word);
        }
    }

    private static Result completePath(String word) {
        String dirPath;
        String filePrefix;
        String pathPrefix;

        int lastSlash = word.lastIndexOf('/');
        if (lastSlash == -1) {
            dirPath = System.getProperty("user.dir");
            filePrefix = word;
            pathPrefix = "";
        } else {
            String dirPart = word.substring(0, lastSlash + 1);
            filePrefix = word.substring(lastSlash + 1);
            pathPrefix = dirPart;
            if (dirPart.startsWith("/")) {
                dirPath = dirPart;
            } else {
                dirPath = new File(System.getProperty("user.dir"), dirPart).getPath();
            }
        }

        File dir = new File(dirPath);
        Set<String> fullMatches = new TreeSet<>();
        Set<String> displayMatches = new TreeSet<>();

        if (dir.exists() && dir.isDirectory()) {
            File[] files = dir.listFiles();
            if (files != null) {
                for (File f : files) {
                    String name = f.getName();
                    if (!name.startsWith(".") || filePrefix.startsWith(".")) {
                        if (name.startsWith(filePrefix)) {
                            if (f.isDirectory()) {
                                fullMatches.add(pathPrefix + name + "/");
                                displayMatches.add(name + "/");
                            } else {
                                fullMatches.add(pathPrefix + name + " ");
                                displayMatches.add(name);
                            }
                        }
                    }
                }
            }
        }

        return new Result(new ArrayList<>(fullMatches), new ArrayList<>(displayMatches), word);
    }

    public static String getLongestCommonPrefix(List<String> list) {
        if (list.isEmpty()) {
            return "";
        }
        String prefix = list.get(0);
        for (int i = 1; i < list.size(); i++) {
            String s = list.get(i);
            int j = 0;
            while (j < prefix.length() && j < s.length() && prefix.charAt(j) == s.charAt(j)) {
                j++;
            }
            prefix = prefix.substring(0, j);
        }
        return prefix;
    }
}
