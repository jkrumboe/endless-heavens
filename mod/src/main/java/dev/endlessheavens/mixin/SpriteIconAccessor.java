package dev.endlessheavens.mixin;

import net.minecraft.client.gui.components.SpriteIconButton;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(SpriteIconButton.class)
public interface SpriteIconAccessor {
    @Accessor("sprite")
    ResourceLocation endlessheavens$sprite();
    @Accessor("spriteWidth")
    int endlessheavens$width();
    @Accessor("spriteHeight")
    int endlessheavens$height();
}
