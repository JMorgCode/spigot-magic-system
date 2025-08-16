package com.magicsystem.spigot.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.magicsystem.spigot.MagicSystemPlugin;
import org.bukkit.configuration.file.FileConfiguration;

import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public class MagicSystemConfig {
    private final MagicSystemPlugin plugin;
    private final Path configPath;
    private final Gson gson;
    
    // Mana settings
    private int baseMana = 100;
    private int manaPerLevel = 10;
    private int manaRegenerationRate = 1;
    private int manaRegenerationInterval = 5;
    
    // Spell settings
    private boolean enableManaCosts = true;
    private boolean enableSpellCooldowns = true;
    
    public MagicSystemConfig(MagicSystemPlugin plugin) {
        this.plugin = plugin;
        this.configPath = plugin.getDataFolder().toPath().resolve("magicsystem.json");
        this.gson = new GsonBuilder().setPrettyPrinting().create();
    }
    
    public void load() {
        try {
            if (Files.exists(configPath)) {
                JsonObject json = JsonParser.parseReader(new FileReader(configPath.toFile())).getAsJsonObject();
                
                if (json.has("baseMana")) baseMana = json.get("baseMana").getAsInt();
                if (json.has("manaPerLevel")) manaPerLevel = json.get("manaPerLevel").getAsInt();
                if (json.has("manaRegenerationRate")) manaRegenerationRate = json.get("manaRegenerationRate").getAsInt();
                if (json.has("manaRegenerationInterval")) manaRegenerationInterval = json.get("manaRegenerationInterval").getAsInt();
                if (json.has("enableManaCosts")) enableManaCosts = json.get("enableManaCosts").getAsBoolean();
                if (json.has("enableSpellCooldowns")) enableSpellCooldowns = json.get("enableSpellCooldowns").getAsBoolean();
            } else {
                save(); // Create default config
            }
        } catch (IOException e) {
            plugin.getLogger().severe("Failed to load config: " + e.getMessage());
        }
    }
    
    public void save() {
        try {
            Files.createDirectories(configPath.getParent());
            JsonObject json = new JsonObject();
            json.addProperty("baseMana", baseMana);
            json.addProperty("manaPerLevel", manaPerLevel);
            json.addProperty("manaRegenerationRate", manaRegenerationRate);
            json.addProperty("manaRegenerationInterval", manaRegenerationInterval);
            json.addProperty("enableManaCosts", enableManaCosts);
            json.addProperty("enableSpellCooldowns", enableSpellCooldowns);
            
            FileWriter writer = new FileWriter(configPath.toFile());
            gson.toJson(json, writer);
            writer.close();
        } catch (IOException e) {
            plugin.getLogger().severe("Failed to save config: " + e.getMessage());
        }
    }
    
    // Getters
    public int getBaseMana() { return baseMana; }
    public int getManaPerLevel() { return manaPerLevel; }
    public int getManaRegenerationRate() { return manaRegenerationRate; }
    public int getManaRegenerationInterval() { return manaRegenerationInterval; }
    public boolean isEnableManaCosts() { return enableManaCosts; }
    public boolean isEnableSpellCooldowns() { return enableSpellCooldowns; }
}
