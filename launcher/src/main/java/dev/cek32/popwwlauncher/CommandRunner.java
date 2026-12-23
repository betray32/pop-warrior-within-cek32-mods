package dev.cek32.popwwlauncher;

import java.io.IOException;
import java.nio.charset.Charset;
import java.util.List;

/** Port for running external commands, so registry logic can be tested without Windows. */
@FunctionalInterface
public interface CommandRunner {

    record Result(int exitCode, String output) {}

    Result run(List<String> command) throws IOException;

    static CommandRunner system() {
        return command -> {
            Process process = new ProcessBuilder(command).redirectErrorStream(true).start();
            String output = new String(process.getInputStream().readAllBytes(), Charset.defaultCharset());
            try {
                return new Result(process.waitFor(), output);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new IOException("Interrupted while running " + command.get(0), e);
            }
        };
    }
}
