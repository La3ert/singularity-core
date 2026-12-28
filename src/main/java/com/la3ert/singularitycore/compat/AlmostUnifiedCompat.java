package com.la3ert.singularitycore.compat;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.la3ert.singularitycore.Config;
import com.la3ert.singularitycore.SingularityCore;

import net.neoforged.fml.ModList;
import net.neoforged.fml.loading.FMLPaths;

/**
 * Ensures Almost Unified defaults prioritize singularitycore -> ad_astra -> mekanism
 * (with minecraft kept first for vanilla ingots/nuggets/blocks) when Almost Unified is loaded.
 * Respects existing manual configs once singularitycore is already present in mod_priorities.
 */
public final class AlmostUnifiedCompat {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
    private static final List<String> PREFERRED_PRIORITIES = List.of(
            "minecraft",
            "singularitycore",
            "ad_astra",
            "mekanism"
    );
    private static final List<String> SPACE_MATERIALS = List.of("calorite", "desh", "ostrum");
    private static final List<String> DEFAULT_STONE_VARIANTS = List.of(
            "stone", "andesite", "deepslate", "diorite", "granite", "netherrack", "end_stone"
    );
    private static final List<String> DEFAULT_TAGS = List.of(
            "c:dusts/{material}",
            "c:gears/{material}",
            "c:gems/{material}",
            "c:ingots/{material}",
            "c:nuggets/{material}",
            "c:ores/{material}",
            "c:plates/{material}",
            "c:raw_materials/{material}",
            "c:rods/{material}",
            "c:storage_blocks/raw_{material}",
            "c:storage_blocks/{material}",
            "c:wires/{material}"
    );

    private AlmostUnifiedCompat() {}

    public static void ensureDefaultPriorities() {
        if (!ModList.get().isLoaded("almostunified") || !Config.CONFIGURE_ALMOST_UNIFIED_PRIORITIES.getAsBoolean()) {
            return;
        }
        try {
            Path auDir = FMLPaths.CONFIGDIR.get().resolve("almostunified");
            updateMaterialsConfig(auDir.resolve("unification").resolve("materials.json"));
            updatePlaceholdersConfig(auDir.resolve("placeholders.json"));
        } catch (Exception e) {
            SingularityCore.LOGGER.warn("Failed to apply Almost Unified default priorities", e);
        }
    }

    private static void updateMaterialsConfig(Path materialsPath) throws Exception {
        if (!Files.exists(materialsPath)) {
            Files.createDirectories(materialsPath.getParent());
            JsonObject root = createDefaultMaterialsConfig();
            Files.writeString(materialsPath, GSON.toJson(root) + "\n", StandardCharsets.UTF_8);
            SingularityCore.LOGGER.info(
                    "Created Almost Unified materials.json with priorities {}",
                    root.getAsJsonArray("mod_priorities")
            );
            return;
        }

        JsonElement parsed = JsonParser.parseString(Files.readString(materialsPath, StandardCharsets.UTF_8));
        if (!parsed.isJsonObject()) {
            return;
        }
        JsonObject root = parsed.getAsJsonObject();
        JsonArray existing = root.has("mod_priorities") && root.get("mod_priorities").isJsonArray()
                ? root.getAsJsonArray("mod_priorities")
                : new JsonArray();

        for (JsonElement el : existing) {
            if (el.isJsonPrimitive() && SingularityCore.MOD_ID.equals(el.getAsString())) {
                // Respect manual configuration once singularitycore is already listed.
                return;
            }
        }

        Set<String> merged = new LinkedHashSet<>(PREFERRED_PRIORITIES);
        for (JsonElement el : existing) {
            if (el.isJsonPrimitive()) {
                merged.add(el.getAsString());
            }
        }
        JsonArray updated = new JsonArray();
        for (String modId : merged) {
            updated.add(modId);
        }
        root.add("mod_priorities", updated);
        Files.writeString(materialsPath, GSON.toJson(root) + "\n", StandardCharsets.UTF_8);
        SingularityCore.LOGGER.info("Updated Almost Unified mod_priorities to {}", updated);
    }

    private static void updatePlaceholdersConfig(Path placeholdersPath) throws Exception {
        if (!Files.exists(placeholdersPath)) {
            return;
        }
        JsonElement parsed = JsonParser.parseString(Files.readString(placeholdersPath, StandardCharsets.UTF_8));
        if (!parsed.isJsonObject()) {
            return;
        }
        JsonObject root = parsed.getAsJsonObject();
        if (!root.has("material") || !root.get("material").isJsonArray()) {
            return;
        }
        JsonArray existing = root.getAsJsonArray("material");
        TreeSet<String> materials = new TreeSet<>();
        for (JsonElement el : existing) {
            if (el.isJsonPrimitive()) {
                materials.add(el.getAsString());
            }
        }
        boolean changed = false;
        for (String spaceMat : SPACE_MATERIALS) {
            if (materials.add(spaceMat)) {
                changed = true;
            }
        }
        if (!changed) {
            return;
        }
        JsonArray updated = new JsonArray();
        for (String mat : materials) {
            updated.add(mat);
        }
        root.add("material", updated);
        Files.writeString(placeholdersPath, GSON.toJson(root) + "\n", StandardCharsets.UTF_8);
        SingularityCore.LOGGER.info("Added Ad Astra materials to Almost Unified placeholders.json");
    }

    private static JsonObject createDefaultMaterialsConfig() {
        JsonObject root = new JsonObject();
        JsonArray priorities = new JsonArray();
        for (String modId : PREFERRED_PRIORITIES) {
            priorities.add(modId);
        }
        priorities.add("kubejs");
        root.add("mod_priorities", priorities);
        root.add("priority_overrides", new JsonObject());

        JsonArray stones = new JsonArray();
        for (String s : DEFAULT_STONE_VARIANTS) {
            stones.add(s);
        }
        root.add("stone_variants", stones);

        JsonArray tags = new JsonArray();
        for (String t : DEFAULT_TAGS) {
            tags.add(t);
        }
        root.add("tags", tags);

        root.add("ignored_tags", new JsonArray());
        root.add("ignored_items", new JsonArray());

        JsonArray ignoredTypes = new JsonArray();
        ignoredTypes.add("cucumber:shaped_tag");
        root.add("ignored_recipe_types", ignoredTypes);

        root.add("ignored_recipe_ids", new JsonArray());
        root.addProperty("recipe_viewer_hiding", true);
        root.addProperty("loot_unification", false);
        root.add("ignored_loot_tables", new JsonArray());
        return root;
    }
}
