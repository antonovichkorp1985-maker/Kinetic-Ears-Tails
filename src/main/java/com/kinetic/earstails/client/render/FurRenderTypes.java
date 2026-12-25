package com.kinetic.earstails.client.render;

import com.kinetic.earstails.client.FurClientOptions;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;

/** Depth testing remains on, but the experimental mode does not write depth. */
final class FurRenderTypes extends RenderType {
    private FurRenderTypes(String n,VertexFormat f,VertexFormat.Mode m,int s,boolean a,boolean sort,Runnable on,Runnable off) {super(n,f,m,s,a,sort,on,off);}
    private static final ResourceLocation WHITE = ResourceLocation.fromNamespaceAndPath("faradayears", "textures/entity/natural_ears_white.png");
    private static final RenderType COLOR_ONLY = create("faradayears_fur_color_only", DefaultVertexFormat.NEW_ENTITY, VertexFormat.Mode.QUADS, 256, false, false,
        CompositeState.builder().setShaderState(RENDERTYPE_ENTITY_CUTOUT_NO_CULL_SHADER)
            .setTextureState(new TextureStateShard(WHITE,false,false)).setTransparencyState(NO_TRANSPARENCY)
            .setCullState(NO_CULL).setLightmapState(LIGHTMAP).setOverlayState(OVERLAY)
            .setDepthTestState(LEQUAL_DEPTH_TEST).setWriteMaskState(COLOR_WRITE).createCompositeState(false));
    static RenderType get() {return FurClientOptions.depthWrite() ? RenderType.entityCutoutNoCull(WHITE) : COLOR_ONLY;}
}
