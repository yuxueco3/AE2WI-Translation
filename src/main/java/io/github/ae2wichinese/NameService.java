package io.github.ae2wichinese;

import appeng.api.storage.data.IAEFluidStack;
import appeng.api.storage.data.IAEItemStack;
import appeng.api.storage.data.IAEStack;
import io.github.ae2wichinese.data.TranslationScope;
import java.util.Collections;
import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;

public final class NameService {
    private static volatile Map<String, String> dictionary = Collections.emptyMap();
    private static volatile Map<String, String> names = Collections.emptyMap();
    public static final AtomicLong exactHits = new AtomicLong();
    public static final AtomicLong evaluated = new AtomicLong();
    public static final AtomicLong unsupported = new AtomicLong();

    private NameService() {}

    public static void install(Map<String, String> translations, Map<String, String> exact) {
        dictionary = Collections.unmodifiableMap(new java.util.HashMap<>(translations));
        names = Collections.unmodifiableMap(new java.util.HashMap<>(exact));
    }

    public static String resolve(IAEStack<?> original) {
        if (original instanceof IAEItemStack) {
            ItemStack stack = ((IAEItemStack) original).getItemStack().copy();
            if (stack.hasDisplayName()) return stack.getDisplayName();
            FluidStack fluid = fluidDrop(stack);
            if (fluid != null) return resolveFluid(fluid);
            return resolveItem(stack);
        }
        if (original instanceof IAEFluidStack) return resolveFluid(((IAEFluidStack) original).getFluidStack().copy());
        if (unsupported.incrementAndGet() == 1)
            ChineseMod.LOG.warn("Unsupported IAEStack implementation: {}", original.getClass().getName());
        return original.getDisplayName();
    }

    public static String resolveItem(ItemStack stack) {
        String exact = names.get(Identity.item(stack));
        if (exact != null) { exactHits.incrementAndGet(); return exact; }
        evaluated.incrementAndGet();
        try (TranslationScope scope = new TranslationScope(dictionary)) {
            return stack.getDisplayName();
        }
    }

    private static String resolveFluid(FluidStack fluid) {
        String exact = names.get(Identity.fluid(fluid));
        if (exact != null) { exactHits.incrementAndGet(); return exact; }
        evaluated.incrementAndGet();
        try (TranslationScope scope = new TranslationScope(dictionary)) {
            return fluid.getLocalizedName();
        }
    }

    public static FluidStack fluidDrop(ItemStack stack) {
        if (!"com.glodblock.github.common.item.ItemFluidDrop".equals(stack.getItem().getClass().getName())) return null;
        NBTTagCompound tag = stack.getTagCompound();
        if (tag == null || !tag.hasKey("Fluid", 8)) return null;
        net.minecraftforge.fluids.Fluid fluid = FluidRegistry.getFluid(tag.getString("Fluid").toLowerCase(java.util.Locale.ROOT));
        if (fluid == null) return null;
        FluidStack result = new FluidStack(fluid, 1);
        if (tag.hasKey("FluidTag", 10)) result.tag = (NBTTagCompound) tag.getCompoundTag("FluidTag").copy();
        return result;
    }
}
