package com.gctn.betterslimesnirvana.client;

import com.gctn.betterslimesnirvana.BetterSlimesNirvana;
import com.gctn.betterslimesnirvana.SlimeKind;
import com.mojang.blaze3d.platform.NativeImage;
import java.io.IOException;
import net.minecraft.client.renderer.texture.SimpleTexture;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.FastColor.ABGR32;
import net.minecraft.util.FastColor.ARGB32;

final class SlimeTexture extends SimpleTexture {
    private static final ResourceLocation BASE = ResourceLocation.withDefaultNamespace("textures/entity/slime/slime.png");
    private static final int VANILLA_SHELL_ALPHA = 180;
    private final int tint;

    private SlimeTexture(ResourceLocation details, int color) {
        super(details);
        tint = ARGB32.opaque(color);
    }

    static ResourceLocation register(TextureManager manager, SlimeKind kind) {
        ResourceLocation id = BetterSlimesNirvana.id("textures/entity/" + kind.id + ".png");
        // 资源重载时 TextureManager 会重建已登记的纹理。渲染器也会重建，避免把同一份图再上传一次。
        if (!(manager.getTexture(id, null) instanceof SlimeTexture)) {
            manager.register(id, new SlimeTexture(id, kind.shellColor));
        }
        return id;
    }

    @Override
    protected TextureImage getTextureImage(ResourceManager resources) {
        // 只在客户端加载资源时着色，沿用玩家资源包的明暗、透明度与过滤设置。原版图片不写入磁盘。
        try (TextureImage source = TextureImage.load(resources, BASE);
                TextureImage details = super.getTextureImage(resources)) {
            NativeImage result = compose(source.getImage(), details.getImage());
            return new TextureImage(source.getTextureMetadata(), result);
        } catch (IOException error) {
            return new TextureImage(error);
        }
    }

    private NativeImage compose(NativeImage base, NativeImage details) {
        // 128×64 的装饰与原版 64×32 共用 UV。取较大的分辨率并按最近邻采样，兼容高清资源包。
        int width = Math.max(base.getWidth(), details.getWidth());
        int height = Math.max(base.getHeight(), details.getHeight());
        NativeImage result = new NativeImage(width, height, false);
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int pixel = base.getPixelRGBA(x * base.getWidth() / width, y * base.getHeight() / height);
                int accent = details.getPixelRGBA(x * details.getWidth() / width, y * details.getHeight() / height);
                boolean shell = x < width / 2 && y < height / 2;
                result.setPixelRGBA(x, y, colorize(pixel, accent, shell));
            }
        }
        return result;
    }

    private int colorize(int pixel, int accent, boolean shell) {
        // 直接乘绿色会让红、蓝等颜色发黑。以原版亮部的明度为色板基准，保留更亮的反光。
        int value = Math.max(ABGR32.green(pixel), Math.max(ABGR32.red(pixel), ABGR32.blue(pixel)));
        int shaded = value <= 192 ? ARGB32.lerp(value / 192.0F, 0xFF000000, tint)
                : ARGB32.lerp((value - 192) / 63.0F, tint, 0xFFFFFFFF);
        int opacity = ABGR32.alpha(accent);
        int rgb = ARGB32.lerp(opacity / 255.0F, shaded, ABGR32.fromArgb32(accent));
        // 中央薄膜在原版与手绘透明度之间取中值，既能看清眼睛，也保留原版外层的深浅斑纹。
        // 边框、高光、花瓣等更实的区域沿用绘制值，再按资源包实际的透明通道缩放。
        int alpha = ABGR32.alpha(pixel);
        if (shell) {
            int mask = Math.max(opacity, (VANILLA_SHELL_ALPHA + opacity) / 2);
            alpha = Math.min(255, Math.round((float) alpha * mask / VANILLA_SHELL_ALPHA));
        }
        return ABGR32.color(alpha, ABGR32.fromArgb32(rgb));
    }
}
