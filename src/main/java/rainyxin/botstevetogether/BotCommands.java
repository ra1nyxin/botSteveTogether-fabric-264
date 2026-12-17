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
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.minecraft.core.BlockPos;

public final class BotCommands {
    private BotCommands() {}
    public static void register() {
        CommandRegistrationCallback.EVENT.register((dispatcher, context, selection) -> dispatcher.register(
                Commands.literal("botsteve").then(Commands.literal("spawn")
                        .then(spawnRole("worker", BotSteve.Role.WORKER))
                        .then(spawnRole("defense", BotSteve.Role.DEFENSE))
                        .then(spawnRole("animal", BotSteve.Role.ANIMAL)))
                .then(Commands.literal("delete").then(Commands.literal("allbot").executes(c -> deleteAll(c.getSource()))))));
    }
    private static LiteralArgumentBuilder<CommandSourceStack> spawnRole(String name, BotSteve.Role role) {
        return Commands.literal(name).executes(c -> spawn(c.getSource(), role, 1))
                .then(Commands.argument("count", IntegerArgumentType.integer(1, 256))
                        .executes(c -> spawn(c.getSource(), role, IntegerArgumentType.getInteger(c, "count"))));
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
    private static int spawn(CommandSourceStack source, BotSteve.Role role, int count) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        var world = source.getLevel();
        BlockPos origin = player.blockPosition();
        int spawned = 0;
        int[] heights = {0, 1, -1, 2, -2};
        for (int radius = 1; radius <= 16 && spawned < count; radius++) {
            for (int x = -radius; x <= radius && spawned < count; x++) {
                for (int z = -radius; z <= radius && spawned < count; z++) {
                    if (Math.max(Math.abs(x), Math.abs(z)) != radius) continue;
                    for (int dy : heights) {
                        BlockPos pos = origin.offset(x, dy, z);
                        if (!world.hasChunkAt(pos) || !world.getBlockState(pos.below()).isSolidRender()) continue;
                        BotSteve bot = BotSteveTogether.BOT.create(world, EntitySpawnReason.COMMAND);
                        if (bot == null) break;
                        bot.setPos(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
                        if (!world.noCollision(bot) || !world.isUnobstructed(bot)) continue;
                        bot.initialize(player.getUUID(), role);
                        if (world.addFreshEntity(bot)) spawned++;
                        break;
                    }
                }
            }
        }
        final int result = spawned;
        source.sendSuccess(() -> Component.literal("已生成 " + result + "/" + count + " 个 "
                + role.name().toLowerCase(java.util.Locale.ROOT) + " 史蒂夫。")
                .withStyle(result == count ? ChatFormatting.AQUA : ChatFormatting.DARK_AQUA), false);
        return result;
    }
}
