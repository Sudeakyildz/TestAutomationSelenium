package io.gitsec.automation.config;

import java.nio.file.Path;
import java.util.Optional;

public final class MissingEnvironmentException extends IllegalStateException {
    public MissingEnvironmentException(String key, Optional<Path> source) {
        super("Required environment key is missing: " + key
            + ". Loaded file: " + source.map(Path::toString).orElse("none")
            + ". Secret values are intentionally not logged.");
    }
}

