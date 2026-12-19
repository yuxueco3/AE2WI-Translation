package io.github.ae2wichinese.mixin;

import appeng.api.storage.data.IAEStack;
import appeng.util.item.AEStack;
import io.github.ae2wichinese.NameService;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(value = AEStack.class, remap = false)
public abstract class AEStackMixin {
    public String web$getDisplayName() {
        return NameService.resolve((IAEStack<?>) (Object) this);
    }
}
