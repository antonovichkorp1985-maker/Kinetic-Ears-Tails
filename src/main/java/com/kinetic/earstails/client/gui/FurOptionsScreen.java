package com.kinetic.earstails.client.gui;

import com.kinetic.earstails.client.FurClientOptions;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Graphics-only settings apply to this client, not to the networked player data. */
public final class FurOptionsScreen extends Screen {
    private final Screen parent;
    public FurOptionsScreen(Screen parent) {super(Component.translatable("gui.faradayears.fur.title"));this.parent=parent;}
    private static Component state(boolean v) {return Component.translatable(v ? "gui.faradayears.on" : "gui.faradayears.off");}
    private static Component toggleLabel() {return Component.translatable("gui.faradayears.fur.enabled",state(FurClientOptions.enabled()));}
    private static Component lateLabel() {return Component.translatable("gui.faradayears.fur.late",state(FurClientOptions.lateRendering()));}
    private static Component depthLabel() {return Component.translatable("gui.faradayears.fur.depth",state(FurClientOptions.depthWrite()));}
    private static Component styleLabel() {return Component.translatable("gui.faradayears.fur.style",Component.translatable(FurClientOptions.realisticStyle() ? "gui.faradayears.fur.style.realistic" : "gui.faradayears.fur.style.fluffy"));}
    private int rowHeight() {return Math.min(20,Math.max(10,(height-50)/6));}
    private int panelTop() {return Math.max(18,(height-(rowHeight()*6+20))/2);}
    @Override protected void init() {
        super.init();int w=Math.min(230,Math.max(40,width-24)),x=(width-w)/2,y=panelTop(),h=rowHeight(),step=h+4;
        Component label=toggleLabel();
        addRenderableWidget(Button.builder(label,b -> {FurClientOptions.setEnabled(!FurClientOptions.enabled());b.setMessage(toggleLabel());}).bounds(x,y,w,h).build());
        addRenderableWidget(Button.builder(styleLabel(),b -> {FurClientOptions.setRealisticStyle(!FurClientOptions.realisticStyle());b.setMessage(styleLabel());}).bounds(x,y+step,w,h).build());
        addRenderableWidget(new AbstractSliderButton(x,y+2*step,w,h,Component.empty(),FurClientOptions.density()/100.0D) {
            {updateMessage();}
            @Override protected void updateMessage() {setMessage(Component.translatable("gui.faradayears.fur.density",(int)Math.round(value*100.0D)));}
            @Override protected void applyValue() {FurClientOptions.setDensity((int)Math.round(value*100.0D));}
        });
        addRenderableWidget(Button.builder(depthLabel(),b -> {FurClientOptions.setDepthWrite(!FurClientOptions.depthWrite());b.setMessage(depthLabel());}).bounds(x,y+3*step,w,h).build());
        addRenderableWidget(Button.builder(lateLabel(),b -> {FurClientOptions.setLateRendering(!FurClientOptions.lateRendering());b.setMessage(lateLabel());}).bounds(x,y+4*step,w,h).build());
        addRenderableWidget(Button.builder(Component.translatable("gui.done"),b -> onClose()).bounds(x,y+5*step,w,h).build());
    }
    @Override public void onClose() {FurClientOptions.save();minecraft.setScreen(parent);}
    @Override public void removed() {FurClientOptions.save();super.removed();}
    @Override public void render(net.minecraft.client.gui.GuiGraphics g,int mx,int my,float partial) {
        renderBackground(g,mx,my,partial);g.drawCenteredString(font,title,width/2,Math.max(3,panelTop()-14),0xFFFFFF);super.render(g,mx,my,partial);
    }
    @Override public boolean isPauseScreen(){return false;}
}
