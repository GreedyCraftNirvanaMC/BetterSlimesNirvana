package com.gctn.betterslimesnirvana.client;

import com.gctn.betterslimesnirvana.BetterSlimesNirvana;
import com.gctn.betterslimesnirvana.SlimeContent;
import com.gctn.betterslimesnirvana.SlimeKind;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.SlimeRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.monster.Slime;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;

@Mod(value = BetterSlimesNirvana.MOD_ID, dist = Dist.CLIENT)
public final class SlimeClient {
    public SlimeClient(IEventBus modBus, ModContainer container) {
        modBus.addListener(SlimeClient::registerRenderers);
        modBus.addListener(SlimeClient::registerLayers);
        container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
    }

    private static void registerLayers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(RegaliaModels.CROWN, RegaliaModels::crown);
        event.registerLayerDefinition(RegaliaModels.HELM, RegaliaModels::helm);
    }

    private static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        for (SlimeKind kind : SlimeKind.values()) {
            event.registerEntityRenderer(SlimeContent.type(kind), context -> new VariantRenderer(context, kind));
        }
    }

    private static final class VariantRenderer extends SlimeRenderer {
        private final ResourceLocation texture;
        private final boolean luminous;

        VariantRenderer(EntityRendererProvider.Context context, SlimeKind kind) {
            super(context);
            texture = SlimeTexture.register(context.getEntityRenderDispatcher().textureManager, kind);
            luminous = kind == SlimeKind.SPECTRAL || kind == SlimeKind.HAUNTED;
            if (kind == SlimeKind.KING || kind == SlimeKind.KNIGHT) {
                addLayer(new RegaliaLayer(this, context, kind == SlimeKind.KING ? RegaliaModels.CROWN : RegaliaModels.HELM));
            }
        }

        @Override
        public ResourceLocation getTextureLocation(Slime slime) {
            return texture;
        }

        @Override
        protected int getBlockLightLevel(Slime slime, BlockPos pos) {
            int ambient = super.getBlockLightLevel(slime, pos);
            return luminous ? Math.max(ambient, 9) : ambient;
        }
    }
}
