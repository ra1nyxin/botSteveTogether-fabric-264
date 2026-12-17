package rainyxin.botstevetogether;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import rainyxin.botstevetogether.entity.BotSteve;

public final class SpawnCommandCheck {
    @SuppressWarnings("unchecked")
    public static void main(String[] args) throws Exception {
        var method = BotCommands.class.getDeclaredMethod("spawnRole", String.class, BotSteve.Role.class);
        method.setAccessible(true);
        boolean rejectedRawBrigadier = false;
        try {
            net.minecraft.commands.arguments.SerializableArgument.castOrThrow(
                    com.mojang.brigadier.arguments.IntegerArgumentType.integer(1, 256));
        } catch (UnsupportedOperationException expected) { rejectedRawBrigadier = true; }
        check(rejectedRawBrigadier);
        var dispatcher = new CommandDispatcher<CommandSourceStack>();
        var spawn = Commands.literal("spawn");
        for (var role : BotSteve.Role.values()) {
            String name = role.name().toLowerCase(java.util.Locale.ROOT);
            var node = (LiteralArgumentBuilder<CommandSourceStack>) method.invoke(null, name, role);
            var argument = (com.mojang.brigadier.tree.ArgumentCommandNode<?, ?>) node.build().getChild("count");
            net.minecraft.commands.arguments.SerializableArgument.castOrThrow(argument.getType());
            spawn.then(node);
        }
        dispatcher.register(Commands.literal("botsteve").then(spawn));
        check(valid(dispatcher, "botsteve spawn worker"));
        check(valid(dispatcher, "botsteve spawn worker 10"));
        check(valid(dispatcher, "botsteve spawn defense 256"));
        check(valid(dispatcher, "botsteve spawn animal 1"));
        check(!valid(dispatcher, "botsteve spawn worker 0"));
        check(!valid(dispatcher, "botsteve spawn worker 257"));
        check(!valid(dispatcher, "botsteve spawn worker 2.5"));
    }
    private static boolean valid(CommandDispatcher<CommandSourceStack> dispatcher, String input) {
        var result = dispatcher.parse(input, null);
        return !result.getReader().canRead() && result.getExceptions().isEmpty()
                && result.getContext().getCommand() != null;
    }
    private static void check(boolean condition) { if (!condition) throw new AssertionError(); }
}
