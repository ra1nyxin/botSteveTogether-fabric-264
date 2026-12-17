package rainyxin.botstevetogether;

import com.mojang.serialization.Codec;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

/** A persistent deletion generation also invalidates bots in unloaded chunks. */
public final class BotGeneration extends SavedData {
    private static final Codec<BotGeneration> CODEC = Codec.LONG.optionalFieldOf("generation", 0L)
            .xmap(BotGeneration::new, BotGeneration::value).codec();
    private static final SavedDataType<BotGeneration> TYPE = new SavedDataType<>(
            Identifier.fromNamespaceAndPath(BotSteveTogether.MOD_ID, "bot_generation"),
            BotGeneration::new, CODEC, net.minecraft.util.datafix.DataFixTypes.SAVED_DATA_COMMAND_STORAGE);
    private long generation;
    private BotGeneration() { this(0L); }
    private BotGeneration(long generation) { this.generation = generation; }
    public static BotGeneration get(MinecraftServer server) { return server.getDataStorage().computeIfAbsent(TYPE); }
    public long value() { return generation; }
    public void advance() { generation = Math.addExact(generation, 1); setDirty(); }
}
