package io.github.ae2wichinese.bootstrap;

import java.io.File;
import java.util.List;
import org.spongepowered.asm.launch.MixinTweaker;
import org.spongepowered.asm.mixin.MixinEnvironment;
import org.spongepowered.asm.mixin.Mixins;
import net.minecraft.launchwrapper.ITweaker;
import net.minecraft.launchwrapper.LaunchClassLoader;

public final class SmokeTweaker implements ITweaker {
    private final MixinTweaker delegate = new MixinTweaker();
    @Override
    public void acceptOptions(List<String> args, File gameDir, File assetsDir, String profile) {
        delegate.acceptOptions(args, gameDir, assetsDir, profile);
        MixinEnvironment.getCurrentEnvironment().setSide(MixinEnvironment.Side.SERVER);
        MixinEnvironment.getDefaultEnvironment().setSide(MixinEnvironment.Side.SERVER);
        Mixins.addConfiguration(Boolean.getBoolean("ae2wichinese.upstream")
            ? "mixins.ae2wichinese.upstream.json" : "mixins.ae2wichinese.fixture.json");
        Mixins.addConfiguration("mixins.ae2wichinese.smoke.json");
        if (Boolean.getBoolean("ae2wichinese.upstream")) Mixins.addConfiguration("mixins.ae2wichinese.web-smoke.json");
    }

    @Override
    public String getLaunchTarget() { return "io.github.ae2wichinese.smoke.SmokeMain"; }
    public String[] getLaunchArguments() { return delegate.getLaunchArguments(); }
    public void injectIntoClassLoader(LaunchClassLoader loader) { delegate.injectIntoClassLoader(loader); }
}
