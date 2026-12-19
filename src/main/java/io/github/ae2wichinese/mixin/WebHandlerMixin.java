package io.github.ae2wichinese.mixin;

import io.github.ae2wichinese.web.WebTranslations;
import java.io.IOException;
import java.io.InputStream;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Pseudo
@Mixin(targets = "pl.kuba6000.ae2webintegration.core.http.WebHandler", remap = false)
public abstract class WebHandlerMixin {
    @Redirect(method = "serveAsset", at = @At(value = "INVOKE",
        target = "Ljava/lang/Class;getResourceAsStream(Ljava/lang/String;)Ljava/io/InputStream;"), remap = false)
    private static InputStream ae2wichinese$webResource(Class<?> owner, String path) throws IOException {
        return WebTranslations.open(owner, path);
    }
}
