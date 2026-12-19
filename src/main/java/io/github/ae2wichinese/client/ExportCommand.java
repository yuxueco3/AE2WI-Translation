package io.github.ae2wichinese.client;

import java.io.IOException;
import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;

public final class ExportCommand extends CommandBase {
    public String getCommandName() { return "ae2wichinese"; }
    public String getCommandUsage(ICommandSender sender) { return "/ae2wichinese export|cancel|status"; }
    public int getRequiredPermissionLevel() { return 0; }
    public void processCommand(ICommandSender sender, String[] arguments) {
        if (arguments.length != 1) throw new CommandException(getCommandUsage(sender));
        try {
            switch (arguments[0]) {
                case "export": ClientExport.INSTANCE.start(sender); break;
                case "cancel": ClientExport.INSTANCE.cancel(sender); break;
                case "status": ClientExport.INSTANCE.status(sender); break;
                default: throw new CommandException(getCommandUsage(sender));
            }
        } catch (IOException e) {
            io.github.ae2wichinese.ChineseMod.LOG.error("Cannot start client export", e);
            throw new CommandException("Export failed: " + e.getMessage());
        }
    }
}
