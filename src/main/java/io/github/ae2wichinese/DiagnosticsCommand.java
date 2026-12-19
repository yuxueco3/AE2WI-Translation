package io.github.ae2wichinese;

import net.minecraft.command.CommandBase;
import net.minecraft.command.ICommandSender;
import net.minecraft.util.ChatComponentText;

public final class DiagnosticsCommand extends CommandBase {
    public String getCommandName() { return "ae2wichinese-status"; }
    public String getCommandUsage(ICommandSender sender) { return "/ae2wichinese-status"; }
    public int getRequiredPermissionLevel() { return 2; }
    public void processCommand(ICommandSender sender, String[] args) {
        sender.addChatMessage(new ChatComponentText("AE2WI Chinese: exact=" + NameService.exactHits.get()
            + ", evaluated=" + NameService.evaluated.get() + ", unsupported=" + NameService.unsupported.get()));
    }
}
