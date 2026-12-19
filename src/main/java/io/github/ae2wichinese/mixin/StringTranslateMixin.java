package io.github.ae2wichinese.mixin;

import net.minecraft.util.StringTranslate;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import io.github.ae2wichinese.data.TranslationScope;

@Mixin(StringTranslate.class)
public abstract class StringTranslateMixin {
    @Inject(method = "tryTranslateKey", at = @At("HEAD"), cancellable = true)
    private void chineseKey(String key, CallbackInfoReturnable<String> cir) {
        String value = TranslationScope.lookup(key);
        if (value != null) cir.setReturnValue(value);
    }

    @Inject(method = "containsTranslateKey", at = @At("HEAD"), cancellable = true)
    private void chineseExists(String key, CallbackInfoReturnable<Boolean> cir) {
        if (TranslationScope.lookup(key) != null) cir.setReturnValue(true);
    }
}
