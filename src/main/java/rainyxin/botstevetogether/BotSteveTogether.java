package rainyxin.botstevetogether;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.server.level.TicketType;
import rainyxin.botstevetogether.entity.BotSteve;

public final class BotSteveTogether implements ModInitializer {
    public static final String MOD_ID = "botstevetogether";
    public static final TicketType BOT_TICKET = Registry.register(BuiltInRegistries.TICKET_TYPE,
            Identifier.fromNamespaceAndPath(MOD_ID, "bot_activity"),
            new TicketType(100, TicketType.FLAG_PERSIST | TicketType.FLAG_LOADING | TicketType.FLAG_SIMULATION
                    | TicketType.FLAG_KEEP_DIMENSION_ACTIVE | TicketType.FLAG_CAN_EXPIRE_IF_UNLOADED));
    private static final ResourceKey<EntityType<?>> BOT_KEY = ResourceKey.create(Registries.ENTITY_TYPE,
            Identifier.fromNamespaceAndPath(MOD_ID, "bot_steve"));
    public static final EntityType<BotSteve> BOT = Registry.register(BuiltInRegistries.ENTITY_TYPE, BOT_KEY,
            EntityType.Builder.of(BotSteve::new, MobCategory.CREATURE).sized(0.6f, 1.8f)
                    .eyeHeight(1.62f).clientTrackingRange(10).build(BOT_KEY));

    @Override public void onInitialize() {
        FabricDefaultAttributeRegistry.register(BOT, BotSteve.attributes());
        BotCommands.register();
    }
}
