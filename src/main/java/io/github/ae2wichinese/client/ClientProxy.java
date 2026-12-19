package io.github.ae2wichinese.client;

import cpw.mods.fml.common.FMLCommonHandler;
import io.github.ae2wichinese.CommonProxy;
import net.minecraftforge.client.ClientCommandHandler;

public final class ClientProxy extends CommonProxy {
    public void initialize() {
        ClientCommandHandler.instance.registerCommand(new ExportCommand());
        FMLCommonHandler.instance().bus().register(ClientExport.INSTANCE);
    }
}
