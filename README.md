# Java POSIX-Compliant Shell

This project is a custom POSIX-compliant shell implemented in Java. It is capable of interpreting shell commands, running external programs, and executing a variety of builtin commands. It supports advanced shell features such as I/O redirection, background jobs, piping, and robust quote/escape sequence parsing.

## Features

- **Builtin Commands**: 
  - `cd` - Change the current working directory.
  - `pwd` - Print the current working directory.
  - `echo` - Print arguments to the standard output.
  - `exit` - Exit the shell with a given status code.
  - `type` - Indicate how a command name is interpreted.
  - `jobs` - List active and recently finished background jobs.
- **External Program Execution**: Resolves and executes external commands found in the system's `PATH`.
- **I/O Redirection**: Supports redirecting standard output and standard error:
  - `>` or `1>`: Redirect standard output (overwrite).
  - `>>` or `1>>`: Redirect standard output (append).
  - `2>`: Redirect standard error (overwrite).
  - `2>>`: Redirect standard error (append).
- **Pipelines (`|`)**: Allows chaining multiple commands together, passing the standard output of one command as the standard input to the next. Smoothly handles pipelines containing both external commands and shell builtins.
- **Background Jobs (`&`)**: Allows executing commands in the background without blocking the shell. The `jobs` builtin can be used to monitor the status of these background processes.
- **Advanced Parsing**: Supports single quotes (`'`), double quotes (`"`), and backslash escaping (`\`) for complex command-line arguments.

## Running the Shell

To run the shell locally, ensure you have Java and Maven installed.

You can use the provided script to build and run the shell:

```bash
./your_program.sh
```

Alternatively, you can compile and run it directly using Maven.

## Background

This project was built as a solution to the ["Build Your Own Shell" Challenge](https://app.codecrafters.io/courses/shell/overview) on CodeCrafters.
