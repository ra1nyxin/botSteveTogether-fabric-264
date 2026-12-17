package rainyxin.botstevetogether.client;

import net.fabricmc.api.ClientModInitializer;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.ArmorModelSet;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.core.Registry;
import net.minecraft.resources.Identifier;
import rainyxin.botstevetogether.BotSteveTogether;
import rainyxin.botstevetogether.entity.BotSteve;

public final class BotSteveClient implements ClientModInitializer {
    @Override public void onInitializeClient() {
        EntityRendererProvider<BotSteve> provider = Renderer::new;
        Registry.register(BuiltInClientRegistries.ENTITY_RENDERER,
                Identifier.fromNamespaceAndPath(BotSteveTogether.MOD_ID, "bot_steve"), provider);
    }

    private static final class Renderer extends HumanoidMobRenderer<BotSteve, HumanoidRenderState, HumanoidModel<HumanoidRenderState>> {
        private static final Identifier TEXTURE = Identifier.withDefaultNamespace("textures/entity/player/wide/steve.png");
        Renderer(EntityRendererProvider.Context context) {
            super(context, new HumanoidModel<>(context.bakeLayer(ModelLayers.PLAYER)), 0.5f);
            addLayer(new HumanoidArmorLayer<>(this,
                    ArmorModelSet.bake(ModelLayers.PLAYER_ARMOR, context.getModelSet(), HumanoidModel::new),
                    context.getEquipmentRenderer()));
        }
        @Override public HumanoidRenderState createRenderState() { return new HumanoidRenderState(); }
        @Override public Identifier getTextureLocation(HumanoidRenderState state) { return TEXTURE; }
    }
}
