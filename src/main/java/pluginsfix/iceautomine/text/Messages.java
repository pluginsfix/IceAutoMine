package pluginsfix.iceautomine.text;

import org.bukkit.Bukkit;
import org.bukkit.Sound;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class Messages {

    private static final String MESSAGE_PREFIX = "[message] ";
    private static final String SOUND_PREFIX = "[sound] ";

    private final JavaPlugin plugin;
    private final File file;
    private YamlConfiguration yaml;

    public Messages(JavaPlugin plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "messages.yml");
        reload();
    }

    public void reload() {
        if (!file.exists()) {
            plugin.saveResource("messages.yml", false);
        }
        this.yaml = YamlConfiguration.loadConfiguration(file);
    }

    public void send(CommandSender sender, String key) {
        send(sender, key, Map.of());
    }

    public void send(CommandSender sender, String key, Map<String, String> placeholders) {
        if (sender == null || yaml == null || key == null || key.isEmpty()) {
            return;
        }
        for (String line : resolveLines(key)) {
            dispatchAction(sender, applyPlaceholders(line, placeholders));
        }
    }

    public void broadcast(String key, Map<String, String> placeholders) {
        if (yaml == null || key == null || key.isEmpty()) {
            return;
        }
        for (String line : resolveLines(key)) {
            String formatted = applyPlaceholders(line, placeholders);
            if (formatted.startsWith(MESSAGE_PREFIX)) {
                Bukkit.broadcast(LegacyTextParser.parse(formatted.substring(MESSAGE_PREFIX.length())));
            }
        }
    }

    public String getRaw(String key) {
        if (yaml == null || key == null || key.isEmpty()) {
            return "";
        }
        String value = yaml.getString("messages." + key);
        return value == null ? "" : value;
    }

    private List<String> resolveLines(String key) {
        String path = "messages." + key;
        List<String> lines = yaml.getStringList(path);
        if (lines.isEmpty()) {
            String single = yaml.getString(path);
            if (single != null && !single.isEmpty()) {
                return List.of(single);
            }
        }
        return lines;
    }

    private void dispatchAction(CommandSender sender, String action) {
        if (action == null || action.isEmpty()) {
            return;
        }
        if (action.startsWith(MESSAGE_PREFIX)) {
            sender.sendMessage(LegacyTextParser.parse(action.substring(MESSAGE_PREFIX.length())));
            return;
        }
        if (action.startsWith(SOUND_PREFIX)) {
            if (!(sender instanceof Player player)) {
                return;
            }
            String[] parts = action.substring(SOUND_PREFIX.length()).trim().split("\\s+");
            if (parts.length == 0 || parts[0].isEmpty()) {
                return;
            }
            try {
                Sound sound = Sound.valueOf(parts[0].toUpperCase(Locale.ROOT));
                float volume = parts.length > 1 ? Float.parseFloat(parts[1]) : 1.0f;
                float pitch = parts.length > 2 ? Float.parseFloat(parts[2]) : 1.0f;
                player.playSound(player.getLocation(), sound, volume, pitch);
            } catch (IllegalArgumentException ignored) {
            }
            return;
        }
        sender.sendMessage(LegacyTextParser.parse(action));
    }

    private static String applyPlaceholders(String input, Map<String, String> placeholders) {
        if (input == null || input.isEmpty() || placeholders == null || placeholders.isEmpty()) {
            return input;
        }
        String result = input;
        for (Map.Entry<String, String> entry : placeholders.entrySet()) {
            String replacement = entry.getValue() == null ? "" : entry.getValue();
            result = result.replace("{" + entry.getKey() + "}", replacement);
        }
        return result;
    }
}
