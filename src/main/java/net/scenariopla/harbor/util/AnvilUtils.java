package net.scenariopla.harbor.util;

import net.scenariopla.harbor.HarborReference;

import org.bukkit.Bukkit;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;

public final class AnvilUtils {
    public static final String WORLDS_DIRECTORY = "worlds";
    public static final String REGION_DIRECTORY = "region";
    public static final String LEVEL_FILE = "level.dat";

    public static final String NETHER_WORLD_SUFFIX = "_nether";
    public static final String END_WORLD_SUFFIX = "_the_end";


    private AnvilUtils() { }



    private static boolean copyDimension(File source,
                                         File target,
                                         String dimensionDir,
                                         String levelFileName) throws IOException {
        File dimensionSource = dimensionDir.isEmpty()
                ? source
                : new File(source, dimensionDir);

        File[] regions = new File(dimensionSource, REGION_DIRECTORY).listFiles();
        if (regions == null) {
            return false;
        }
        File regionTarget = dimensionDir.isEmpty()
                ? new File(target, REGION_DIRECTORY)
                : new File(new File(target, dimensionDir), REGION_DIRECTORY);
        if (!regionTarget.mkdirs() && !regionTarget.isDirectory()) {
            throw new IOException(regionTarget.getPath());
        }

        File sourceLevel = new File(source, levelFileName);
        File targetLevel = new File(target, levelFileName);

        Files.copy(sourceLevel.toPath(), targetLevel.toPath(), StandardCopyOption.REPLACE_EXISTING);
        for (File region : regions) {
            if (region.isFile()) {
                File destination = new File(regionTarget, region.getName());
                Files.copy(region.toPath(), destination.toPath(), StandardCopyOption.REPLACE_EXISTING);
            }
        }
        return true;
    }

    public static void copyWorld(File source, String worldName, HarborReference strings) throws IOException {
        File container = Bukkit.getWorldContainer();
        String levelFileName = LEVEL_FILE;
        if (!copyDimension(source, new File(container, worldName), "", levelFileName)) {
            throw new IOException(strings.format("messages.error",
                    "details",
                    "The world is missing region data: " + source.getPath()));
        }
        copyDimension(source, new File(container, worldName + NETHER_WORLD_SUFFIX),
                "DIM-1", levelFileName);
        copyDimension(source, new File(container, worldName + END_WORLD_SUFFIX),
                "DIM1", levelFileName);
    }


    public static boolean deleteRecursively(File file) {
        if (file == null || !file.exists()) {
            return true;
        }
        File[] children = file.listFiles();
        if (children != null) {
            for (File child : children) {
                deleteRecursively(child);
            }
        }
        return file.delete();
    }

    public static void deleteWorldCopies(String worldName) {
        File container = Bukkit.getWorldContainer();
        deleteRecursively(new File(container, worldName));
        deleteRecursively(new File(container, worldName + NETHER_WORLD_SUFFIX));
        deleteRecursively(new File(container, worldName + END_WORLD_SUFFIX));
    }
}
