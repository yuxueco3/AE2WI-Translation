package io.github.ae2wichinese.client;

import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.common.registry.GameData;
import cpw.mods.fml.relauncher.ReflectionHelper;
import io.github.ae2wichinese.ChineseMod;
import io.github.ae2wichinese.Identity;
import io.github.ae2wichinese.NameService;
import io.github.ae2wichinese.data.LanguageFiles;
import io.github.ae2wichinese.data.NamePack;
import io.github.ae2wichinese.data.PackIO;
import io.github.ae2wichinese.data.TranslationScope;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.lang.reflect.Field;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.I18n;
import net.minecraft.client.resources.IResource;
import net.minecraft.client.resources.IResourceManager;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.oredict.OreDictionary;

public final class ClientExport {
    public static final ClientExport INSTANCE = new ClientExport();
    private Job job;
    private String last = "No export has run";

    private ClientExport() {}

    public void start(ICommandSender sender) throws IOException {
        if (job != null) throw new CommandException("An export is already running");
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.theWorld == null || !"zh_CN".equals(mc.gameSettings.language))
            throw new CommandException("Enter a world and select zh_CN before exporting");
        List<ItemStack> nei = neiCatalogue();
        job = new Job(sender, mc, nei);
        tell(sender, "Export started; /ae2wichinese cancel stops it without replacing the previous pack");
    }

    public void cancel(ICommandSender sender) {
        if (job == null) throw new CommandException("No export is running");
        job = null;
        last = "Export cancelled; previous name pack preserved";
        tell(sender, last);
    }

    public void status(ICommandSender sender) { tell(sender, job == null ? last : job.progress()); }

    @SubscribeEvent
    public void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || job == null) return;
        Job active = job;
        try {
            if (Minecraft.getMinecraft().theWorld == null || !"zh_CN".equals(Minecraft.getMinecraft().gameSettings.language))
                throw new IOException("World closed or client language changed during export");
            if (active.step()) {
                Path output = Minecraft.getMinecraft().mcDataDir.toPath().resolve("ae2wichinese-exports/names-zh_CN.json");
                active.pack.report.put("successfulNames", Integer.toString(active.pack.names.size()));
                active.pack.report.put("skippedFallbackNames", Integer.toString(active.skipped));
                active.pack.report.put("failedEntries", Integer.toString(active.failed));
                PackIO.write(output, active.pack);
                last = "Exported " + active.pack.names.size() + " names, " + active.pack.translations.size()
                    + " keys; skipped=" + active.skipped + ", failed=" + active.failed + ": " + output;
                job = null;
                tell(active.sender, last);
                ChineseMod.LOG.info(last);
            }
        } catch (IOException | RuntimeException e) {
            job = null;
            last = "Export failed; previous pack preserved: " + e.getMessage();
            ChineseMod.LOG.error(last, e);
            tell(active.sender, last);
        }
    }

    private static List<ItemStack> neiCatalogue() {
        if (!Loader.isModLoaded("NotEnoughItems")) return Collections.emptyList();
        try {
            Class<?> type = Class.forName("codechicken.nei.ItemList");
            if (!type.getField("loadFinished").getBoolean(null))
                throw new CommandException("NEI catalogue is still loading; open NEI and wait before exporting");
            Object value = type.getField("items").get(null);
            if (!(value instanceof List<?>)) throw new IllegalStateException("Unsupported NEI catalogue type");
            List<ItemStack> result = new ArrayList<>();
            for (Object entry : (List<?>) value) {
                if (!(entry instanceof ItemStack)) throw new IllegalStateException("Unexpected NEI catalogue entry");
                result.add(((ItemStack) entry).copy());
            }
            return result;
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Cannot read the installed NEI catalogue", e);
        }
    }

    private static void tell(ICommandSender sender, String text) { sender.addChatMessage(new ChatComponentText(text)); }

    private static Map<String, String> resourceDictionary(IResourceManager manager, String language) throws IOException {
        Map<String, String> result = new LinkedHashMap<>();
        for (Object domain : manager.getResourceDomains()) {
            for (String variant : new String[] { language.toLowerCase(java.util.Locale.ROOT), language }) {
                List<?> resources;
                try {
                    resources = manager.getAllResources(new ResourceLocation(domain.toString(), "lang/" + variant + ".lang"));
                } catch (FileNotFoundException absent) {
                    continue;
                }
                for (Object resource : resources) result.putAll(LanguageFiles.parse(((IResource) resource).getInputStream()));
            }
        }
        return result;
    }

    private static Map<String, String> effectiveDictionary() {
        try {
            Field field = ReflectionHelper.findField(I18n.class, "i18nLocale", "field_135054_a");
            Object locale = field.get(null);
            Object raw = ReflectionHelper.findField(net.minecraft.client.resources.Locale.class, "field_135032_a").get(locale);
            if (!(raw instanceof Map<?, ?>)) throw new IllegalStateException("Unsupported client language table");
            Map<String, String> result = new LinkedHashMap<>();
            for (Map.Entry<?, ?> entry : ((Map<?, ?>) raw).entrySet()) {
                if (!(entry.getKey() instanceof String) || !(entry.getValue() instanceof String))
                    throw new IllegalStateException("Invalid client language table entry");
                result.put((String) entry.getKey(), (String) entry.getValue());
            }
            return result;
        } catch (IllegalAccessException e) {
            throw new IllegalStateException("Cannot read client language table", e);
        }
    }

    private static boolean hasHan(String text) {
        for (int i = 0; i < text.length(); i++) {
            if (Character.UnicodeScript.of(text.charAt(i)) == Character.UnicodeScript.HAN) return true;
        }
        return false;
    }

    private static final class Job {
        final ICommandSender sender;
        final NamePack pack = new NamePack();
        final Map<String, String> english;
        final Set<String> explicit;
        final Deque<ItemStack> pending = new ArrayDeque<>();
        final Set<String> seen = new HashSet<>();
        final Iterator<?> items = GameData.getItemRegistry().iterator();
        final Iterator<String> ores;
        final Iterator<Fluid> fluids;
        int stage;
        int skipped;
        int failed;
        int processed;
        long lastProgress;

        Job(ICommandSender sender, Minecraft mc, List<ItemStack> nei) throws IOException {
            this.sender = sender;
            english = resourceDictionary(mc.getResourceManager(), "en_US");
            Map<String, String> chinese = resourceDictionary(mc.getResourceManager(), "zh_CN");
            explicit = chinese.keySet();
            Map<String, String> effective = effectiveDictionary();
            for (Map.Entry<String, String> entry : effective.entrySet()) {
                String fallback = english.get(entry.getKey());
                if (explicit.contains(entry.getKey()) || hasHan(entry.getValue())
                        || (fallback != null && !fallback.equals(entry.getValue()))) {
                    pack.translations.put(entry.getKey(), entry.getValue());
                }
            }
            if (pack.translations.isEmpty()) throw new IOException("No explicit Chinese entries found");
            pack.mods.putAll(ChineseMod.versions());
            pack.report.put("dictionaryClassification", "Explicit zh_CN resources, changed known English entries, or Han content; unknown fallback omitted");
            pack.report.put("catalogues", "registry creative variants, ready NEI, ore dictionary, registered fluids; no private inventory");
            pending.addAll(nei);
            ores = java.util.Arrays.asList(OreDictionary.getOreNames()).iterator();
            fluids = new ArrayList<>(FluidRegistry.getRegisteredFluids().values()).iterator();
        }

        String progress() { return "Export stage=" + stage + ", processed=" + processed + ", names=" + pack.names.size() + ", failed=" + failed; }

        boolean step() {
            long until = System.nanoTime() + 8_000_000L;
            int operations = 0;
            do {
                if (!pending.isEmpty()) exportItem(pending.removeFirst());
                else if (stage == 0 && items.hasNext()) enumerate((Item) items.next());
                else if (stage == 0) stage = 1;
                else if (stage == 1 && ores.hasNext()) {
                    for (ItemStack stack : OreDictionary.getOres(ores.next())) if (valid(stack)) pending.addLast(stack.copy());
                } else if (stage == 1) stage = 2;
                else if (fluids.hasNext()) exportFluid(new FluidStack(fluids.next(), 1));
                else return true;
            } while (++operations < 256 && System.nanoTime() < until);
            if (System.currentTimeMillis() - lastProgress > 2500) {
                lastProgress = System.currentTimeMillis();
                tell(sender, progress());
            }
            return false;
        }

        void enumerate(Item item) {
            try {
                List<ItemStack> variants = new ArrayList<>();
                CreativeTabs[] tabs = item.getCreativeTabs();
                for (CreativeTabs tab : tabs) item.getSubItems(item, tab, variants);
                if (variants.isEmpty()) variants.add(new ItemStack(item, 1, 0));
                for (ItemStack stack : variants) if (valid(stack)) pending.addLast(stack.copy());
            } catch (RuntimeException e) {
                failure("registry:" + GameData.getItemRegistry().getNameForObject(item), e);
            }
        }

        void exportItem(ItemStack stack) {
            if (!valid(stack) || stack.hasDisplayName()) { skipped++; return; }
            String identity = "unencoded item";
            try {
                FluidStack drop = NameService.fluidDrop(stack);
                if (drop != null) { exportFluid(drop); return; }
                identity = Identity.item(stack);
                if (!seen.add(identity)) return;
                processed++;
                String name = stack.getDisplayName();
                String baseline;
                try (TranslationScope scope = new TranslationScope(english)) { baseline = stack.getDisplayName(); }
                String unlocalized = stack.getUnlocalizedName();
                if (!name.equals(baseline) || hasHan(name) || explicit.contains(unlocalized + ".name") || explicit.contains(unlocalized))
                    pack.names.put(identity, name);
                else skipped++;
            } catch (RuntimeException e) { failure(identity, e); }
        }

        void exportFluid(FluidStack fluid) {
            String identity = "unencoded fluid:" + fluid.getFluid().getName();
            try {
                identity = Identity.fluid(fluid);
                if (!seen.add(identity)) return;
                processed++;
                String name = fluid.getLocalizedName();
                String baseline;
                try (TranslationScope scope = new TranslationScope(english)) { baseline = fluid.getLocalizedName(); }
                if (!name.equals(baseline) || hasHan(name) || explicit.contains(fluid.getFluid().getUnlocalizedName()))
                    pack.names.put(identity, name);
                else skipped++;
            } catch (RuntimeException e) { failure(identity, e); }
        }

        void failure(String identity, RuntimeException error) {
            failed++;
            pack.report.put("failure." + failed, identity + ": " + error);
            ChineseMod.LOG.warn("Export entry failed: {}", identity, error);
        }

        boolean valid(ItemStack stack) {
            return stack != null && stack.getItem() != null && stack.getItemDamage() != OreDictionary.WILDCARD_VALUE;
        }
    }
}
