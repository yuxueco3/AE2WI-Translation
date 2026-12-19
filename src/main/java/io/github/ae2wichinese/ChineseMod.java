package io.github.ae2wichinese;

import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.Mod;
import cpw.mods.fml.common.ModContainer;
import cpw.mods.fml.common.SidedProxy;
import cpw.mods.fml.common.event.FMLInitializationEvent;
import cpw.mods.fml.common.event.FMLLoadCompleteEvent;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;
import cpw.mods.fml.common.event.FMLServerStartingEvent;
import io.github.ae2wichinese.data.LanguageFiles;
import io.github.ae2wichinese.data.NamePack;
import io.github.ae2wichinese.data.PackIO;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraftforge.common.config.Configuration;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

@Mod(modid = ChineseMod.ID, name = "AE2 Web Integration Chinese", version = "0.1.0",
    acceptedMinecraftVersions = "[1.7.10]", dependencies = "required-after:appliedenergistics2;after:ae2webintegration",
    acceptableRemoteVersions = "*")
public final class ChineseMod {
    public static final String ID = "ae2wichinese";
    public static final Logger LOG = LogManager.getLogger("AE2WI Chinese");
    @SidedProxy(clientSide = "io.github.ae2wichinese.client.ClientProxy", serverSide = "io.github.ae2wichinese.CommonProxy")
    public static CommonProxy proxy;
    public static Path configurationDirectory;
    private String[] externalSources;
    private String clientPack;

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        configurationDirectory = event.getModConfigurationDirectory().toPath().resolve(ID);
        Configuration config;
        try {
            config = new Configuration(prepareConfiguration(event.getModConfigurationDirectory().toPath()).toFile());
        } catch (IOException e) {
            throw new IllegalStateException("AE2WI Chinese configuration migration failed: " + e.getMessage(), e);
        }
        config.load();
        externalSources = config.getStringList("externalSources", "sources", new String[0],
            "Extracted translation roots or resource ZIPs; relative to config/ae2wichinese. Later sources win. Extract Kiwi 7z first.");
        clientPack = config.getString("clientPack", "sources", "", "One exported JSON name pack, relative to config/ae2wichinese; empty disables.");
        if (config.hasChanged()) config.save();
    }

    static Path prepareConfiguration(Path configRoot) throws IOException {
        Path directory = configRoot.resolve(ID);
        Files.createDirectories(directory);
        Path target = directory.resolve(ID + ".cfg");
        Path legacy = configRoot.resolve(ID + ".cfg");
        if (Files.exists(legacy)) {
            if (Files.exists(target)) {
                LOG.warn("Using configuration {}; legacy configuration {} left unchanged", target, legacy);
            } else {
                Files.move(legacy, target);
                LOG.info("Moved configuration {} to {}", legacy, target);
            }
        }
        return target;
    }

    @Mod.EventHandler
    public void init(FMLInitializationEvent event) { proxy.initialize(); }

    @Mod.EventHandler
    public void loaded(FMLLoadCompleteEvent event) {
        Map<String, String> translations = new LinkedHashMap<>();
        Map<String, String> exact = new LinkedHashMap<>();
        try {
            Files.createDirectories(configurationDirectory);
            for (ModContainer mod : Loader.instance().getActiveModList()) {
                if (mod.getSource() == null || !mod.getSource().exists()) continue;
                Path path = mod.getSource().toPath();
                if (!Files.isDirectory(path) && !path.toString().endsWith(".jar") && !path.toString().endsWith(".zip")) continue;
                Map<String, String> entries = LanguageFiles.read(path, "zh_CN", false);
                if (!entries.isEmpty()) merge(translations, entries, "mod " + mod.getModId());
            }
            if (!clientPack.isEmpty()) {
                NamePack pack = PackIO.read(configurationDirectory.resolve(clientPack).normalize());
                merge(translations, pack.translations, "client pack " + clientPack);
                Map<String, String> installed = versions();
                boolean compatible = true;
                for (Map.Entry<String, String> entry : installed.entrySet()) {
                    String exported = pack.mods.get(entry.getKey());
                    if (exported != null && !exported.equals(entry.getValue())) {
                        compatible = false;
                        LOG.error("Name pack version mismatch {}: exported {}, installed {}", entry.getKey(), exported, entry.getValue());
                    }
                }
                for (String required : new String[] {"appliedenergistics2", "gregtech", "IC2", "ae2fc"}) {
                    String version = installed.get(required);
                    if (version != null && !version.equals(pack.mods.get(required))) {
                        compatible = false;
                        LOG.error("Name pack must include matching {} version {}; found {}", required, version, pack.mods.get(required));
                    }
                }
                if (compatible) exact.putAll(pack.names);
                else LOG.error("Rejected exact names from incompatible client pack; explicit Chinese dictionary remains available. Re-export with matching mods.");
            }
            String upstreamCommit = "configured build commit";
            try (java.io.InputStream metadata = ChineseMod.class
                .getResourceAsStream("/META-INF/ae2wichinese/upstream-sources.properties")) {
                if (metadata != null) {
                    java.util.Properties properties = new java.util.Properties();
                    properties.load(metadata);
                    upstreamCommit = properties.getProperty("kiwi.commit", upstreamCommit);
                }
            }
            try (java.io.InputStream bundled = ChineseMod.class
                .getResourceAsStream("/assets/ae2wichinese/upstream/kiwi-translations.zip")) {
                if (bundled == null) throw new IOException("Missing build-time Kiwi translation bundle");
                Map<String, String> entries = LanguageFiles.read(bundled, "zh_CN", true);
                if (entries.isEmpty()) throw new IOException("Bundled Kiwi translation commit has no supported entries: " + upstreamCommit);
                merge(translations, entries, "bundled Kiwi translation commit " + upstreamCommit);
            }
            for (String source : externalSources) {
                if (source.trim().isEmpty()) throw new IOException("Empty externalSources entry");
                Path path = configurationDirectory.resolve(source).normalize();
                Map<String, String> entries = LanguageFiles.read(path, "zh_CN", true);
                if (entries.isEmpty()) throw new IOException("No Chinese translations in external source: " + path);
                merge(translations, entries, path.toString());
            }
        } catch (IOException e) {
            throw new IllegalStateException("AE2WI Chinese data loading failed: " + e.getMessage(), e);
        }
        NameService.install(translations, exact);
        LOG.info("Installed {} Chinese keys and {} exact names; global language unchanged", translations.size(), exact.size());
    }

    @Mod.EventHandler
    public void serverStarting(FMLServerStartingEvent event) {
        ModContainer web = Loader.instance().getIndexedModList().get("ae2webintegration");
        if (web == null) {
            LOG.warn("AE2 Web Integration not installed; only the client export feature is available");
        } else if (!"2.0.0-forge-1.7.10".equals(web.getVersion()) && !"2.0.0".equals(web.getVersion())) {
            throw new IllegalStateException("AE2WI Chinese currently targets Web Integration 2.0.0; found " + web.getVersion());
        }
        event.registerServerCommand(new DiagnosticsCommand());
    }

    public static Map<String, String> versions() {
        Map<String, String> versions = new LinkedHashMap<>();
        for (ModContainer mod : Loader.instance().getActiveModList()) versions.put(mod.getModId(), mod.getVersion());
        return versions;
    }

    private static void merge(Map<String, String> dictionary, Map<String, String> entries, String source) {
        long replaced = entries.keySet().stream().filter(dictionary::containsKey).count();
        dictionary.putAll(entries);
        LOG.info("Chinese source {}: {} entries, {} existing keys replaced", source, entries.size(), replaced);
    }
}
