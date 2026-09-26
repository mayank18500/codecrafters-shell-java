import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;
import java.util.Set;
import java.util.TreeSet;

public class LineReader {
    private static boolean rawMode = false;

    public static void enableRawMode() {
        try {
            Process p = new ProcessBuilder("/bin/sh", "-c", "stty -icanon -echo min 1 </dev/tty").start();
            if (p.waitFor() == 0) {
                rawMode = true;
            }
        } catch (Exception ignored) {
            rawMode = false;
        }
    }

    public static void disableRawMode() {
        if (rawMode) {
            try {
                new ProcessBuilder("/bin/sh", "-c", "stty icanon echo </dev/tty").start().waitFor();
                rawMode = false;
            } catch (Exception ignored) {
            }
        }
    }

    public static String readLine(Scanner fallbackScanner) {
        if (!rawMode) {
            if (fallbackScanner.hasNextLine()) {
                return fallbackScanner.nextLine();
            }
            return null;
        }

        StringBuilder buffer = new StringBuilder();
        int tabCount = 0;

        try {
            while (true) {
                int b = System.in.read();
                if (b == -1) {
                    return buffer.length() == 0 ? null : buffer.toString();
                }

                char c = (char) b;

                // Enter key (CR or LF)
                if (b == 13 || b == 10) {
                    System.out.print("\r\n");
                    System.out.flush();
                    return buffer.toString();
                }
                // Backspace (BS 8 or DEL 127)
                else if (b == 8 || b == 127) {
                    tabCount = 0;
                    if (buffer.length() > 0) {
                        buffer.deleteCharAt(buffer.length() - 1);
                        System.out.print("\b \b");
                        System.out.flush();
                    }
                }
                // Tab key
                else if (b == 9) {
                    tabCount++;
                    String current = buffer.toString();

                    if (current.isEmpty() || current.contains(" ")) {
                        System.out.print("\u0007");
                        System.out.flush();
                        tabCount = 0;
                        continue;
                    }

                    List<String> completions = getCompletions(current);

                    if (completions.isEmpty()) {
                        System.out.print("\u0007");
                        System.out.flush();
                        tabCount = 0;
                    } else if (completions.size() == 1) {
                        String match = completions.get(0);
                        String suffix = match.substring(current.length()) + " ";
                        buffer.append(suffix);
                        System.out.print(suffix);
                        System.out.flush();
                        tabCount = 0;
                    } else {
                        String lcp = getLongestCommonPrefix(completions);
                        if (lcp.length() > current.length()) {
                            String suffix = lcp.substring(current.length());
                            buffer.append(suffix);
                            System.out.print(suffix);
                            System.out.flush();
                            tabCount = 0;
                        } else {
                            if (tabCount == 1) {
                                System.out.print("\u0007");
                                System.out.flush();
                            } else if (tabCount >= 2) {
                                System.out.print("\r\n");
                                System.out.print(String.join("  ", completions));
                                System.out.print("\r\n$ " + buffer.toString());
                                System.out.flush();
                                tabCount = 0;
                            }
                        }
                    }
                }
                // Ctrl+C
                else if (b == 3) {
                    tabCount = 0;
                    buffer.setLength(0);
                    System.out.print("^C\r\n$ ");
                    System.out.flush();
                }
                // Ctrl+D
                else if (b == 4) {
                    if (buffer.length() == 0) {
                        return null;
                    }
                }
                // Printable characters
                else if (b >= 32 && b <= 126) {
                    tabCount = 0;
                    buffer.append(c);
                    System.out.print(c);
                    System.out.flush();
                }
            }
        } catch (Exception e) {
            return buffer.length() == 0 ? null : buffer.toString();
        }
    }

    private static List<String> getCompletions(String prefix) {
        Set<String> matches = new TreeSet<>();
        matches.addAll(Builtins.findMatchingBuiltins(prefix));
        matches.addAll(PathResolver.findMatchingExecutables(prefix));
        return new ArrayList<>(matches);
    }

    private static String getLongestCommonPrefix(List<String> list) {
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
