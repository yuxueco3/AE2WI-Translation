package io.github.ae2wichinese.mixin;

import java.util.Arrays;
import java.util.List;
import java.util.Set;
import com.gtnewhorizon.gtnhmixins.ILateMixinLoader;
import com.gtnewhorizon.gtnhmixins.LateMixin;

@LateMixin
public final class LateLoader implements ILateMixinLoader {
    public String getMixinConfig() { return "mixins.ae2wichinese.late.json"; }
    public List<String> getMixins(Set<String> mods) {
        return mods.contains("ae2webintegration") ? Arrays.asList("AEStackMixin", "WebHandlerMixin") : Arrays.asList("AEStackMixin");
    }
}
