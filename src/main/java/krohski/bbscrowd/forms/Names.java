package krohski.bbscrowd.forms;

import java.util.function.UnaryOperator;

/** What things are called in the language of the game, which only the client knows. */
public class Names
{
    public static UnaryOperator<String> lookup;

    public static String get(String key, String otherwise)
    {
        String name = lookup == null ? null : lookup.apply(key);

        return name == null || name.isEmpty() || name.endsWith(key) ? otherwise : name;
    }

    /** @param preset the preset a form was made from; empty when it wasn't */
    public static String getPreset(String preset, String otherwise)
    {
        return preset.isEmpty() ? otherwise : get("preset." + preset, otherwise);
    }
}
