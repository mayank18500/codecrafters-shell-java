# Comprehensive Technical Guide: Custom Unix Shell in Java

Welcome to the complete technical guide for your **Custom Unix Shell** project. This document breaks down the entire system architecture, operating system concepts, low-level Java implementation details, and interview preparation topics.

---

## 1. High-Level Architecture

The shell is structured into decoupled, modular components following the Single Responsibility Principle:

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
    CE -->|If External Binary| PB[ProcessBuilder / OS Subprocess]
    
    B -->|stdout / stderr| Redir[File Redirection Streams]
    PB -->|stdout / stderr| Redir
```

---

## 2. Component Breakdown

### A. `Main.java` (The REPL Core)
**Responsibility**: Entry point, initializes terminal settings, runs the Read-Eval-Print-Loop (REPL), and guarantees terminal recovery on shutdown.

- **REPL Lifecycle**:
  1. **Read**: Prompts `$ ` and reads a complete line using `LineReader`.
  2. **Eval**: Parses the line into tokens and executes it via `CommandExecutor`.
  3. **Print**: Output streams display to terminal or write to redirected files.
  4. **Loop**: Repeats continuously until `exit` or `EOF` (`Ctrl+D`).
- **Shutdown Hook**: Registers `Runtime.getRuntime().addShutdownHook(...)` to ensure the terminal is never left in an un-echoed or raw state if the process terminates abnormally.

---

### B. `InputParser.java` & `ParsedCommand.java` (Lexical Tokenizer)
**Responsibility**: Converts raw string input into sanitized command arguments and extracts I/O redirection targets.

#### 1. Quote & Escape State Machine
Standard `String.split(" ")` breaks when handling quotes (e.g. `echo 'hello world'`). `InputParser.parseTokens` uses an iterative character state machine:
- **Single Quotes (`'...'`)**: Preserves all characters inside literally. No escape sequences allowed.
- **Double Quotes (`"..."`)**: Preserves spaces, but interprets specific escape characters: `\"`, `\\`, `\$`, `\n`.
- **Unquoted Backslashes (`\c`)**: Escapes the immediately following character literally.

#### 2. Redirection Operator Extraction
The parser scans tokens for operators and extracts target file paths:
- `>` or `1>`: Standard Output (Overwrite)
- `>>` or `1>>`: Standard Output (Append)
- `2>`: Standard Error (Overwrite)
- `2>>`: Standard Error (Append)

It resolves relative file paths against the current working directory (`user.dir`) and automatically creates parent directories using `mkdirs()`.

---

### C. `Builtins.java` (Shell Builtins)
**Responsibility**: Executes internal shell commands directly within the JVM process.

| Built-in | Purpose & Implementation |
| :--- | :--- |
| `cd <path>` | Changes working directory by updating `System.setProperty("user.dir", canonicalPath)`. Supports `~` (home directory), absolute paths, and relative navigation (`.` and `..`). |
| `pwd` | Prints the current working directory from `System.getProperty("user.dir")`. |
| `echo <args>` | Joins arguments with a single space and prints them to the output stream. |
| `type <cmd>` | Checks if a command is a shell builtin; if not, searches `$PATH` to locate the binary. |
| `exit <code>` | Restores terminal mode and terminates the JVM via `System.exit(exitCode)`. |

---

### D. `PathResolver.java` (Executable Locator)
**Responsibility**: Locates external executable binaries on the host system.

- Reads the system environment variable `System.getenv("PATH")`.
- Splits by delimiter (`:` on POSIX systems).
- Iterates over each directory and verifies `file.exists() && file.canExecute() && !file.isDirectory()`.

---

### E. `CommandExecutor.java` (Execution & Redirection)
**Responsibility**: Sets up input/output file streams and manages child process spawning.

- **Builtin Redirection**: Opens a `FileOutputStream` (with `append` flag) and wraps it in a `PrintStream`. Passes this stream to builtin handlers.
- **External Process Redirection**: Configures `ProcessBuilder`:
  - `redirectOutput(Redirect.to(outFile))` or `Redirect.appendTo(outFile)`.
  - `redirectError(Redirect.to(errFile))` or `Redirect.appendTo(errFile)`.
  - Inherits standard I/O when not redirected.
- **Terminal State Management**: Temporarily restores cooked mode (`stty icanon echo`) before spawning child processes and re-enables non-canonical mode after `proc.waitFor()`.

---

### F. `LineReader.java` & `Completer.java` (TTY Control & Autocompletion)

#### 1. Terminal Modes: Canonical vs Non-Canonical
- **Standard (Canonical/Cooked Mode)**: The OS line discipline buffers input until the user presses `Enter`. `System.in.read()` cannot see keypresses like `<TAB>` individually.
- **Non-Canonical Mode (`stty -icanon -echo min 1 </dev/tty`)**:
  - `-icanon`: Disables line buffering, allowing immediate single-byte reads.
  - `-echo`: Disables default terminal echoing so our shell controls what is printed.
  - Keeps output post-processing (`onlcr`) enabled so `\n` correctly maps to carriage return + line feed (`\r\n`).

#### 2. Autocompletion Engine
When the user presses `<TAB>` (ASCII byte `9`):
1. **Context Detection**:
   - If buffer has no whitespace $\rightarrow$ Completes **Command Name** (Builtins + `$PATH` executables).
   - If buffer has whitespace $\rightarrow$ Completes **Filename / Directory Path**.
2. **Path & Directory Traversal**:
   - Parses the directory part and file prefix from the current word.
   - Files are completed with a trailing space (`file.txt `).
   - Directories are completed with a trailing slash (`mydir/`), allowing immediate sub-path exploration.
3. **Candidate Resolution**:
   - **0 Matches**: Emits terminal bell character (`\u0007`).
   - **1 Match**: Appends the unique match suffix.
   - **Multiple Matches with Common Prefix**: Computes **Longest Common Prefix (LCP)** and completes up to that prefix.
   - **Multiple Matches without Extension**:
     - *1st Tab*: Rings bell (`\u0007`).
     - *2nd Consecutive Tab*: Prints all candidates separated by two spaces (`  `), then re-renders the prompt and current line.

---

## 3. Key Concepts to Mention in Interviews

When describing this project to technical interviewers:

1. **Process Management & Stream Redirection**:
   > *"I engineered standard I/O stream redirection using Java's `ProcessBuilder` and `FileOutputStream` file descriptors, handling overwrite (`>`) and append (`>>`) modes for both stdout (`1>`) and stderr (`2>`)."*

2. **Lexical Parsing State Machine**:
   > *"I built a custom lexical tokenizer that manages nested quoting contexts (single vs double quotes) and backslash escaping without relying on fragile regex splits."*

3. **POSIX TTY & Non-Canonical Input**:
   > *"To implement real-time Tab autocompletion, I controlled terminal driver states using `stty -icanon -echo`, processing raw input streams byte-by-byte while preserving `onlcr` output formatting."*

4. **Autocompletion Algorithm**:
   > *"The autocompleter searches both builtins and `$PATH` binaries or filesystem paths, deduplicating candidates via a `TreeSet` and performing Longest Common Prefix (LCP) multi-candidate resolution."*
