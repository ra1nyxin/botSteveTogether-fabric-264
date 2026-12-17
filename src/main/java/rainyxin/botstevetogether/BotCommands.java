package rainyxin.botstevetogether;

import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import rainyxin.botstevetogether.entity.BotSteve;
import com.mojang.brigadier.exceptions.CommandSyntaxException;

public final class BotCommands {
    private BotCommands() {}
    public static void register() {
        CommandRegistrationCallback.EVENT.register((dispatcher, context, selection) -> dispatcher.register(
                Commands.literal("botsteve").then(Commands.literal("spawn")
                        .then(Commands.literal("worker").executes(c -> spawn(c.getSource(), BotSteve.Role.WORKER)))
                        .then(Commands.literal("defense").executes(c -> spawn(c.getSource(), BotSteve.Role.DEFENSE)))
                        .then(Commands.literal("animal").executes(c -> spawn(c.getSource(), BotSteve.Role.ANIMAL))))
                .then(Commands.literal("delete").then(Commands.literal("allbot").executes(c -> deleteAll(c.getSource()))))));
    }
    private static int deleteAll(CommandSourceStack source) {
        BotGeneration.get(source.getServer()).advance();
        source.getServer().getDataStorage().saveAndJoin();
        int count = 0;
        for (var level : source.getServer().getAllLevels()) {
            var bots = new java.util.ArrayList<BotSteve>();
            for (var entity : level.getAllEntities()) if (entity instanceof BotSteve bot) bots.add(bot);
            for (BotSteve bot : bots) { bot.discard(); count++; }
        }
        final int loadedCount = count;
        source.sendSuccess(() -> Component.literal("已删除所有 bot 史蒂夫（当前加载 " + loadedCount + " 个）。")
                .withStyle(ChatFormatting.AQUA), false);
        return 1;
    }
    private static int spawn(CommandSourceStack source, BotSteve.Role role) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        BotSteve bot = BotSteveTogether.BOT.create(source.getLevel(), EntitySpawnReason.COMMAND);
        if (bot == null) {
            source.sendSystemMessage(Component.literal("无法创建 bot 史蒂夫。").withStyle(ChatFormatting.DARK_AQUA));
            return 0;
        }
        bot.initialize(player.getUUID(), role);
        bot.setPos(player.getX(), player.getY(), player.getZ());
        if (!source.getLevel().addFreshEntity(bot)) {
            source.sendSystemMessage(Component.literal("无法生成 bot 史蒂夫。").withStyle(ChatFormatting.DARK_AQUA));
            return 0;
        }
        source.sendSuccess(() -> Component.literal("已生成 " + role.name().toLowerCase(java.util.Locale.ROOT) + " 史蒂夫。").withStyle(ChatFormatting.AQUA), false);
        return 1;
    }
}
