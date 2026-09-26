# ⚡ Custom POSIX Unix Shell in Java

[![progress-banner](https://backend.codecrafters.io/progress/shell/4e737b64-d203-435e-9311-29fcb934a62e)](https://app.codecrafters.io/users/mayank18500?r=2qF)
[![Java Version](https://img.shields.io/badge/Java-21%2B-ED8B00?style=for-the-badge&logo=openjdk&logoColor=white)](https://openjdk.org/)
[![License](https://img.shields.io/badge/License-MIT-blue.svg?style=for-the-badge)](LICENSE)
[![Platform](https://img.shields.io/badge/Platform-Linux%20%7C%20macOS-lightgrey?style=for-the-badge&logo=linux&logoColor=white)](https://www.kernel.org/)

A lightweight, robust, and extensible **POSIX-compliant Unix Shell** implemented from scratch in Java. Built with clean modular architecture, low-level process management, custom lexical parsing, standard I/O stream redirection, and real-time non-canonical terminal Tab autocompletion.

---

## 🚀 Key Features

- **Interactive REPL**: Read-Eval-Print Loop with immediate character-by-character processing.
- **Custom Lexical State-Machine Tokenizer**:
  - Full support for **single quotes** (`'...'`) preserving literal text.
  - Full support for **double quotes** (`"..."`) with escape sequence interpolation (`\"`, `\\`, `\$`, `\n`).
  - Unquoted backslash character escaping (`\ `).
- **Comprehensive Shell Builtins**:
  - `cd <path>`: Supports home directory (`~`), absolute paths, and relative directory navigation (`.` and `..`).
  - `pwd`: Displays the current working directory.
  - `echo <args>`: Prints arguments with space preservation.
  - `type <command>`: Differentiates shell builtins from `$PATH` binaries.
  - `exit <code>`: Graceful terminal cleanup and process exit.
- **Full I/O Stream Redirection**:
  - `>` / `1>`: Standard output redirection (overwrite).
  - `>>` / `1>>`: Standard output redirection (append).
  - `2>`: Standard error redirection (overwrite).
  - `2>>`: Standard error redirection (append).
  - Automatic parent directory creation (`mkdirs`) for destination paths.
- **External Process Management**:
  - Resolves executable binaries across directories in `$PATH`.
  - Spawns and manages sub-processes via Java `ProcessBuilder`.
  - Seamlessly handles process isolation and standard stream inheritance.
- **Smart Real-Time Tab Autocompletion**:
  - **Command Autocompletion**: Autocompletes builtins and `$PATH` executables with trailing space (`<command> `).
  - **Filename & Directory Autocompletion**: Context-aware path completion supporting relative, nested, and absolute paths (`<file> ` or `<dir>/`).
  - **Longest Common Prefix (LCP)**: Partially expands multi-candidate matches up to their common prefix.
  - **Multi-Candidate Listing**: Double-Tab press displays candidates in two-space formatted columns.
  - **Terminal Bell**: Emits `\u0007` on unmatched prefixes.
- **Low-Level POSIX TTY Control**:
  - Toggles non-canonical terminal mode (`stty -icanon -echo min 1`) for key-level interception.
  - Preserves output post-processing (`onlcr`) for clean `\r\n` line alignment.
  - JVM shutdown hook ensures terminal settings are always restored upon exit.

---

## 🏗️ System Architecture

```mermaid
graph TD
    User([User Keyboard Input]) -->|Raw TTY Keystrokes| LR[LineReader]
    LR -->|Tab Keypress| Comp[Completer]
    Comp -->|Search Builtins| B[Builtins]
    Comp -->|Search Executables| PR[PathResolver]
    Comp -->|Search Files & Dirs| FS[(File System)]
    
    LR -->|Complete Command Line| Main[Main REPL Loop]
    Main --> IP[InputParser]
    IP -->|Tokenization & Redirection Extraction| PC[ParsedCommand Model]
    
    Main --> CE[CommandExecutor]
    CE -->|If Builtin| B
    CE -->|If External Binary| PB[ProcessBuilder / Subprocess]
    
    B -->|stdout / stderr| Redir[File Redirection Streams]
    PB -->|stdout / stderr| Redir
```

---

## 📂 Project Structure

```
.
├── src/
│   └── main/
│       └── java/
│           ├── Main.java             # Entry point & REPL loop
│           ├── LineReader.java       # POSIX TTY raw mode & character stream reader
│           ├── Completer.java        # Tab autocompletion engine (commands, files, dirs, LCP)
│           ├── InputParser.java      # State-machine tokenizer & redirection parser
│           ├── ParsedCommand.java    # Structured command and redirection data model
│           ├── Builtins.java         # Builtin commands (cd, pwd, echo, type, exit)
│           ├── PathResolver.java     # $PATH executable discovery & validation
│           └── CommandExecutor.java  # Process lifecycle and I/O stream routing
├── pom.xml                           # Maven build configuration
├── your_program.sh                   # Compilation & execution wrapper
└── README.md                         # Project documentation
```

---

## 🛠️ Getting Started

### Prerequisites
- **Java JDK 21+** (or Java 26 preview)
- **Maven**
- **Linux** / **macOS** (POSIX-compliant environment)

### Build & Run Locally

1. **Clone the repository**:
   ```bash
   git clone https://github.com/your-username/codecrafters-shell-java.git
   cd codecrafters-shell-java
   ```

2. **Compile using Maven**:
   ```bash
   mvn clean package
   ```

3. **Launch the shell**:
   ```bash
   ./your_program.sh
   ```

---

## 💻 Usage Examples

### 1. Built-in Commands & Navigation
```bash
$ pwd
/home/user/projects

$ cd /tmp
$ pwd
/tmp

$ type cd
cd is a shell builtin

$ type ls
ls is /bin/ls
```

### 2. Lexical Parsing & Quoting
```bash
$ echo 'hello   world'
hello   world

$ echo "hello \"nested quotes\" and \\escapes"
hello "nested quotes" and \escapes
```

### 3. Output & Error Redirection
```bash
# Overwrite standard output
$ echo "first line" > output.txt
$ cat output.txt
first line

# Append standard output
$ echo "second line" >> output.txt
$ cat output.txt
first line
second line

# Redirect standard error
$ ls -1 nonexistent 2> error.log
$ cat error.log
ls: cannot access 'nonexistent': No such file or directory
```

### 4. Interactive Tab Autocompletion
```bash
# Autocompleting built-in commands
$ ech<TAB>
$ echo 

# Autocompleting executables in PATH
$ custom_exe_1<TAB>
$ custom_exe_1 

# Autocompleting file and directory paths
$ stat pineappl<TAB>
$ stat pineapple-98.txt 

$ cd src/ma<TAB>
$ cd src/main/
```

---

## 🧠 Technical Highlights

- **Non-Canonical TTY Stream**: Uses `stty -icanon -echo min 1 </dev/tty` to intercept single keystrokes without waiting for line buffering, while preserving output post-processing (`onlcr`) for terminal alignment.
- **Robust State-Machine Parser**: Custom lexical scanner handles complex combinations of single quotes, double quotes, and backslash escape sequences in $O(N)$ linear time.
- **Longest Common Prefix (LCP) Algorithm**: Implements prefix resolution across candidate arrays to auto-expand common path/command prefixes before listing alternatives.
- **Safe Process Isolation**: Manages child process standard input/output/error streams via `ProcessBuilder.Redirect` without leaking parent process file descriptors.

---

## 📜 License
This project is open source and available under the [MIT License](LICENSE).
