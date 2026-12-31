package mycraft.yuyears.neofavoriteitems.legacy;

import mycraft.yuyears.neofavoriteitems.bootstrap.HookReport;
import net.minecraft.command.*;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.text.TextComponentString;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent;

public final class HookCommand extends CommandBase {
    @Override public String getName() { return "nfi"; }
    @Override public String getUsage(ICommandSender sender) { return "/nfi hooks"; }
    @Override public int getRequiredPermissionLevel() { return 2; }
    @Override public void execute(MinecraftServer server, ICommandSender sender, String[] args) {
        if (args.length != 1 || !"hooks".equalsIgnoreCase(args[0])) {
            sender.sendMessage(new TextComponentString(getUsage(sender)));
            return;
        }
        for (String line : HookReport.lines()) sender.sendMessage(new TextComponentString(line));
    }

    @SubscribeEvent public void login(PlayerEvent.PlayerLoggedInEvent event) {
        if (HookReport.degraded() && event.player.canUseCommand(2, "gamemode"))
            event.player.sendMessage(new TextComponentString("§c[NFI] 核心保护已降级，输入 /nfi hooks 查看详情。"));
    }
}
