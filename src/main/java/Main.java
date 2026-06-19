import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

public class Main {
    public static void main(String[] args) throws Exception {
        Scanner scanner = new Scanner(System.in);
        String pathEnv = System.getenv("PATH");
        while (true) {
            reapJobs(false, null);
            System.out.print("$ ");
            if (!scanner.hasNextLine()) break;
            String input = scanner.nextLine();
            if (input.isEmpty()) continue;

            List<String> parsedArgs = parseInput(input);
            if (parsedArgs.isEmpty()) continue;

            String outFile = null;
            String errFile = null;
            boolean outAppend = false;
            boolean errAppend = false;
            for (int i = 0; i < parsedArgs.size(); i++) {
                String arg = parsedArgs.get(i);
                if (arg.equals(">") || arg.equals("1>")) {
                    if (i + 1 < parsedArgs.size()) {
                        outFile = parsedArgs.get(i + 1);
                        outAppend = false;
                        parsedArgs.subList(i, i + 2).clear();
                        i--;
                    }
                } else if (arg.equals(">>") || arg.equals("1>>")) {
                    if (i + 1 < parsedArgs.size()) {
                        outFile = parsedArgs.get(i + 1);
                        outAppend = true;
                        parsedArgs.subList(i, i + 2).clear();
                        i--;
                    }
                } else if (arg.equals("2>")) {
                    if (i + 1 < parsedArgs.size()) {
                        errFile = parsedArgs.get(i + 1);
                        errAppend = false;
                        parsedArgs.subList(i, i + 2).clear();
                        i--;
                    }
                } else if (arg.equals("2>>")) {
                    if (i + 1 < parsedArgs.size()) {
                        errFile = parsedArgs.get(i + 1);
                        errAppend = true;
                        parsedArgs.subList(i, i + 2).clear();
                        i--;
                    }
                }
            }

            boolean inBackground = false;
            if (!parsedArgs.isEmpty() && parsedArgs.get(parsedArgs.size() - 1).equals("&")) {
                inBackground = true;
                parsedArgs.remove(parsedArgs.size() - 1);
            }

            if (parsedArgs.isEmpty()) continue;

            if (outFile != null) {
                Path outPath = Paths.get(System.getProperty("user.dir")).resolve(outFile);
                if (outPath.getParent() != null) Files.createDirectories(outPath.getParent());
                if (!outAppend) {
                    Files.writeString(outPath, "");
                } else if (!Files.exists(outPath)) {
                    Files.writeString(outPath, "");
                }
            }
            if (errFile != null) {
                Path errPath = Paths.get(System.getProperty("user.dir")).resolve(errFile);
                if (errPath.getParent() != null) Files.createDirectories(errPath.getParent());
                if (!errAppend) {
                    Files.writeString(errPath, "");
                } else if (!Files.exists(errPath)) {
                    Files.writeString(errPath, "");
                }
            }

            String cmd = parsedArgs.get(0);

            // All commands (both external and built-in) now flow into the pipeline execution engine.
            // This allows builtins to participate in pipes smoothly!
                List<List<String>> pipelineArgs = new ArrayList<>();
                List<String> currentCmd = new ArrayList<>();
                for (String arg : parsedArgs) {
                    if (arg.equals("|")) {
                        pipelineArgs.add(currentCmd);
                        currentCmd = new ArrayList<>();
                    } else {
                        currentCmd.add(arg);
                    }
                }
                pipelineArgs.add(currentCmd);

                boolean allFound = true;
                boolean hasBuiltin = false;
                for (List<String> cmdArgs : pipelineArgs) {
                    if (cmdArgs.isEmpty()) {
                        allFound = false;
                        printErr("syntax error near unexpected token `|'", errFile);
                        break;
                    }
                    String cmdName = cmdArgs.get(0);
                    if (isBuiltin(cmdName)) {
                        hasBuiltin = true;
                    } else if (getPath(cmdName, pathEnv) == null) {
                        printErr(cmdName + ": command not found", errFile);
                        allFound = false;
                        break;
                    }
                }

                if (allFound) {
                    if (!hasBuiltin) {
                        List<ProcessBuilder> builders = new ArrayList<>();
                        for (List<String> cmdArgs : pipelineArgs) {
                            ProcessBuilder pb = new ProcessBuilder(cmdArgs);
                            pb.directory(new File(System.getProperty("user.dir")));
                            builders.add(pb);
                        }

                        builders.get(0).redirectInput(ProcessBuilder.Redirect.INHERIT);

                        for (int i = 0; i < builders.size() - 1; i++) {
                            builders.get(i).redirectError(ProcessBuilder.Redirect.INHERIT);
                        }

                        ProcessBuilder lastPb = builders.get(builders.size() - 1);

                        if (outFile != null) {
                            File outF = Paths.get(System.getProperty("user.dir")).resolve(outFile).toFile();
                            if (outAppend) {
                                lastPb.redirectOutput(ProcessBuilder.Redirect.appendTo(outF));
                            } else {
                                lastPb.redirectOutput(outF);
                            }
                        } else {
                            lastPb.redirectOutput(ProcessBuilder.Redirect.INHERIT);
                        }

                        if (errFile != null) {
                            File errF = Paths.get(System.getProperty("user.dir")).resolve(errFile).toFile();
                            if (errAppend) {
                                lastPb.redirectError(ProcessBuilder.Redirect.appendTo(errF));
                            } else {
                                lastPb.redirectError(errF);
                            }
                        } else {
                            lastPb.redirectError(ProcessBuilder.Redirect.INHERIT);
                        }

                        if (builders.size() == 1) {
                            Process p = builders.get(0).start();
                            if (inBackground) {
                                int nextJobId = 1;
                                if (!jobsList.isEmpty()) {
                                    for (Job j : jobsList) {
                                        if (j.id >= nextJobId) {
                                            nextJobId = j.id + 1;
                                        }
                                    }
                                }
                                System.out.println("[" + nextJobId + "] " + p.pid());
                                jobsList.add(new Job(nextJobId, p, input));
                            } else {
                                p.waitFor();
                            }
                        } else {
                            List<Process> processes = ProcessBuilder.startPipeline(builders);
                            Process lastProcess = processes.get(processes.size() - 1);
                            if (inBackground) {
                                int nextJobId = 1;
                                if (!jobsList.isEmpty()) {
                                    for (Job j : jobsList) {
                                        if (j.id >= nextJobId) {
                                            nextJobId = j.id + 1;
                                        }
                                    }
                                }
                                System.out.println("[" + nextJobId + "] " + lastProcess.pid());
                                jobsList.add(new Job(nextJobId, lastProcess, input));
                            } else {
                                for (Process p : processes) {
                                    p.waitFor();
                                }
                            }
                        }
                    } else {
                        // Mixed pipeline with builtins
                        File tempIn = null;
                        Process lastProcess = null;

                        for (int i = 0; i < pipelineArgs.size(); i++) {
                            List<String> cmdArgs = pipelineArgs.get(i);
                            boolean isLast = (i == pipelineArgs.size() - 1);

                            File tempOut = null;
                            if (!isLast) {
                                tempOut = File.createTempFile("pipe", ".tmp");
                            }

                            String currentOutFile = isLast ? outFile : tempOut.getAbsolutePath();
                            boolean currentOutAppend = isLast ? outAppend : false;

                            if (isBuiltin(cmdArgs.get(0))) {
                                runBuiltin(cmdArgs, currentOutFile, currentOutAppend, errFile, errAppend, pathEnv, input);
                            } else {
                                ProcessBuilder pb = new ProcessBuilder(cmdArgs);
                                pb.directory(new File(System.getProperty("user.dir")));

                                if (tempIn != null) {
                                    pb.redirectInput(tempIn);
                                } else {
                                    pb.redirectInput(ProcessBuilder.Redirect.INHERIT);
                                }

                                if (!isLast) {
                                    pb.redirectOutput(tempOut);
                                } else {
                                    if (outFile != null) {
                                        File outF = Paths.get(System.getProperty("user.dir")).resolve(outFile).toFile();
                                        if (outAppend) {
                                            pb.redirectOutput(ProcessBuilder.Redirect.appendTo(outF));
                                        } else {
                                            pb.redirectOutput(outF);
                                        }
                                    } else {
                                        pb.redirectOutput(ProcessBuilder.Redirect.INHERIT);
                                    }
                                }

                                if (errFile != null) {
                                    File errF = Paths.get(System.getProperty("user.dir")).resolve(errFile).toFile();
                                    if (errAppend) {
                                        pb.redirectError(ProcessBuilder.Redirect.appendTo(errF));
                                    } else {
                                        pb.redirectError(errF);
                                    }
                                } else {
                                    pb.redirectError(ProcessBuilder.Redirect.INHERIT);
                                }

                                lastProcess = pb.start();
                                lastProcess.waitFor();
                            }

                            if (tempIn != null) tempIn.delete();
                            tempIn = tempOut;
                        }

                        if (inBackground && lastProcess != null) {
                            int nextJobId = 1;
                            if (!jobsList.isEmpty()) {
                                for (Job j : jobsList) {
                                    if (j.id >= nextJobId) {
                                        nextJobId = j.id + 1;
                                    }
                                }
                            }
                            System.out.println("[" + nextJobId + "] " + lastProcess.pid());
                            jobsList.add(new Job(nextJobId, lastProcess, input));
                        }
                    }
                }
            }
        }

    private static List<Job> jobsList = new ArrayList<>();

    static class Job {
        int id;
        Process p;
        String cmd;

        public Job(int id, Process p, String cmd) {
            this.id = id;
            this.p = p;
            this.cmd = cmd;
        }
    }

    private static boolean isBuiltin(String cmd) {
        return cmd.equals("exit") || cmd.equals("echo") || cmd.equals("pwd") || 
               cmd.equals("cd") || cmd.equals("jobs") || cmd.equals("type");
    }

    private static void runBuiltin(List<String> parsedArgs, String outFile, boolean outAppend, String errFile, boolean errAppend, String pathEnv, String input) throws Exception {
        String cmd = parsedArgs.get(0);
        if (cmd.equals("exit")) {
            int code = parsedArgs.size() > 1 ? Integer.parseInt(parsedArgs.get(1)) : 0;
            System.exit(code);
        } else if (cmd.equals("echo")) {
            String out = String.join(" ", parsedArgs.subList(1, parsedArgs.size()));
            printOut(out, outFile, outAppend);
        } else if (cmd.equals("pwd")) {
            printOut(System.getProperty("user.dir"), outFile, outAppend);
        } else if (cmd.equals("cd")) {
            String pathStr = parsedArgs.size() > 1 ? parsedArgs.get(1) : "";
            if (pathStr.startsWith("~")) {
                pathStr = pathStr.replaceFirst("^~", System.getenv("HOME"));
            }
            Path path = Paths.get(System.getProperty("user.dir")).resolve(pathStr).normalize();
            if (Files.isDirectory(path)) {
                System.setProperty("user.dir", path.toString());
            } else {
                printErr("cd: " + pathStr + ": No such file or directory", errFile, errAppend);
            }
        } else if (cmd.equals("jobs")) {
            reapJobs(true, outFile, outAppend);
        } else if (cmd.equals("type")) {
            String typeCmd = parsedArgs.size() > 1 ? parsedArgs.get(1) : "";
            if (isBuiltin(typeCmd)) {
                printOut(typeCmd + " is a shell builtin", outFile, outAppend);
            } else {
                String foundPath = getPath(typeCmd, pathEnv);
                if (foundPath != null) {
                    printOut(typeCmd + " is " + foundPath, outFile, outAppend);
                } else {
                    printErr(typeCmd + ": not found", errFile, errAppend);
                }
            }
        }
    }

    private static void printOut(String text, String outFile, boolean append) throws Exception {
        if (outFile != null) {
            Path outPath = Paths.get(System.getProperty("user.dir")).resolve(outFile);
            if (append) {
                Files.writeString(outPath, text + "\n", java.nio.file.StandardOpenOption.CREATE, java.nio.file.StandardOpenOption.APPEND);
            } else {
                Files.writeString(outPath, text + "\n", java.nio.file.StandardOpenOption.CREATE, java.nio.file.StandardOpenOption.TRUNCATE_EXISTING);
            }
        } else {
            System.out.println(text);
        }
    }

    private static void printOut(String text, String outFile) throws Exception {
        printOut(text, outFile, false);
    }

    private static void printErr(String text, String errFile, boolean append) throws Exception {
        if (errFile != null) {
            Path errPath = Paths.get(System.getProperty("user.dir")).resolve(errFile);
            if (append) {
                Files.writeString(errPath, text + "\n", java.nio.file.StandardOpenOption.CREATE, java.nio.file.StandardOpenOption.APPEND);
            } else {
                Files.writeString(errPath, text + "\n", java.nio.file.StandardOpenOption.CREATE, java.nio.file.StandardOpenOption.TRUNCATE_EXISTING);
            }
        } else {
            System.err.println(text);
        }
    }

    private static void printErr(String text, String errFile) throws Exception {
        printErr(text, errFile, false);
    }

    private static void reapJobs(boolean printAll, String outFile) throws Exception {
        reapJobs(printAll, outFile, false);
    }

    private static void reapJobs(boolean printAll, String outFile, boolean append) throws Exception {
        int size = jobsList.size();
        List<Job> toRemove = new ArrayList<>();
        for (int j = 0; j < size; j++) {
            Job job = jobsList.get(j);
            char marker = ' ';
            if (j == size - 1) {
                marker = '+';
            } else if (j == size - 2) {
                marker = '-';
            }
            boolean alive = job.p.isAlive();
            String status = alive ? "Running" : "Done";
            String displayCmd = job.cmd;
            if (!alive) {
                displayCmd = displayCmd.replaceAll("\\s*&\\s*$", "");
            }
            if (!alive || printAll) {
                String statusFormatted = String.format("%-24s", status);
                printOut("[" + job.id + "]" + marker + "  " + statusFormatted + displayCmd, outFile, append);
            }
            if (!alive) {
                toRemove.add(job);
            }
        }
        jobsList.removeAll(toRemove);
    }

    private static List<String> parseInput(String input) {
        List<String> args = new ArrayList<>();
        StringBuilder currentArg = new StringBuilder();
        boolean inSingleQuote = false;
        boolean inDoubleQuote = false;
        boolean hasChars = false;

        for (int i = 0; i < input.length(); i++) {
            char c = input.charAt(i);

            if (c == '\\') {
                if (inSingleQuote) {
                    currentArg.append(c);
                    hasChars = true;
                } else if (inDoubleQuote) {
                    if (i + 1 < input.length()) {
                        char nextChar = input.charAt(i + 1);
                        if (nextChar == '"' || nextChar == '\\' || nextChar == '$' || nextChar == '`' || nextChar == '\n') {
                            currentArg.append(nextChar);
                            hasChars = true;
                            i++;
                        } else {
                            currentArg.append(c);
                            hasChars = true;
                        }
                    } else {
                        currentArg.append(c);
                        hasChars = true;
                    }
                } else {
                    if (i + 1 < input.length()) {
                        currentArg.append(input.charAt(i + 1));
                        hasChars = true;
                        i++;
                    } else {
                        currentArg.append(c);
                        hasChars = true;
                    }
                }
            } else if (c == '\'' && !inDoubleQuote) {
                inSingleQuote = !inSingleQuote;
                hasChars = true;
            } else if (c == '"' && !inSingleQuote) {
                inDoubleQuote = !inDoubleQuote;
                hasChars = true;
            } else if (c == ' ' && !inSingleQuote && !inDoubleQuote) {
                if (hasChars) {
                    args.add(currentArg.toString());
                    currentArg.setLength(0);
                    hasChars = false;
                }
            } else {
                currentArg.append(c);
                hasChars = true;
            }
        }
        if (hasChars) {
            args.add(currentArg.toString());
        }
        return args;
    }

    private static String getPath(String cmd, String pathEnv) {
        if (pathEnv == null) return null;
        for (String dir : pathEnv.split(File.pathSeparator)) {
            Path path = Paths.get(dir, cmd);
            if (Files.exists(path) && Files.isExecutable(path)) {
                return path.toAbsolutePath().toString();
            }
        }
        return null;
    }
}
