package io.github.ae2wichinese;

import cpw.mods.fml.common.registry.GameData;
import io.github.ae2wichinese.data.CanonicalNbt;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.CompressedStreamTools;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.fluids.FluidStack;

public final class Identity {
    private Identity() {}

    public static String item(ItemStack stack) {
        String registry = GameData.getItemRegistry().getNameForObject(stack.getItem());
        if (registry == null) throw new IllegalArgumentException("Unregistered item: " + stack.getItem());
        return "item|" + registry + "|" + stack.getItemDamage() + "|" + tag(stack.getTagCompound());
    }

    public static String fluid(FluidStack stack) {
        return "fluid|" + stack.getFluid().getName() + "|" + tag(stack.tag);
    }

    private static String tag(NBTTagCompound tag) {
        if (tag == null) return "none";
        try {
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            CompressedStreamTools.write(tag, new DataOutputStream(bytes));
            String canonical = CanonicalNbt.readRoot(new DataInputStream(new ByteArrayInputStream(bytes.toByteArray())));
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(canonical.getBytes(StandardCharsets.UTF_8));
            StringBuilder hex = new StringBuilder();
            for (byte value : digest) hex.append(String.format(java.util.Locale.ROOT, "%02x", value & 255));
            return hex.toString();
        } catch (IOException e) {
            throw new IllegalArgumentException("Cannot encode item/fluid NBT", e);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 is unavailable", e);
        }
    }
}
