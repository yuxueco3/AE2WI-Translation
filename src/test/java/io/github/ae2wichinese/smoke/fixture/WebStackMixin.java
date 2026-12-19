package io.github.ae2wichinese.smoke.fixture;

import appeng.api.storage.data.IAEStack;
import io.github.ae2wichinese.smoke.WebNamed;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(value = IAEStack.class, remap = false)
public interface WebStackMixin extends IAEStack, WebNamed {
    @Override
    default String web$getDisplayName() { return getDisplayName(); }
}
