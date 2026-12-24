package gtnhqol.radialmenu.config;

import java.io.IOException;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

import gtnhqol.radialmenu.RadialMenu;

/**
 * The five settings classes as one file, {@code config/RadialMenu/general.cfg}, in the layout Forge 1.7.10 wrote, so
 * that a file brought over from GT New Horizons is read as it is.
 */
public final class ConfigFile {

    private static final Class<?>[] CLASSES = { RadialMenuConfig.class, WheelConfig.class, ColorConfig.class,
        AccentConfig.class, AnimationConfig.class };

    /** One setting. Values cross this class as the strings the file holds. */
    public static final class Setting {

        private final Field field;
        public final String name;
        public final String comment;

        private Setting(Field field) {
            this.field = field;
            this.name = field.getName();
            Config.Comment note = field.getAnnotation(Config.Comment.class);
            this.comment = note == null ? "" : note.value();
        }

        public Class<?> type() {
            return field.getType();
        }

        public String get() {
            try {
                Object value = field.get(null);
                return value instanceof Enum<?> entry ? entry.name() : String.valueOf(value);
            } catch (IllegalAccessException e) {
                throw new IllegalStateException(e);
            }
        }

        public String defaultValue() {
            if (type() == boolean.class) return String.valueOf(field.getAnnotation(Config.DefaultBoolean.class).value());
            if (type() == int.class) return String.valueOf(field.getAnnotation(Config.DefaultInt.class).value());
            if (type() == float.class) return String.valueOf(field.getAnnotation(Config.DefaultFloat.class).value());
            if (type().isEnum()) return field.getAnnotation(Config.DefaultEnum.class).value();
            return field.getAnnotation(Config.DefaultString.class).value();
        }

        /** The smallest and largest value a number accepts, or null for anything else. */
        public String[] range() {
            Config.RangeInt ints = field.getAnnotation(Config.RangeInt.class);
            if (ints != null) return new String[] { String.valueOf(ints.min()), String.valueOf(ints.max()) };
            Config.RangeFloat floats = field.getAnnotation(Config.RangeFloat.class);
            if (floats != null) return new String[] { String.valueOf(floats.min()), String.valueOf(floats.max()) };
            return null;
        }

        /** The "[range: ...]" or "[default: ...]" that follows the comment. */
        public String note() {
            String[] range = range();
            return range == null ? "[default: " + defaultValue() + "]"
                : "[range: " + range[0] + " ~ " + range[1] + ", default: " + defaultValue() + "]";
        }

        /** The names an enum setting can take, or null. */
        public String[] choices() {
            if (!type().isEnum()) return null;
            Object[] entries = type().getEnumConstants();
            String[] names = new String[entries.length];
            for (int i = 0; i < entries.length; i++) names[i] = ((Enum<?>) entries[i]).name();
            return names;
        }

        /** Whether this text is a value the setting accepts as it stands. */
        public boolean accepts(String text) {
            return parse(text) != null;
        }

        private Object parse(String text) {
            String value = text.trim();
            try {
                if (type() == boolean.class) {
                    if (value.equalsIgnoreCase("true")) return Boolean.TRUE;
                    return value.equalsIgnoreCase("false") ? Boolean.FALSE : null;
                }
                if (type() == int.class) {
                    int number = Integer.parseInt(value);
                    Config.RangeInt range = field.getAnnotation(Config.RangeInt.class);
                    return range != null && (number < range.min() || number > range.max()) ? null : number;
                }
                if (type() == float.class) {
                    float number = Float.parseFloat(value);
                    Config.RangeFloat range = field.getAnnotation(Config.RangeFloat.class);
                    // Written this way round so that NaN is refused too.
                    return range == null || number >= range.min() && number <= range.max() ? number : null;
                }
                if (type().isEnum()) {
                    for (Object entry : type().getEnumConstants()) {
                        if (((Enum<?>) entry).name().equalsIgnoreCase(value)) return entry;
                    }
                    return null;
                }
                return text;
            } catch (NumberFormatException e) {
                return null;
            }
        }

        /** A number outside the range, moved to the nearest end of it, as Forge does; null for anything else. */
        private Object clamped(String text) {
            try {
                if (type() == int.class) {
                    Config.RangeInt range = field.getAnnotation(Config.RangeInt.class);
                    if (range == null) return null;
                    return Math.max(range.min(), Math.min(range.max(), Integer.parseInt(text.trim())));
                }
                if (type() == float.class) {
                    Config.RangeFloat range = field.getAnnotation(Config.RangeFloat.class);
                    float number = Float.parseFloat(text.trim());
                    if (range == null || Float.isNaN(number)) return null;
                    return Math.max(range.min(), Math.min(range.max(), number));
                }
            } catch (NumberFormatException e) {
                // Not a number: the default.
            }
            return null;
        }

        /** Takes the text if it is valid, the nearest bound for a number out of range, and else the default. */
        public void set(String text) {
            Object value = parse(text);
            if (value == null) value = clamped(text);
            if (value == null) value = parse(defaultValue());
            try {
                field.set(null, value);
            } catch (IllegalAccessException e) {
                throw new IllegalStateException(e);
            }
        }

        private char letter() {
            if (type() == boolean.class) return 'B';
            if (type() == int.class) return 'I';
            return type() == float.class ? 'D' : 'S';
        }
    }

    /** One category of the file, which the settings screen shows as one button. */
    public static final class Category {

        public final String name;
        public final String langKey;
        public final List<Setting> settings = new ArrayList<>();

        private Category(Class<?> owner) {
            name = owner.getAnnotation(Config.class).category();
            langKey = "radialmenu.config." + name;
            Field[] fields = owner.getDeclaredFields();
            Arrays.sort(fields, Comparator.comparingInt(field -> {
                Config.Order order = field.getAnnotation(Config.Order.class);
                return order == null ? Integer.MAX_VALUE : order.value();
            }));
            for (Field field : fields) {
                if (Modifier.isStatic(field.getModifiers()) && field.isAnnotationPresent(Config.Order.class)) {
                    settings.add(new Setting(field));
                }
            }
        }
    }

    public static final List<Category> CATEGORIES = new ArrayList<>();

    static {
        for (Class<?> owner : CLASSES) {
            Category category = new Category(owner);
            CATEGORIES.add(category);
            for (Setting setting : category.settings) setting.set(setting.defaultValue());
        }
    }

    private static Path file;

    private ConfigFile() {}

    /** Reads the file under the game folder, writing it out in full if it is missing or short of settings. */
    public static void load(Path gameDirectory) {
        file = gameDirectory.resolve("config").resolve("RadialMenu").resolve("general.cfg");
        if (Files.isRegularFile(file)) {
            try {
                read(Files.readAllLines(file, StandardCharsets.UTF_8));
            } catch (IOException e) {
                // Left alone: writing now would replace the player's settings with the defaults.
                RadialMenu.LOGGER.error("Failed to read {}", file, e);
                return;
            }
        }
        save();
    }

    static void read(List<String> lines) {
        Category category = null;
        for (String raw : lines) {
            String line = raw.trim();
            if (line.isEmpty() || line.startsWith("#")) continue;
            if (line.endsWith("{")) {
                String name = unquote(line.substring(0, line.length() - 1).trim());
                category = null;
                for (Category candidate : CATEGORIES) {
                    if (candidate.name.equalsIgnoreCase(name)) category = candidate;
                }
            } else if (line.equals("}")) {
                category = null;
            } else if (category != null && line.length() > 2 && line.charAt(1) == ':') {
                int equals = line.indexOf('=');
                if (equals < 0) continue;
                String name = unquote(line.substring(2, equals).trim());
                for (Setting setting : category.settings) {
                    if (setting.name.equalsIgnoreCase(name)) setting.set(line.substring(equals + 1));
                }
            }
        }
    }

    private static String unquote(String name) {
        return name.length() > 1 && name.startsWith("\"") && name.endsWith("\"")
            ? name.substring(1, name.length() - 1) : name;
    }

    static List<String> write() {
        List<String> lines = new ArrayList<>();
        lines.add("# Configuration file");
        lines.add("");
        for (Category category : CATEGORIES) {
            lines.add(category.name + " {");
            for (Setting setting : category.settings) {
                lines.add("    # " + setting.comment.replace('\n', ' ') + " " + setting.note());
                lines.add("    " + setting.letter() + ":" + setting.name + "=" + setting.get());
                lines.add("");
            }
            lines.add("}");
            lines.add("");
        }
        return lines;
    }

    public static void save() {
        if (file == null) return;
        try {
            Files.createDirectories(file.getParent());
            Path temporary = file.resolveSibling(file.getFileName() + ".tmp");
            Files.write(temporary, write(), StandardCharsets.UTF_8);
            Files.move(temporary, file, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            RadialMenu.LOGGER.error("Failed to write {}", file, e);
        }
    }
}
