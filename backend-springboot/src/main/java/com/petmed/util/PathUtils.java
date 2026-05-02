package com.petmed.util;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

public final class PathUtils {

    private PathUtils() {
    }

    public static Path projectDir() {
        return Paths.get("").toAbsolutePath().normalize();
    }

    public static Path baseDir() {
        Path dir = projectDir();
        for (int i = 0; i < 8 && dir != null; i++) {
            if (Files.exists(dir.resolve("scripts").resolve("yolo_bridge.py"))) {
                return dir;
            }
            Path nested = dir.resolve("backend-springboot");
            if (Files.exists(nested.resolve("scripts").resolve("yolo_bridge.py"))) {
                return nested.normalize();
            }
            Path nestedPet = dir.resolve("pet-med-system").resolve("backend-springboot");
            if (Files.exists(nestedPet.resolve("scripts").resolve("yolo_bridge.py"))) {
                return nestedPet.normalize();
            }
            dir = dir.getParent();
        }
        return projectDir();
    }

    public static Path resolvePath(String pathText) {
        if (pathText == null || pathText.isBlank()) {
            return null;
        }
        Path path = Paths.get(pathText).normalize();
        if (!path.isAbsolute()) {
            path = baseDir().resolve(path).normalize();
        }
        return path;
    }
}
