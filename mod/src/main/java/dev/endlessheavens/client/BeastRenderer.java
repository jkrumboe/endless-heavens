package dev.endlessheavens.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.endlessheavens.EndlessHeavens;
import dev.endlessheavens.client.model.BeastModel;
import dev.endlessheavens.entity.SpiritBeast;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

class BeastRenderer extends MobRenderer<SpiritBeast, BeastModel> {
    private final ResourceLocation texture;

    BeastRenderer(EntityRendererProvider.Context context, SpiritBeast.Kind kind) {
        super(context, new BeastModel(context.bakeLayer(BeastModel.layer(kind)), kind), 0.6F);
        texture = EndlessHeavens.id("textures/entity/" + kind.id() + ".png");
    }

    @Override
    public ResourceLocation getTextureLocation(SpiritBeast beast) { return texture; }

    /** Stronger beasts are visibly bigger. */
    @Override
    protected void scale(SpiritBeast beast, PoseStack pose, float partialTick) {
        float size = (1 + 0.15F * beast.getRealm().ordinal()) * (beast.kind() == SpiritBeast.Kind.CLOUD_KUN || beast.kind().isDivine() ? 1.5F : 1);
        pose.scale(size, size, size);
    }
}
