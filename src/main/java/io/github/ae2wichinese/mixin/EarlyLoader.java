package io.github.ae2wichinese.mixin;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.gtnewhorizon.gtnhmixins.IEarlyMixinLoader;
import cpw.mods.fml.relauncher.IFMLLoadingPlugin;

@IFMLLoadingPlugin.MCVersion("1.7.10")
@IFMLLoadingPlugin.TransformerExclusions("io.github.ae2wichinese.mixin")
public final class EarlyLoader implements IFMLLoadingPlugin, IEarlyMixinLoader {
    public String getMixinConfig() { return "mixins.ae2wichinese.early.json"; }
    public List<String> getMixins(Set<String> coreMods) { return Arrays.asList("StringTranslateMixin"); }
    public String[] getASMTransformerClass() { return new String[0]; }
    public String getModContainerClass() { return null; }
    public String getSetupClass() { return null; }
    public void injectData(Map<String, Object> data) {}
    public String getAccessTransformerClass() { return null; }
}
