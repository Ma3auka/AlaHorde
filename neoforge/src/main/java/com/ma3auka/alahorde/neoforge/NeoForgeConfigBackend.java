package com.ma3auka.alahorde.neoforge;

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.ma3auka.alahorde.AlaHorde;
import com.ma3auka.alahorde.core.ConfigOption;
import com.ma3auka.alahorde.core.HordeConfig;
import com.ma3auka.alahorde.core.HordeSettings;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * Config storage for NeoForge, built from {@link ConfigOption} rather than written out by hand.
 *
 * <p>The spec is generated from the shared option list, so the TOML file keeps its existing name,
 * sections and keys — an upgrading player's {@code alahorde-server.toml} is read as before — and the
 * in-game Mods screen keeps its Settings button, because NeoForge builds that screen from this
 * spec. Adding an option to the shared list is enough; nothing here needs editing.
 */
public final class NeoForgeConfigBackend implements HordeConfig.Backend {

    private static final Map<ConfigOption, ModConfigSpec.ConfigValue<?>> VALUES = new LinkedHashMap<>();
    public static final ModConfigSpec SPEC = build();

    private static ModConfigSpec build() {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
        String openSection = null;
        for (ConfigOption option : ConfigOption.ALL) {
            if (!option.section.equals(openSection)) {
                if (openSection != null) builder.pop();
                builder.push(option.section);
                openSection = option.section;
            }
            builder.comment(option.comment);
            // Unboxed on purpose. Passing a Boolean/Integer picks the generic overload, which hands
            // back a plain ConfigValue instead of the typed one — and that only shows up at
            // runtime, as a ClassCastException while the server is starting.
            ModConfigSpec.ConfigValue<?> value = switch (option.kind) {
                case BOOL -> builder.define(option.key, ((Boolean) option.defaultValue).booleanValue());
                case INT -> builder.defineInRange(option.key, ((Integer) option.defaultValue).intValue(),
                        (int) option.min, (int) option.max);
                case DOUBLE -> builder.defineInRange(option.key, ((Double) option.defaultValue).doubleValue(),
                        option.min, option.max);
                case STRING_LIST -> builder.defineListAllowEmpty(option.key, option.defaultList(),
                        () -> option.listExample, entry -> entry instanceof String);
            };
            VALUES.put(option, value);
        }
        if (openSection != null) builder.pop();
        return builder.build();
    }

    @Override
    public HordeSettings load() {
        if (!SPEC.isLoaded()) return HordeSettings.defaults();
        // Read by the shape of the stored value rather than by casting to a specific config-value
        // class: which class the builder returns depends on overload resolution, and a mismatch
        // there is otherwise a crash at server start instead of a compile error.
        return ConfigOption.read(new ConfigOption.Source() {
            @Override
            public boolean bool(ConfigOption option) {
                Object raw = value(option);
                return raw instanceof Boolean flag ? flag : (Boolean) option.defaultValue;
            }

            @Override
            public int integer(ConfigOption option) {
                Object raw = value(option);
                return raw instanceof Number number ? number.intValue() : (Integer) option.defaultValue;
            }

            @Override
            public double number(ConfigOption option) {
                Object raw = value(option);
                return raw instanceof Number number ? number.doubleValue() : (Double) option.defaultValue;
            }

            @Override
            public Set<String> strings(ConfigOption option) {
                Object raw = value(option);
                Set<String> out = new LinkedHashSet<>();
                if (raw instanceof List<?> list) {
                    for (Object entry : list) out.add(String.valueOf(entry));
                }
                return out;
            }

            private Object value(ConfigOption option) {
                ModConfigSpec.ConfigValue<?> config = VALUES.get(option);
                return config == null ? null : config.get();
            }
        });
    }

    @Override
    @SuppressWarnings("unchecked")
    public void set(ConfigOption option, Object value) {
        ModConfigSpec.ConfigValue<Object> config = (ModConfigSpec.ConfigValue<Object>) VALUES.get(option);
        if (config == null) return;
        config.set(value);
    }

    /**
     * Writes the file. Without this an in-game {@code /alahorde toggle} only lived until the world
     * reloaded, and the operator had to run the command again after every restart.
     */
    @Override
    public void save() {
        try {
            if (SPEC.isLoaded()) SPEC.save();
        } catch (Throwable t) {
            AlaHorde.LOGGER.warn("Ala Horde: could not write the config file: {}", t.toString());
        }
    }
}
