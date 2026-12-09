package net.scenariopla.harbor;

import org.bukkit.command.defaults.SeedCommand;
import org.bukkit.command.defaults.TimeCommand;
import org.bukkit.command.defaults.VanillaCommand;
import org.bukkit.command.defaults.WeatherCommand;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.DateTimeException;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.regex.Pattern;
import com.google.common.collect.ImmutableList;

import static net.scenariopla.harbor.inventory.CustomInventoryFactory.SLOTS_CHEST_DOUBLE;

public final class HarborReference {
    //public static final String NAME = "Harbor";
    //public static final String VERSION = "0.0.1";

    // "123" / "123:1" (damage id for 1.5.2)
    public static final Pattern WORLD_SELECTOR_ID_PATTERN = Pattern.compile("^(\\d+)(?::(\\d+))?$");

    public static final String LAST_WORLD_KEY = "last-world";
    public static final String CONFIG_FILE = "config.yml";

    public static final String TEMPORARY_WORLD_PREFIX = ".HARBOR-TMP_";

    public static final int MAX_WORLDS_COUNT = SLOTS_CHEST_DOUBLE; // TODO: add pagination?

    public static final long UNLOAD_TIMER_TICKS = 40; // 2s
    public static final long PORTAL_COOLDOWN_MILLISECONDS = 3500;

    public static final List<Class<? extends VanillaCommand>> NO_OP_COMMANDS = ImmutableList.of(
            SeedCommand.class,
            TimeCommand.class,
            WeatherCommand.class
    );


    private final YamlConfiguration values;
    private final ZoneId zone;
    private final DateTimeFormatter dateTimeFormatter;

    private HarborReference(YamlConfiguration values) {
        this.values = values;
        try {
            this.zone = ZoneId.of(values.getString("date-time.timezone", "UTC"));
            this.dateTimeFormatter = DateTimeFormatter.ofPattern(
                    values.getString("date-time.date-format", "yyyy/MM/dd HH:mm:ss O"));
        } catch (DateTimeException | IllegalArgumentException exception) {
            throw new IllegalStateException("Invalid date/time settings in " + CONFIG_FILE + ": "
                    + exception.getMessage(), exception);
        }
    }



    public static HarborReference load(JavaPlugin plugin) {
        File stringsFile = new File(plugin.getDataFolder(), CONFIG_FILE);
        if (!stringsFile.isFile()) {
            plugin.saveResource(CONFIG_FILE, false);
        }
        YamlConfiguration values = new YamlConfiguration();
        try {
            String contents = new String(Files.readAllBytes(stringsFile.toPath()), StandardCharsets.UTF_8);
            values.loadFromString(contents);
        } catch (IOException | InvalidConfigurationException exception) {
            throw new IllegalStateException("Unable to read " + CONFIG_FILE + ": "
                    + exception.getMessage(), exception);
        }
        return new HarborReference(values);
    }

    public void save(File file) throws IOException {
        Files.write(file.toPath(), values.saveToString().getBytes(StandardCharsets.UTF_8));
    }


    public String get(String key, String fallback) {
        return values.getString(key, fallback);
    }

    public String get(String key) {
        String value = values.getString(key);
        if (value == null) {
            throw new IllegalStateException("Missing key in " + CONFIG_FILE + ": " + key);
        }
        return value;
    }

    public int getInt(String key) {
        if (!values.contains(key)) {
            throw new IllegalStateException("Missing key in " + CONFIG_FILE + ": " + key);
        }
        return values.getInt(key);
    }


    public void set(String key, String value) {
        values.set(key, value);
    }


    public String format(String key, String... replacements) {
        String result = get(key);
        for (int i = 0; i + 1 < replacements.length; i += 2) {
            result = result.replace("{" + replacements[i] + "}", replacements[i + 1]);
        }
        return result;
    }

    public String formatTimestamp(long milliseconds) {
        return Instant.ofEpochMilli(milliseconds).atZone(zone).format(dateTimeFormatter);
    }

    public String formatTimeElapsed(long seconds) {
        String d = format("date-time.time-days", "days", String.valueOf(seconds / 86400));
        String h = format("date-time.time-hours", "hours", String.valueOf(seconds / 3600 % 24));
        String m = format("date-time.time-minutes", "minutes", String.valueOf(seconds / 60 % 60));
        String s = format("date-time.time-seconds", "seconds", String.valueOf(seconds % 60));
        return seconds >= 86400
                ? String.format("%s %s %s %s", d, h, m, s)
                : seconds >= 3600
                ? String.format("%s %s %s", h, m, s)
                : seconds >= 60
                ? String.format("%s %s", m, s)
                : s;
    }
}
