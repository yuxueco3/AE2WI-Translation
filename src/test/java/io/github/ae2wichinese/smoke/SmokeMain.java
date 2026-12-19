package io.github.ae2wichinese.smoke;

import appeng.api.storage.data.IAEFluidStack;
import appeng.api.storage.data.IAEItemStack;
import appeng.util.item.AEStack;
import io.github.ae2wichinese.Identity;
import io.github.ae2wichinese.NameService;
import io.github.ae2wichinese.data.TranslationScope;
import java.util.Collections;
import net.minecraft.util.StatCollector;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;

public final class SmokeMain {
    public static void main(String[] args) throws Exception {
        java.lang.reflect.Field side = cpw.mods.fml.relauncher.FMLRelaunchLog.class.getDeclaredField("side");
        side.setAccessible(true);
        side.set(null, cpw.mods.fml.relauncher.Side.SERVER);
        cpw.mods.fml.common.Loader.injectData("7", "99", "40", "1614", "1.7.10", "9.05", new java.io.File("."), Collections.emptyList());
        net.minecraft.init.Bootstrap.func_151354_b();
        String key = "ae2wichinese.smoke";
        if (!key.equals(StatCollector.translateToLocal(key))) throw new AssertionError("Unexpected global translation");
        try (TranslationScope scope = new TranslationScope(Collections.singletonMap(key, "translated %s"))) {
            if (!"translated value".equals(StatCollector.translateToLocalFormatted(key, "value")))
                throw new AssertionError("Scoped formatting injection failed");
            if (!StatCollector.canTranslate(key)) throw new AssertionError("Scoped existence injection failed");
        }
        if (!key.equals(StatCollector.translateToLocal(key))) throw new AssertionError("Global scope leaked");

        Fluid fluid = new Fluid("ae2wichinese_smoke") {
            @Override public String getLocalizedName(FluidStack stack) { return StatCollector.translateToLocal(key); }
            @Override public String getLocalizedName() { return StatCollector.translateToLocal(key); }
        };
        net.minecraftforge.fluids.FluidRegistry.registerFluid(fluid);
        FluidStack raw = new FluidStack(fluid, 1000);
        Class<?> fluidStack = Class.forName("appeng.util.item.AEFluidStack", false, SmokeMain.class.getClassLoader());
        Class<?> webInterface = Boolean.getBoolean("ae2wichinese.upstream")
            ? Class.forName("pl.kuba6000.ae2webintegration.core.interfaces.IAEKey") : WebNamed.class;
        if (!webInterface.isAssignableFrom(fluidStack)) throw new AssertionError("Interface mixin missing");
        if (fluidStack.getMethod("web$getDisplayName").getDeclaringClass() != AEStack.class)
            throw new AssertionError("Class method did not override interface default");
        // Avoid starting AE2's rendering/item-definition registries in this standalone harness.
        IAEFluidStack ae = (IAEFluidStack) java.lang.reflect.Proxy.newProxyInstance(SmokeMain.class.getClassLoader(),
            new Class<?>[] { IAEFluidStack.class }, (proxy, method, arguments) -> {
                if ("getFluidStack".equals(method.getName())) return raw.copy();
                if ("getDisplayName".equals(method.getName())) return raw.getLocalizedName();
                throw new UnsupportedOperationException(method.toString());
            });
        NameService.install(Collections.singletonMap(key, "scoped fluid"), Collections.emptyMap());
        String translated = NameService.resolve(ae);
        if (!"scoped fluid".equals(translated)) throw new AssertionError("Scoped fluid failed: " + translated);
        if (!key.equals(ae.getDisplayName())) throw new AssertionError("Ordinary AE name changed");
        NameService.install(Collections.emptyMap(), Collections.singletonMap(Identity.fluid(raw), "exact fluid"));
        if (!"exact fluid".equals(NameService.resolve(ae))) throw new AssertionError("Exact mapping failed");
        raw.tag = new net.minecraft.nbt.NBTTagCompound();
        raw.tag.setString("variant", "different");
        if ("exact fluid".equals(NameService.resolve(ae))) throw new AssertionError("Fluid tag identities collided");

        net.minecraft.item.ItemStack stone = new net.minecraft.item.ItemStack(net.minecraft.init.Blocks.stone, 1, 0);
        NameService.install(Collections.singletonMap("tile.stone.name", "scoped stone"), Collections.emptyMap());
        if (!"scoped stone".equals(NameService.resolveItem(stone))) throw new AssertionError("Item translation failed");
        String itemIdentity = Identity.item(stone);
        stone.stackSize = 64;
        if (!itemIdentity.equals(Identity.item(stone))) throw new AssertionError("Count affected identity");
        stone.setStackDisplayName("Player name");
        NameService.install(Collections.emptyMap(), Collections.singletonMap(Identity.item(stone), "wrong exact"));
        IAEItemStack item = (IAEItemStack) java.lang.reflect.Proxy.newProxyInstance(SmokeMain.class.getClassLoader(),
            new Class<?>[] { IAEItemStack.class }, (proxy, method, arguments) -> {
                if ("getItemStack".equals(method.getName())) return stone;
                throw new UnsupportedOperationException(method.toString());
            });
        if (!"Player name".equals(NameService.resolve(item))) throw new AssertionError("Custom name overwritten");
            try (java.io.InputStream bundled = SmokeMain.class
                .getResourceAsStream("/assets/ae2wichinese/upstream/kiwi-translations.zip")) {
                if (bundled == null) throw new AssertionError("Bundled Kiwi translations are missing");
                java.util.Map<String, String> translations = io.github.ae2wichinese.data.LanguageFiles
                    .read(bundled, "zh_CN", true);
                if (!"铁".equals(translations.get("Material.iron")))
                    throw new AssertionError("Bundled GregTech translation was not loaded");
                if (translations.size() < 1000)
                    throw new AssertionError("Bundled translation set appears incomplete: " + translations.size());
            }
        if (Boolean.getBoolean("ae2wichinese.upstream")) WebSmoke.verify();
        String source = System.getProperty("ae2wichinese.translationSource");
        if (source != null) {
            java.nio.file.Path path = java.nio.file.Paths.get(source);
            java.util.Map<String, String> values = java.nio.file.Files.isDirectory(path)
                ? io.github.ae2wichinese.data.LanguageFiles.read(path, "zh_CN", true)
                : io.github.ae2wichinese.data.LanguageFiles.readGregTech(path);
            if (values.isEmpty()) throw new AssertionError("Empty real translation source");
            System.out.println("TRANSLATION_SOURCE_PASSED: " + values.size() + " entries; Material.iron=" + values.get("Material.iron"));
        }
        System.out.println("MIXIN_SMOKE_PASSED: StringTranslate injection, AEFluidStack method resolution, scoped/exact fluid service");
    }
}
