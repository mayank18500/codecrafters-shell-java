import java.io.File;
import java.util.ArrayList;
import java.util.List;

public class PathResolver {

    public static String findExecutable(String cmd) {
        String pathEnv = System.getenv("PATH");
        if (pathEnv == null) {
            return null;
        }

        String[] dirs = pathEnv.split(":");
        for (String dir : dirs) {
            File file = new File(dir, cmd);
            if (file.exists() && file.canExecute()) {
                return file.getAbsolutePath();
            }
        }
        return null;
    }

    public static List<String> findMatchingExecutables(String prefix) {
        List<String> matches = new ArrayList<>();
        String pathEnv = System.getenv("PATH");
        if (pathEnv == null) {
            return matches;
        }

        String[] dirs = pathEnv.split(":");
        for (String dir : dirs) {
            File d = new File(dir);
            if (d.exists() && d.isDirectory()) {
                File[] files = d.listFiles();
                if (files != null) {
                    for (File f : files) {
                        if (f.canExecute() && !f.isDirectory() && f.getName().startsWith(prefix)) {
                            matches.add(f.getName());
                        }
                    }
                }
            }
        }
        return matches;
    }
}
