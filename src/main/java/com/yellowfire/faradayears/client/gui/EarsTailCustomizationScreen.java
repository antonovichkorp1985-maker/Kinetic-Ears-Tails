package com.yellowfire.faradayears.client.gui;

import com.yellowfire.faradayears.capability.PlayerEarsTailData;
import com.yellowfire.faradayears.util.Texts;
import com.yellowfire.faradayears.capability.PlayerEarsTailProvider;
import com.yellowfire.faradayears.client.model.FaradayEarsModel;
import com.yellowfire.faradayears.client.render.ProceduralTailRenderer;
import com.yellowfire.faradayears.physics.TailPhysicsEngine;
import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.util.Mth;
import org.lwjgl.glfw.GLFW;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;

/**
 * Customization Screen (`v29-blender-orbit-camera`).
 * Features a clean Orbit Camera inside the 3D preview box:
 * - `ЛКМ (Left Click Drag)`: Smooth Pitch & Yaw rotation (`1:1 with mouse`).
 * - `ПКМ (Right Click Drag)` / `Scroll Wheel`: Roll tilt & Zoom (`15.0 to 150.0`).
 * - `СКМ (Middle Click)` / `Shift + ЛКМ`: Pan character position (`offsetX, offsetY`).
 */
public class EarsTailCustomizationScreen extends Screen {
    private static final class CompatButton extends Button {
        private CompatButton(int x, int y, int width, int height, Component message, OnPress onPress) {
            super(x, y, width, height, message, onPress, DEFAULT_NARRATION);
        }
    }
    private final PlayerEarsTailData localData = new PlayerEarsTailData();
    // * 2.1.5.1: пока экран открыт и есть несохранённые правки, клиент игнорирует
    //   собственную серверную синхронизацию, чтобы сервер не перетирал изменения.
    private static volatile boolean guiDirty = false;
    private boolean syncPending = false;
    private int syncCooldown = 0;
    public static boolean hasUnsavedChanges() { return guiDirty; }
    private int activeTab = 0; // 0 = Пресеты, 1 = Ушки, 2 = Хвост, 3 = Текстура
    private int presetPage = 0;
    private int tailCatalogPage = 0;
    private int earCatalogPage = 0;
    private final TailPhysicsEngine.TailChainInstance[] catalogModels = new TailPhysicsEngine.TailChainInstance[4];

    private TextureCanvasWidget canvasWidget;
    private boolean localDataLoaded = false;
    private boolean widgetRebuildRequested = false;
    private float playerPreviewRotation = -35.0f; // Yaw
    private float previewPitch = 10.0f;           // Pitch
    private float previewRoll = 0.0f;             // Roll
    private float previewScale = 56.0f;           // Zoom
    private float previewOffsetX = 0.0f;          // Screen X offset
    private float previewOffsetY = 0.0f;          // Screen Y offset

    public EarsTailCustomizationScreen() {
        super(Texts.tc("key.categories.faradayears"));
        guiDirty = false; // a new screen starts a new draft, even after a disconnect
    }

    @Override
    protected void init() {
        super.init();
        this.clearWidgets();
        if (!localDataLoaded && Minecraft.getInstance().player != null) {
            Minecraft.getInstance().player.getCapability(PlayerEarsTailProvider.EARS_TAIL_DATA).ifPresent(localData::copyFrom);
            localDataLoaded = true;
        }

        int panelLeft = width / 2 - 25;
        int topPos = 42;
        int btnWidth = 195;
        // Separate local graphics page, outside the densely populated tail controls.
        addRenderableWidget(Button.builder(Component.translatable("gui.faradayears.fur.button"), b -> Minecraft.getInstance().setScreen(new FurOptionsScreen(this))).bounds(15, 6, Math.max(45, Math.min(105, width/2-65)), 20).build());


        addRenderableWidget(new CompatButton(panelLeft - 18, 16, 42, 20, Texts.tc("gui.faradayears.tab.presets"), b -> switchTab(0)));
        addRenderableWidget(new CompatButton(panelLeft + 26, 16, 38, 20, Texts.tc("gui.faradayears.tab.ears"), b -> switchTab(1)));
        addRenderableWidget(new CompatButton(panelLeft + 66, 16, 42, 20, Texts.tc("gui.faradayears.tab.tail"), b -> switchTab(2)));
        // Body customization is disabled; retained legacy code is not exposed.
        // addRenderableWidget(new CompatButton(panelLeft + 110, 16, 46, 20, Texts.tc("gui.faradayears.tab.body"), b -> switchTab(4)));
// PROTOTYPE DISABLED:         addRenderableWidget(new CompatButton(panelLeft + 158, 16, 50, 20, Texts.tc("gui.faradayears.tab.pouch"), b -> switchTab(5)));

        if (activeTab == 0) {
            int half=(btnWidth-4)/2;
            if (presetPage == 0) {
                addRenderableWidget(new CompatButton(panelLeft, topPos + 0, half, 20, Texts.tc("gui.faradayears.animal.faraday"), b -> { localData.applyEmberTuftPreset(); applyLiveUpdate(); requestWidgetRebuild(); }));
                addRenderableWidget(new CompatButton(panelLeft + half + 4, topPos + 0, half, 20, Texts.tc("gui.faradayears.animal.fox"), b -> { localData.applyFoxPreset(); applyLiveUpdate(); requestWidgetRebuild(); }));
                addRenderableWidget(new CompatButton(panelLeft, topPos + 22, half, 20, Texts.tc("gui.faradayears.animal.wolf"), b -> { localData.applyWolfPreset(); applyLiveUpdate(); requestWidgetRebuild(); }));
                addRenderableWidget(new CompatButton(panelLeft + half + 4, topPos + 22, half, 20, Texts.tc("gui.faradayears.animal.bunny"), b -> { localData.applyBunnyPreset(); applyLiveUpdate(); requestWidgetRebuild(); }));
                addRenderableWidget(new CompatButton(panelLeft, topPos + 44, half, 20, Texts.tc("gui.faradayears.animal.tiger"), b -> { localData.applyTigerPreset(); applyLiveUpdate(); requestWidgetRebuild(); }));
                addRenderableWidget(new CompatButton(panelLeft + half + 4, topPos + 44, half, 20, Texts.tc("gui.faradayears.animal.white_tiger"), b -> { localData.applyWhiteTigerPreset(); applyLiveUpdate(); requestWidgetRebuild(); }));
                addRenderableWidget(new CompatButton(panelLeft, topPos + 66, half, 20, Texts.tc("gui.faradayears.animal.cat"), b -> { localData.applyCatPreset(); applyLiveUpdate(); requestWidgetRebuild(); }));
                addRenderableWidget(new CompatButton(panelLeft + half + 4, topPos + 66, half, 20, Texts.tc("gui.faradayears.animal.kitsune"), b -> { localData.applyKitsunePreset(); applyLiveUpdate(); requestWidgetRebuild(); }));
            }
            if (presetPage == 1) {
                addRenderableWidget(new CompatButton(panelLeft, topPos + 0, half, 20, Texts.tc("gui.faradayears.animal.deer"), b -> { localData.applyAnimalPreset(6); applyLiveUpdate(); requestWidgetRebuild(); }));
                addRenderableWidget(new CompatButton(panelLeft + half + 4, topPos + 0, half, 20, Texts.tc("gui.faradayears.animal.horse"), b -> { localData.applyAnimalPreset(7); applyLiveUpdate(); requestWidgetRebuild(); }));
                addRenderableWidget(new CompatButton(panelLeft, topPos + 22, half, 20, Texts.tc("gui.faradayears.animal.bear"), b -> { localData.applyAnimalPreset(8); applyLiveUpdate(); requestWidgetRebuild(); }));
                addRenderableWidget(new CompatButton(panelLeft + half + 4, topPos + 22, half, 20, Texts.tc("gui.faradayears.animal.raccoon"), b -> { localData.applyAnimalPreset(9); applyLiveUpdate(); requestWidgetRebuild(); }));
                addRenderableWidget(new CompatButton(panelLeft, topPos + 44, half, 20, Texts.tc("gui.faradayears.animal.squirrel"), b -> { localData.applyAnimalPreset(10); applyLiveUpdate(); requestWidgetRebuild(); }));
                addRenderableWidget(new CompatButton(panelLeft + half + 4, topPos + 44, half, 20, Texts.tc("gui.faradayears.animal.dog"), b -> { localData.applyAnimalPreset(11); applyLiveUpdate(); requestWidgetRebuild(); }));
                addRenderableWidget(new CompatButton(panelLeft, topPos + 66, half, 20, Texts.tc("gui.faradayears.animal.cow"), b -> { localData.applyAnimalPreset(12); applyLiveUpdate(); requestWidgetRebuild(); }));
                addRenderableWidget(new CompatButton(panelLeft + half + 4, topPos + 66, half, 20, Texts.tc("gui.faradayears.animal.goat"), b -> { localData.applyAnimalPreset(13); applyLiveUpdate(); requestWidgetRebuild(); }));
            }
            if (presetPage == 2) {
                addRenderableWidget(new CompatButton(panelLeft, topPos + 0, half, 20, Texts.tc("gui.faradayears.animal.sheep"), b -> { localData.applyAnimalPreset(14); applyLiveUpdate(); requestWidgetRebuild(); }));
                addRenderableWidget(new CompatButton(panelLeft + half + 4, topPos + 0, half, 20, Texts.tc("gui.faradayears.animal.pig"), b -> { localData.applyAnimalPreset(15); applyLiveUpdate(); requestWidgetRebuild(); }));
                addRenderableWidget(new CompatButton(panelLeft, topPos + 22, half, 20, Texts.tc("gui.faradayears.animal.lion"), b -> { localData.applyAnimalPreset(16); applyLiveUpdate(); requestWidgetRebuild(); }));
                addRenderableWidget(new CompatButton(panelLeft + half + 4, topPos + 22, half, 20, Texts.tc("gui.faradayears.animal.panda"), b -> { localData.applyAnimalPreset(17); applyLiveUpdate(); requestWidgetRebuild(); }));
                addRenderableWidget(new CompatButton(panelLeft, topPos + 44, half, 20, Texts.tc("gui.faradayears.animal.otter"), b -> { localData.applyAnimalPreset(18); applyLiveUpdate(); requestWidgetRebuild(); }));
                addRenderableWidget(new CompatButton(panelLeft + half + 4, topPos + 44, half, 20, Texts.tc("gui.faradayears.animal.mouse"), b -> { localData.applyAnimalPreset(19); applyLiveUpdate(); requestWidgetRebuild(); }));
                addRenderableWidget(new CompatButton(panelLeft, topPos + 66, half, 20, Texts.tc("gui.faradayears.animal.beaver"), b -> { localData.applyAnimalPreset(20); applyLiveUpdate(); requestWidgetRebuild(); }));
                addRenderableWidget(new CompatButton(panelLeft + half + 4, topPos + 66, half, 20, Texts.tc("gui.faradayears.animal.boar"), b -> { localData.applyAnimalPreset(21); applyLiveUpdate(); requestWidgetRebuild(); }));
            }
            addRenderableWidget(new CompatButton(panelLeft, topPos+90, half, 20, Component.literal("< " + (presetPage+1) + "/3"), b -> { presetPage=(presetPage+2)%3; requestWidgetRebuild(); }));
            addRenderableWidget(new CompatButton(panelLeft+half+4, topPos+90, half, 20, Component.literal((presetPage+1) + "/3 >"), b -> { presetPage=(presetPage+1)%3; requestWidgetRebuild(); }));
            addRenderableWidget(new CompatButton(panelLeft, topPos+114, half, 20, Component.translatable("gui.faradayears.ear_catalog.open"), b -> switchTab(7)));
            addRenderableWidget(new CompatButton(panelLeft+half+4, topPos+114, half, 20, Component.translatable("gui.faradayears.catalog.open"), b -> switchTab(6)));
        } else if (activeTab == 6) {
            // The first entry follows the old preset, then stable tail profile IDs.
            int rows=catalogRows(), total=com.yellowfire.faradayears.appearance.AppearancePartCatalog.tailCount()+1;
            int pages=(total+rows-1)/rows;
            tailCatalogPage=Math.max(0,Math.min(pages-1,tailCatalogPage));
            for(int row=0;row<rows;row++) {
                final int shape=tailCatalogPage*rows+row-1;
                if(shape>=total-1)break;
                String key=shape<0 ? "gui.faradayears.catalog.follow" : "gui.faradayears.catalog.shape."+com.yellowfire.faradayears.appearance.AppearancePartCatalog.tailName(shape);
                String name=Component.translatable(key).getString();
                boolean selected=localData.getTailShapeOverride()==shape;
                addRenderableWidget(new CompatButton(panelLeft, topPos+row*48, btnWidth, 46, Component.literal("           " + name + (selected ? "  *" : "")), b -> { localData.selectTailShape(shape); applyLiveUpdate(); requestWidgetRebuild(); }));
            }
            int controlsY=topPos+rows*48;
            addRenderableWidget(new CompatButton(panelLeft, controlsY, 95, 18, Component.literal("< " + (tailCatalogPage+1) + "/" + pages), b -> { tailCatalogPage=(tailCatalogPage+pages-1)%pages; requestWidgetRebuild(); }));
            addRenderableWidget(new CompatButton(panelLeft+100, controlsY, 95, 18, Component.literal((tailCatalogPage+1) + "/" + pages + " >"), b -> { tailCatalogPage=(tailCatalogPage+1)%pages; requestWidgetRebuild(); }));
            addRenderableWidget(new CompatButton(panelLeft, controlsY+20, 195, 18, Component.translatable("gui.faradayears.catalog.pattern", Component.translatable("gui.faradayears.catalog.pattern."+(localData.getTailPatternOverride()+1))), b -> { localData.setTailPatternOverride(localData.getTailPatternOverride()>=2 ? -1 : localData.getTailPatternOverride()+1); applyLiveUpdate(); requestWidgetRebuild(); }));
            addRenderableWidget(new CompatButton(panelLeft, controlsY+40, 95, 18, Component.translatable("gui.faradayears.catalog.base"), b -> { localData.setTailColorPrimary(nextCatalogColor(localData.getTailColorPrimary())); applyLiveUpdate(); requestWidgetRebuild(); }));
            addRenderableWidget(new CompatButton(panelLeft+100, controlsY+40, 95, 18, Component.translatable("gui.faradayears.catalog.tip"), b -> { localData.setTailColorSecondary(nextCatalogColor(localData.getTailColorSecondary())); applyLiveUpdate(); requestWidgetRebuild(); }));
        } else if (activeTab == 7) {
            int rows=catalogRows(), pages=(16+rows-1)/rows;
            earCatalogPage=Math.max(0,Math.min(pages-1,earCatalogPage));
            for(int row=0;row<rows;row++) {
                final int shape=earCatalogPage*rows+row;
                if(shape>=16)break;
                String name=getEarShapeName(shape);
                if(font.width(name)>104)name=font.plainSubstrByWidth(name,94)+"…";
                boolean selected=localData.getEarShape()==shape;
                addRenderableWidget(new CompatButton(panelLeft, topPos+row*48, btnWidth, 46, Component.literal("           " + name + (selected ? "  *" : "")), b -> { localData.setEarShape(shape); applyLiveUpdate(); requestWidgetRebuild(); }));
            }
            int cy=topPos+rows*48;
            addRenderableWidget(new CompatButton(panelLeft, cy, 95, 18, Component.literal("< " + (earCatalogPage+1) + "/" + pages), b -> { earCatalogPage=(earCatalogPage+pages-1)%pages; requestWidgetRebuild(); }));
            addRenderableWidget(new CompatButton(panelLeft+100, cy, 95, 18, Component.literal((earCatalogPage+1) + "/" + pages + " >"), b -> { earCatalogPage=(earCatalogPage+1)%pages; requestWidgetRebuild(); }));
            addRenderableWidget(new CompatButton(panelLeft, cy+20, 195, 18, Component.translatable("gui.faradayears.ear_catalog.back"), b -> { switchTab(1); }));
            addRenderableWidget(new CompatButton(panelLeft, cy+40, 95, 18, Component.translatable("gui.faradayears.ear_catalog.outer"), b -> { localData.setEarColorPrimary(nextCatalogColor(localData.getEarColorPrimary())); applyLiveUpdate(); requestWidgetRebuild(); }));
            addRenderableWidget(new CompatButton(panelLeft+100, cy+40, 95, 18, Component.translatable("gui.faradayears.ear_catalog.inner"), b -> { localData.setEarColorSecondary(nextCatalogColor(localData.getEarColorSecondary())); applyLiveUpdate(); requestWidgetRebuild(); }));
        } else if (activeTab == 1) {
            addRenderableWidget(new CompatButton(panelLeft, topPos, btnWidth, 20, Component.literal(Texts.tr("gui.faradayears.ears.show", (localData.isShowEars() ? Texts.tr("gui.faradayears.on") : Texts.tr("gui.faradayears.off")))), b -> {
                localData.setShowEars(!localData.isShowEars());
                b.setMessage(Component.literal(Texts.tr("gui.faradayears.ears.show", (localData.isShowEars() ? Texts.tr("gui.faradayears.on") : Texts.tr("gui.faradayears.off")))));
                applyLiveUpdate();
            }));

            addRenderableWidget(new CompatButton(panelLeft, topPos+22, btnWidth, 20, Component.translatable("gui.faradayears.ear_catalog.open"), b -> switchTab(7)));

            addRenderableWidget(new CustomSlider(panelLeft, topPos + 46, btnWidth, 18, Texts.tr("gui.faradayears.extra.ear.span_z"), -45.0f, 45.0f, localData.getEarRotZ(), val -> { localData.setEarRotZ(val); applyLiveUpdate(); }));
            addRenderableWidget(new CustomSlider(panelLeft, topPos + 66, btnWidth, 18, Texts.tr("gui.faradayears.extra.ear.tilt_x"), -45.0f, 45.0f, localData.getEarRotX(), val -> { localData.setEarRotX(val); applyLiveUpdate(); }));
            addRenderableWidget(new CustomSlider(panelLeft, topPos + 86, btnWidth, 18, Texts.tr("gui.faradayears.extra.ear.rotate_y"), -45.0f, 45.0f, localData.getEarRotY(), val -> { localData.setEarRotY(val); applyLiveUpdate(); }));

            addRenderableWidget(new CustomSlider(panelLeft, topPos + 108, btnWidth, 18, Texts.tr("gui.faradayears.extra.ear.size_x"), 0.5f, 2.0f, localData.getEarScaleX(), val -> { localData.setEarScaleX(val); applyLiveUpdate(); }));
            addRenderableWidget(new CustomSlider(panelLeft, topPos + 128, btnWidth, 18, Texts.tr("gui.faradayears.extra.ear.size_y"), 0.5f, 2.0f, localData.getEarScaleY(), val -> { localData.setEarScaleY(val); applyLiveUpdate(); }));
            addRenderableWidget(new CustomSlider(panelLeft, topPos + 148, btnWidth, 18, Texts.tr("gui.faradayears.extra.ear.size_z"), 0.5f, 2.0f, localData.getEarScaleZ(), val -> { localData.setEarScaleZ(val); applyLiveUpdate(); }));

            addRenderableWidget(new CompatButton(panelLeft, topPos + 170, btnWidth, 18, Texts.tc("gui.faradayears.ears.reset"), b -> {
                localData.resetEarsOnly();
                applyLiveUpdate();
                requestWidgetRebuild();
            }));
        } else if (activeTab == 2) {
            addRenderableWidget(new CompatButton(panelLeft, topPos, btnWidth, 18, Component.literal(Texts.tr("gui.faradayears.tail.show", (localData.isShowTail() ? Texts.tr("gui.faradayears.on") : Texts.tr("gui.faradayears.off")))), b -> {
                localData.setShowTail(!localData.isShowTail());
                b.setMessage(Component.literal(Texts.tr("gui.faradayears.tail.show", (localData.isShowTail() ? Texts.tr("gui.faradayears.on") : Texts.tr("gui.faradayears.off")))));
                applyLiveUpdate();
            }));
            addRenderableWidget(new CompatButton(panelLeft, topPos + 20, btnWidth, 18, Component.literal(Texts.tr("gui.faradayears.tail.count", getTailCountName(localData.getTailCount()))), b -> {
                int[] counts = {10, 1, 2, 3, 5, 7, 9};
                int nextIdx = 0;
                for (int i = 0; i < counts.length; i++) if (localData.getTailCount() == counts[i]) nextIdx = (i + 1) % counts.length;
                localData.setTailCount(counts[nextIdx]);
                b.setMessage(Component.literal(Texts.tr("gui.faradayears.tail.count", getTailCountName(localData.getTailCount()))));
                applyLiveUpdate();
            }));

            addRenderableWidget(new CompatButton(panelLeft, topPos + 40, btnWidth, 18,
                    Component.literal(Texts.tr("gui.faradayears.extra.physics.label", (localData.getTailPhysicsMode() == 1 ? Texts.tr("gui.faradayears.extra.physics.realistic") : Texts.tr("gui.faradayears.extra.physics.classic")))), b -> {
                localData.setTailPhysicsMode(localData.getTailPhysicsMode() == 1 ? 0 : 1);
                b.setMessage(Component.literal(Texts.tr("gui.faradayears.extra.physics.label", (localData.getTailPhysicsMode() == 1 ? Texts.tr("gui.faradayears.extra.physics.realistic") : Texts.tr("gui.faradayears.extra.physics.classic")))));
                applyLiveUpdate();
            }));

            addRenderableWidget(new CustomSlider(panelLeft, topPos + 60, btnWidth, 18, Texts.tr("gui.faradayears.extra.tail.fan_y"), 20.0f, 160.0f, localData.getTailFanSpread(), val -> { localData.setTailFanSpread(val); applyLiveUpdate(); }));

            addRenderableWidget(new CompatButton(panelLeft, topPos + 80, btnWidth, 18, Component.literal(Texts.tr("gui.faradayears.extra.tail.segments", localData.getTailSegments() + " (" + getSegmentsDesc(localData.getTailSegments()) + ")")), b -> {
                localData.setTailSegments(localData.getTailSegments() % 6 + 1);
                b.setMessage(Component.literal(Texts.tr("gui.faradayears.extra.tail.segments", localData.getTailSegments() + " (" + getSegmentsDesc(localData.getTailSegments()) + ")")));
                applyLiveUpdate();
            }));

            addRenderableWidget(new CustomSlider(panelLeft, topPos + 100, btnWidth, 18, Texts.tr("gui.faradayears.extra.tail.segment_len"), 3.0f, 10.0f, localData.getTailSegmentLength(), val -> { localData.setTailSegmentLength(val); applyLiveUpdate(); }));
            addRenderableWidget(new CustomSlider(panelLeft, topPos + 120, btnWidth, 18, Texts.tr("gui.faradayears.extra.tail.taper"), 0.35f, 1.45f, localData.getTailTaper(), val -> { localData.setTailTaper(val); applyLiveUpdate(); }));
            addRenderableWidget(new CustomSlider(panelLeft, topPos + 140, btnWidth, 18, Texts.tr("gui.faradayears.extra.body.width_x"), 0.5f, 2.5f, localData.getTailScaleX(), val -> { localData.setTailScaleX(val); applyLiveUpdate(); }));
            addRenderableWidget(new CustomSlider(panelLeft, topPos + 160, btnWidth, 18, Texts.tr("gui.faradayears.extra.tail.lift_z_y"), -16.0f, 16.0f, localData.getTailRotX(), val -> { localData.setTailRotX(val); applyLiveUpdate(); }));

                        CompatButton wagAxisBtn = new CompatButton(panelLeft, topPos + 200, btnWidth, 18, Component.literal(Texts.tr("gui.faradayears.extra.swing.axis", getWagAxisName(localData.getTailWagAxis()))), b -> {
                localData.setTailWagAxis((localData.getTailWagAxis() + 1) % 3);
                b.setMessage(Component.literal(Texts.tr("gui.faradayears.extra.swing.axis", getWagAxisName(localData.getTailWagAxis()))));
                applyLiveUpdate();
            });
            CustomSlider wagAmpSlider = new CustomSlider(panelLeft, topPos + 220, btnWidth, 18, Texts.tr("gui.faradayears.extra.swing.amplitude"), 0.0f, 45.0f, localData.getTailWagAmplitude(), val -> { localData.setTailWagAmplitude(val); applyLiveUpdate(); });
            CustomSlider wagSpeedSlider = new CustomSlider(panelLeft, topPos + 240, btnWidth, 18, Texts.tr("gui.faradayears.extra.swing.speed"), 0.5f, 5.0f, localData.getTailWagSpeed(), val -> { localData.setTailWagSpeed(val); applyLiveUpdate(); });
            CompatButton wagResetBtn = new CompatButton(panelLeft, topPos + 262, btnWidth, 18, Texts.tc("gui.faradayears.tail.reset"), b -> {
                localData.resetTailOnly();
                applyLiveUpdate();
                requestWidgetRebuild();});
            boolean wagCustomNow = localData.getTailWagMode() == 2;
            wagAxisBtn.visible = wagCustomNow; wagAmpSlider.visible = wagCustomNow; wagSpeedSlider.visible = wagCustomNow;
            CompatButton wagModeBtn = new CompatButton(panelLeft, topPos + 180, btnWidth, 18, Component.literal(Texts.tr("gui.faradayears.behavior", Texts.tr(getWagModeName(localData.getTailWagMode())))), b -> {
                localData.setTailWagMode((localData.getTailWagMode() + 1) % 3);
                b.setMessage(Component.literal(Texts.tr("gui.faradayears.behavior", Texts.tr(getWagModeName(localData.getTailWagMode())))));
                boolean custom = localData.getTailWagMode() == 2;
                wagAxisBtn.visible = custom; wagAmpSlider.visible = custom; wagSpeedSlider.visible = custom;
                applyLiveUpdate();
            });
            addRenderableWidget(wagModeBtn); addRenderableWidget(wagAxisBtn); addRenderableWidget(wagAmpSlider); addRenderableWidget(wagSpeedSlider); addRenderableWidget(wagResetBtn);


        } else if (activeTab == 3) {
            addRenderableWidget(new CompatButton(panelLeft, topPos, btnWidth, 20, Texts.tc("gui.faradayears.extra.btn.download_template"), b -> exportCustom2StripTemplateToDisk(b)));
            addRenderableWidget(new CompatButton(panelLeft, topPos + 22, btnWidth, 20, Texts.tc("gui.faradayears.texture.load"), b -> loadCustomTextureFromDisk(b)));

            canvasWidget = new TextureCanvasWidget(panelLeft, topPos + 46, 100, 100);
            addRenderableWidget(canvasWidget);

            addRenderableWidget(new CompatButton(panelLeft + 106, topPos + 46, 88, 18, Texts.tc("gui.faradayears.color.dark"), b -> canvasWidget.setCurrentColor(0x262220)));
            addRenderableWidget(new CompatButton(panelLeft + 106, topPos + 66, 88, 18, Texts.tc("gui.faradayears.color.orange"), b -> canvasWidget.setCurrentColor(0xEE8C1E)));
            addRenderableWidget(new CompatButton(panelLeft + 106, topPos + 86, 88, 18, Texts.tc("gui.faradayears.color.gold"), b -> canvasWidget.setCurrentColor(0xF1C40F)));
            addRenderableWidget(new CompatButton(panelLeft + 106, topPos + 106, 88, 18, Texts.tc("gui.faradayears.color.red"), b -> canvasWidget.setCurrentColor(0xC44D14)));
            addRenderableWidget(new CompatButton(panelLeft + 106, topPos + 126, 88, 18, Texts.tc("gui.faradayears.color.white"), b -> canvasWidget.setCurrentColor(0xFFFFFF)));
        } else if (false && activeTab == 4) { // Legacy body tab disabled
            addRenderableWidget(new CompatButton(panelLeft, topPos, btnWidth, 20, Component.literal(Texts.tr("gui.faradayears.body.gender", getGenderName(localData.getGender() == 3 ? 2 : localData.getGender() == 1 ? 0 : localData.getGender()))), b -> {
                localData.setGender((localData.getGender() == 2 || localData.getGender() == 3) ? 0 : 2);
                applyLiveUpdate();
                requestWidgetRebuild();
            }));

            /* Chest/hips controls disabled; retained for possible future restoration.
            if (localData.getGender() == 1 || localData.getGender() == 3) {
                addRenderableWidget(new CompatButton(panelLeft, topPos + 22, btnWidth / 2 - 2, 18, Component.literal(Texts.tr("gui.faradayears.body.chest", (localData.isShowChest() ? Texts.tr("gui.faradayears.on") : Texts.tr("gui.faradayears.off")))), b -> {
                    localData.setShowChest(!localData.isShowChest());
                    b.setMessage(Component.literal(Texts.tr("gui.faradayears.body.chest", (localData.isShowChest() ? Texts.tr("gui.faradayears.on") : Texts.tr("gui.faradayears.off")))));
                    applyLiveUpdate();
                }));
                addRenderableWidget(new CompatButton(panelLeft + btnWidth / 2 + 2, topPos + 22, btnWidth / 2 - 2, 18, Component.literal(Texts.tr("gui.faradayears.body.hips", (localData.isShowHips() ? Texts.tr("gui.faradayears.on") : Texts.tr("gui.faradayears.off")))), b -> {
                    localData.setShowHips(!localData.isShowHips());
                    b.setMessage(Component.literal(Texts.tr("gui.faradayears.body.hips", (localData.isShowHips() ? Texts.tr("gui.faradayears.on") : Texts.tr("gui.faradayears.off")))));
                    applyLiveUpdate();
                }));

                addRenderableWidget(new CustomSlider(panelLeft, topPos + 44, btnWidth, 18, Texts.tr("gui.faradayears.extra.chest.size"), 0.5f, 2.0f, localData.getChestScaleZ(), val -> { localData.setChestScaleZ(val); applyLiveUpdate(); }));
                addRenderableWidget(new CustomSlider(panelLeft, topPos + 64, btnWidth, 18, Texts.tr("gui.faradayears.extra.chest.width_x"), 0.5f, 2.0f, localData.getChestScaleX(), val -> { localData.setChestScaleX(val); applyLiveUpdate(); }));
                addRenderableWidget(new CustomSlider(panelLeft, topPos + 84, btnWidth, 18, Texts.tr("gui.faradayears.extra.chest.height_y"), -4.0f, 4.0f, localData.getChestOffsetY(), val -> { localData.setChestOffsetY(val); applyLiveUpdate(); }));

                addRenderableWidget(new CustomSlider(panelLeft, topPos + 104, btnWidth, 18, Texts.tr("gui.faradayears.extra.hips.size"), 0.5f, 2.0f, localData.getHipsScaleZ(), val -> { localData.setHipsScaleZ(val); applyLiveUpdate(); }));
                addRenderableWidget(new CustomSlider(panelLeft, topPos + 124, btnWidth, 18, Texts.tr("gui.faradayears.extra.hips.width_x"), 0.5f, 2.0f, localData.getHipsScaleX(), val -> { localData.setHipsScaleX(val); applyLiveUpdate(); }));
                addRenderableWidget(new CustomSlider(panelLeft, topPos + 144, btnWidth, 18, Texts.tr("gui.faradayears.extra.physics.jiggle"), 0.0f, 2.0f, localData.getBodyJiggleStrength(), val -> { localData.setBodyJiggleStrength(val); applyLiveUpdate(); }));
            }

            */

            if (localData.getGender() == 2 || localData.getGender() == 3) {
                int startY = topPos + 22;
                addRenderableWidget(new CompatButton(panelLeft, startY, btnWidth, 18, Component.literal(Texts.tr("gui.faradayears.body.shoulders", (localData.isShowShoulders() ? Texts.tr("gui.faradayears.on") : Texts.tr("gui.faradayears.off")))), b -> {
                    localData.setShowShoulders(!localData.isShowShoulders());
                    b.setMessage(Component.literal(Texts.tr("gui.faradayears.body.shoulders", (localData.isShowShoulders() ? Texts.tr("gui.faradayears.on") : Texts.tr("gui.faradayears.off")))));
                    applyLiveUpdate();
                }));
                addRenderableWidget(new CustomSlider(panelLeft, startY + 20, btnWidth, 18, Texts.tr("gui.faradayears.extra.body.shoulder_width_x"), 0.8f, 1.8f, localData.getShouldersScaleX(), val -> { localData.setShouldersScaleX(val); applyLiveUpdate(); }));
                addRenderableWidget(new CustomSlider(panelLeft, startY + 40, btnWidth, 18, Texts.tr("gui.faradayears.extra.torso.depth_z"), 0.8f, 1.8f, localData.getShouldersScaleZ(), val -> { localData.setShouldersScaleZ(val); applyLiveUpdate(); }));
            }

            int jumpY = (localData.getGender() == 2 || localData.getGender() == 3) ? topPos + 84 : topPos + 24;
            addRenderableWidget(new CompatButton(panelLeft, jumpY, btnWidth, 18, Texts.tc("gui.faradayears.body.goto_pouch"), b -> switchTab(5)));

            int resetY = jumpY + 22;
            addRenderableWidget(new CompatButton(panelLeft, resetY, btnWidth, 18, Texts.tc("gui.faradayears.body.reset"), b -> {
                localData.resetBodyOnly();
                applyLiveUpdate();
                requestWidgetRebuild();
            }));
        } else if (false && activeTab == 5) { // Legacy pouch tab disabled
            addRenderableWidget(new CompatButton(panelLeft, topPos, btnWidth, 20, Component.literal(Texts.tr("gui.faradayears.pouch.show", (localData.isShowPouch() ? Texts.tr("gui.faradayears.on") : Texts.tr("gui.faradayears.off")))), b -> {
                localData.setShowPouch(!localData.isShowPouch());
                b.setMessage(Component.literal(Texts.tr("gui.faradayears.pouch.show", (localData.isShowPouch() ? Texts.tr("gui.faradayears.on") : Texts.tr("gui.faradayears.off")))));
                applyLiveUpdate();
                requestWidgetRebuild();
            }));

            if (localData.isShowPouch()) {
                addRenderableWidget(new CustomSlider(panelLeft, topPos + 24, btnWidth, 18, Texts.tr("gui.faradayears.extra.pouch.shift_x"), -5.0f, 5.0f, localData.getPouchOffsetX(), val -> { localData.setPouchOffsetX(val); applyLiveUpdate(); }));
                addRenderableWidget(new CustomSlider(panelLeft, topPos + 44, btnWidth, 18, Texts.tr("gui.faradayears.extra.pouch.shift_y"), -6.0f, 6.0f, localData.getPouchOffsetY(), val -> { localData.setPouchOffsetY(val); applyLiveUpdate(); }));
                addRenderableWidget(new CustomSlider(panelLeft, topPos + 64, btnWidth, 18, Texts.tr("gui.faradayears.extra.pouch.shift_z"), -4.0f, 4.0f, localData.getPouchOffsetZ(), val -> { localData.setPouchOffsetZ(val); applyLiveUpdate(); }));

                addRenderableWidget(new CustomSlider(panelLeft, topPos + 88, btnWidth, 18, Texts.tr("gui.faradayears.extra.pouch.width_x"), 0.10f, 0.50f, localData.getPouchScaleX(), val -> { localData.setPouchScaleX(val); applyLiveUpdate(); }));
                addRenderableWidget(new CustomSlider(panelLeft, topPos + 108, btnWidth, 18, Texts.tr("gui.faradayears.extra.pouch.height_y"), 0.10f, 0.50f, localData.getPouchScaleY(), val -> { localData.setPouchScaleY(val); applyLiveUpdate(); }));
                addRenderableWidget(new CustomSlider(panelLeft, topPos + 128, btnWidth, 18, Texts.tr("gui.faradayears.extra.pouch.depth_z"), 0.10f, 0.50f, localData.getPouchScaleZ(), val -> { localData.setPouchScaleZ(val); applyLiveUpdate(); }));

                addRenderableWidget(new CompatButton(panelLeft, topPos + 152, btnWidth, 18, Texts.tc("gui.faradayears.pouch.reset"), b -> {
                    localData.resetPouchOnly();
                    applyLiveUpdate();
                    requestWidgetRebuild();
                }));
            }

            addRenderableWidget(new CompatButton(panelLeft, topPos + (localData.isShowPouch() ? 174 : 26), btnWidth, 18, Texts.tc("gui.faradayears.pouch.goto_body"), b -> switchTab(4)));
        }

        addRenderableWidget(new CompatButton(18, height - 28, (width - 52) / 3, 20, Texts.tc("gui.faradayears.view.reset"), b -> {
            this.playerPreviewRotation = -35.0f;
            this.previewPitch = 10.0f;
            this.previewRoll = 0.0f;
            this.previewScale = 56.0f;
            this.previewOffsetX = 0.0f;
            this.previewOffsetY = 0.0f;
        }));

        addRenderableWidget(new CompatButton(26 + (width - 52) / 3, height - 28, (width - 52) / 3, 20, Texts.tc("gui.faradayears.reset_all"), b -> {
            localData.copyFrom(new PlayerEarsTailData());
            applyLiveUpdate();
            requestWidgetRebuild();
        }));
        addRenderableWidget(new CompatButton(34 + 2 * ((width - 52) / 3), height - 28, (width - 52) / 3, 20, Texts.tc("gui.faradayears.save_close"), b -> {
            onClose();
        }));

        if (canvasWidget != null && activeTab == 3) {
            canvasWidget.importFromBase64(localData.getCustomTextureBase64());
        }
    }

    private String getWagModeName(int mode) {
        return mode == 0 ? "gui.faradayears.behavior.off" : (mode == 1 ? "gui.faradayears.behavior.realistic" : "gui.faradayears.behavior.custom");
    }
    private String getWagAxisName(int axis) {
        return switch (axis) {
            case 0 -> Texts.tr("gui.faradayears.wag.0");
            case 1 -> Texts.tr("gui.faradayears.wag.1");
            case 2 -> Texts.tr("gui.faradayears.wag.2");
            case 3 -> Texts.tr("gui.faradayears.wag.3");
            default -> Texts.tr("gui.faradayears.extra.axis.horizontal");
        };
    }

    private String getEarShapeName(int shape) {
        return switch (shape) {
            case 1 -> Texts.tr("gui.faradayears.ear_shape.1");
            case 2 -> Texts.tr("gui.faradayears.ear_shape.2");
            case 3 -> Texts.tr("gui.faradayears.ear_shape.3");
            case 4 -> Texts.tr("gui.faradayears.ear_shape.4");
            case 5 -> Texts.tr("gui.faradayears.ear_shape.5");
            case 6 -> Texts.tr("gui.faradayears.ear_shape.6");
            case 7 -> Texts.tr("gui.faradayears.ear_shape.7");
            case 8 -> Texts.tr("gui.faradayears.ear_shape.8");
            case 9 -> Texts.tr("gui.faradayears.ear_shape.9");
            case 10 -> Texts.tr("gui.faradayears.ear_shape.10");
            case 11 -> Texts.tr("gui.faradayears.ear_shape.11");
            case 12 -> Texts.tr("gui.faradayears.ear_shape.12");
            case 13 -> Texts.tr("gui.faradayears.ear_shape.13");
            case 14 -> Texts.tr("gui.faradayears.ear_shape.14");
            case 15 -> Texts.tr("gui.faradayears.ear_shape.15");
            default -> Texts.tr("gui.faradayears.ear_shape.0");
        };
    }

    private String getTailCountName(int count) {
        return switch (count) {
            case 10 -> Texts.tr("gui.faradayears.tail_count.10");
            case 1 -> Texts.tr("gui.faradayears.tail_count.1");
            case 2 -> Texts.tr("gui.faradayears.tail_count.2");
            case 3 -> Texts.tr("gui.faradayears.tail_count.3");
            case 5 -> Texts.tr("gui.faradayears.tail_count.5");
            case 7 -> Texts.tr("gui.faradayears.tail_count.7");
            case 9 -> Texts.tr("gui.faradayears.tail_count.9");
            default -> Texts.tr("gui.faradayears.extra.tails.count", count);
        };
    }

    private String getSegmentsDesc(int segs) {
        return switch (segs) {
            case 1 -> Texts.tr("gui.faradayears.segments.1");
            case 2 -> Texts.tr("gui.faradayears.segments.2");
            case 3 -> Texts.tr("gui.faradayears.extra.preset.fire_tufts_pushy");
            case 4 -> Texts.tr("gui.faradayears.segments.4");
            case 5 -> Texts.tr("gui.faradayears.segments.5");
            case 6 -> Texts.tr("gui.faradayears.segments.6");
            default -> Texts.tr("gui.faradayears.extra.preset.fire_tufts");
        };
    }

    private String getGenderName(int gender) {
        return switch (gender) {
            case 1 -> Texts.tr("gui.faradayears.gender.1");
            case 2 -> Texts.tr("gui.faradayears.gender.2");
            case 3 -> Texts.tr("gui.faradayears.gender.3");
            default -> Texts.tr("gui.faradayears.gender.0");
        };
    }

    private int catalogRows() { return Math.max(1,Math.min(4,(height-42-28-80)/48)); }
    private static int nextCatalogColor(int current) {
        int[] colors={0x262220,0xECE8DF,0xC58140,0x8B5A3C,0xB7B0A8,0xDB7927,0xF2D18D,0xB57F81,0x446080,0x5D7E4A};
        for(int i=0;i<colors.length;i++)if(colors[i]==(current&0xFFFFFF))return colors[(i+1)%colors.length];
        return colors[0];
    }

    private void drawEarCatalog(GuiGraphics graphics) {
        int panelLeft=width/2-25,rows=catalogRows();
        graphics.flush();
        for(int row=0;row<rows;row++) {
            int shape=earCatalogPage*rows+row;
            if(shape>=16)break;
            int effective=com.yellowfire.faradayears.physics.EarShapes.effective(shape,localData.getSpeciesProfile());
            float zoom=(float)Math.min(125D,34D/(com.yellowfire.faradayears.physics.EarShapes.height(effective)+(shape==0 ? .08D : 0D)));
            net.minecraft.client.Minecraft mc=net.minecraft.client.Minecraft.getInstance();
            double gs=mc.getWindow().getGuiScale();
            RenderSystem.enableScissor((int)((panelLeft+2)*gs),(int)(mc.getWindow().getHeight()-(42+row*48+46)*gs),(int)(66*gs),(int)(46*gs));
            graphics.pose().pushPose();
            try {
                RenderSystem.clear(org.lwjgl.opengl.GL11.GL_DEPTH_BUFFER_BIT,net.minecraft.client.Minecraft.ON_OSX);
                RenderSystem.enableDepthTest();
                graphics.pose().translate(panelLeft+34,42+row*48+40,150D);
                graphics.pose().scale(zoom,zoom,zoom);
                graphics.pose().mulPose(com.mojang.math.Axis.YP.rotationDegrees(198F));
                net.minecraft.client.renderer.MultiBufferSource.BufferSource buffers=mc.renderBuffers().bufferSource();
                com.mojang.blaze3d.vertex.VertexConsumer out=buffers.getBuffer(net.minecraft.client.renderer.RenderType.entityCutoutNoCull(new net.minecraft.resources.ResourceLocation("faradayears","textures/entity/natural_ears_white.png")));
                com.yellowfire.faradayears.client.render.NaturalEarRenderer.renderCatalogEar(graphics.pose(),out,15728880,localData,shape);
                buffers.endBatch();
            } finally {
                graphics.pose().popPose();
                RenderSystem.disableScissor();
                RenderSystem.disableDepthTest();
                Lighting.setupFor3DItems();
            }
        }
        int cy=42+rows*48+40;
        graphics.fill(panelLeft+5,cy+4,panelLeft+14,cy+14,0xFF000000 | (localData.getEarColorPrimary() & 0xFFFFFF));
        graphics.fill(panelLeft+105,cy+4,panelLeft+114,cy+14,0xFF000000 | (localData.getEarColorSecondary() & 0xFFFFFF));
    }

    private void drawTailCatalog(GuiGraphics graphics) {
        int panelLeft=width/2-25, rows=catalogRows();
        graphics.flush();
        for(int row=0;row<rows;row++) {
            int shape=tailCatalogPage*rows+row-1;
            if(shape>=com.yellowfire.faradayears.appearance.AppearancePartCatalog.tailCount())break;
            PlayerEarsTailData preview=new PlayerEarsTailData();
            preview.copyFrom(localData);
            if(shape>=0)preview.selectTailShape(shape);
            if(catalogModels[row]==null)catalogModels[row]=new TailPhysicsEngine.TailChainInstance();
            int x=panelLeft+28,y=42+row*48+7;
            double nominal=Math.max(.28D,Math.min(.66D,preview.getTailSegmentLength()/16D*1.22D))*Math.max(1,preview.getTailSegments());
            float zoom=(float)Math.min(34D,32D/Math.max(.55D,nominal));
            net.minecraft.client.Minecraft mc=net.minecraft.client.Minecraft.getInstance();
            double gs=mc.getWindow().getGuiScale();
            RenderSystem.enableScissor((int)((panelLeft+2)*gs),(int)(mc.getWindow().getHeight()-(42+row*48+46)*gs),(int)(66*gs),(int)(46*gs));
            graphics.pose().pushPose();
            try {
                RenderSystem.clear(org.lwjgl.opengl.GL11.GL_DEPTH_BUFFER_BIT, net.minecraft.client.Minecraft.ON_OSX);
                RenderSystem.enableDepthTest();
                graphics.pose().translate(x,y,150D);
                graphics.pose().scale(zoom,-zoom,zoom);
                graphics.pose().mulPose(com.mojang.math.Axis.ZP.rotationDegrees(-15.0F));
                graphics.pose().mulPose(com.mojang.math.Axis.XP.rotationDegrees(15.0F));
                net.minecraft.client.renderer.MultiBufferSource.BufferSource buffers=mc.renderBuffers().bufferSource();
                ProceduralTailRenderer.renderCatalogModel(graphics.pose(),buffers,15728880,preview,catalogModels[row]);
                buffers.endBatch();
            } finally {
                graphics.pose().popPose();
                RenderSystem.disableScissor();
                RenderSystem.disableDepthTest();
                Lighting.setupFor3DItems();
            }
        }
        int cy=42+rows*48+40;
        graphics.fill(panelLeft+5,cy+4,panelLeft+14,cy+14,0xFF000000 | (localData.getTailColorPrimary() & 0xFFFFFF));
        graphics.fill(panelLeft+105,cy+4,panelLeft+114,cy+14,0xFF000000 | (localData.getTailColorSecondary() & 0xFFFFFF));
    }

    private void switchTab(int tab) {
        if (this.activeTab != tab) {
            if (this.activeTab == 3 && canvasWidget != null) {
                localData.setCustomTextureBase64(canvasWidget.exportToBase64());
                applyLiveUpdate();
            }
            this.activeTab = tab;
            requestWidgetRebuild();
        }
    }

    private void requestWidgetRebuild() {
        this.widgetRebuildRequested = true;
    }

    @Override
    public void tick() {
        super.tick();
        if (syncCooldown > 0) syncCooldown--;
        if (syncPending && syncCooldown == 0) {
            sendDraftToServer();
            syncCooldown = 5;
        }
        if (widgetRebuildRequested) {
            widgetRebuildRequested = false;
            this.init();
        }
    }

    private void applyLiveUpdate() {
        guiDirty = true;
        syncPending = true;
        if (Minecraft.getInstance().player != null) {
            Minecraft.getInstance().player.getCapability(PlayerEarsTailProvider.EARS_TAIL_DATA).ifPresent(data -> {
                data.copyFrom(localData);
            });
        }
    }

    private void sendDraftToServer() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.getConnection() == null) return;
        mc.player.getCapability(PlayerEarsTailProvider.EARS_TAIL_DATA).ifPresent(data -> {
            data.copyFrom(localData);
            com.yellowfire.faradayears.network.ModPacketHandler.sendToServer(new com.yellowfire.faradayears.network.SyncEarsTailPacket(mc.player.getUUID(), data.saveNBTData()));
            syncPending = false;
        });
    }

    @Override
    public void onClose() {
        if (canvasWidget != null && activeTab == 3) {
            localData.setCustomTextureBase64(canvasWidget.exportToBase64());
            syncPending = true;
        }
        if (syncPending || guiDirty) sendDraftToServer();
        guiDirty = false;
        super.onClose();
    }

    private void exportCustom2StripTemplateToDisk(Button b) {
        try {
            File dir = new File(Minecraft.getInstance().gameDirectory, "kinetic_template.png");
            BufferedImage img = new BufferedImage(64, 64, BufferedImage.TYPE_INT_ARGB);
            java.awt.Graphics2D g = img.createGraphics();

            // 1. ЗОНА УШЕК (Внешний каркас ушей Y = 0..15):
            g.setColor(new java.awt.Color(0xFF262220));
            g.fillRect(0, 0, 64, 16);
            g.setColor(new java.awt.Color(0xFFD84B16));
            g.fillRect(16, 0, 16, 16);
            g.setColor(new java.awt.Color(0xFF4A4D52));
            g.fillRect(32, 0, 16, 16);
            g.setColor(new java.awt.Color(0xFFE6E6E6));
            g.fillRect(48, 0, 16, 16);

            // 2. ЗОНА УШНОЙ РАКОВИНЫ И БАНТИКА (Внутренний мех Y = 16..31):
            g.setColor(new java.awt.Color(0xFFEE8C1E));
            g.fillRect(0, 16, 16, 16);
            g.setColor(new java.awt.Color(0xFFFFFFFF));
            g.fillRect(16, 16, 16, 16);
            g.setColor(new java.awt.Color(0xFFCCCCCC));
            g.fillRect(32, 16, 16, 16);
            g.setColor(new java.awt.Color(0xFFF5F5FF));
            g.fillRect(48, 16, 16, 16); // Бантики ленточного пресета и внутренний мех кролика

            // 3. ЗОНА ХВОСТА (Основная шерсть Y = 32..47, Кончик Y = 48..63):
            g.setColor(new java.awt.Color(0xFF262220));
            g.fillRect(0, 32, 64, 16);
            g.setColor(new java.awt.Color(0xFFC44D14));
            g.fillRect(0, 48, 64, 16);

            // 4. Отрасовка контрастной сетки и понятных подписей прямо на шаблоне:
            g.setColor(java.awt.Color.BLACK);
            g.drawRect(0, 0, 63, 15);
            g.drawRect(0, 16, 63, 15);
            g.drawRect(0, 32, 63, 15);
            g.drawRect(0, 48, 63, 15);

            g.setFont(new java.awt.Font("SansSerif", java.awt.Font.BOLD, 8));
            g.drawString("EARS OUTER", 4, 11);
            g.drawString("EARS INNER / TUFTS", 4, 27);
            g.drawString("BOW", 50, 27);
            g.setColor(java.awt.Color.WHITE);
            g.drawString("TAIL BODY FUR (Y=32..47)", 6, 43);
            g.drawString("TAIL TIP FUR (Y=48..63)", 6, 59);
            g.dispose();

            ImageIO.write(img, "PNG", dir);
            b.setMessage(Texts.tc("gui.faradayears.texture.saved"));
        } catch (Exception e) {
            b.setMessage(Texts.tc("gui.faradayears.texture.save_error"));
        }
    }

    private void loadCustomTextureFromDisk(Button b) {
        try {
            File file = new File(Minecraft.getInstance().gameDirectory, "kinetic_custom.png");
            if (!file.exists()) {
                b.setMessage(Texts.tc("gui.faradayears.texture.not_found"));
                return;
            }
            try (java.io.FileInputStream fis = new java.io.FileInputStream(file)) {
                com.mojang.blaze3d.platform.NativeImage img = com.mojang.blaze3d.platform.NativeImage.read(fis);
                if (img != null && canvasWidget != null) {
                    canvasWidget.importFromNativeImage(img);
                    localData.setCustomTextureBase64(canvasWidget.exportToBase64());
                    applyLiveUpdate();
                    b.setMessage(Texts.tc("gui.faradayears.texture.loaded"));
                }
            }
        } catch (Exception e) {
            b.setMessage(Texts.tc("gui.faradayears.texture.read_error"));
        }
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (mouseX < width / 2 - 35 && mouseY > 30 && mouseY < height - 35) {
            if (button == 2 || (button == 0 && Screen.hasShiftDown())) { // СКМ или Shift+ЛКМ: сдвиг камеры по экрану
                this.previewOffsetX += (float) dragX;
                this.previewOffsetY += (float) dragY;
                return true;
            }
            if (button == 0) { // ЛКМ: вращение по горизонтали (Yaw) и вертикали (Pitch)
                this.playerPreviewRotation += (float) dragX * 1.5f;
                this.previewPitch += (float) dragY * 1.5f;
                this.previewPitch = Mth.clamp(this.previewPitch, -89.0f, 89.0f);
                return true;
            }
            if (button == 1) { // ПКМ: наклон по оси Z (Roll) и зум (Zoom)
                this.previewRoll += (float) dragX * 1.4f;
                this.previewScale += (float) dragY * 1.2f;
                this.previewScale = Mth.clamp(this.previewScale, 15.0f, 150.0f);
                return true;
            }
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        if (mouseX < width / 2 - 35 && mouseY > 30 && mouseY < height - 35) {
            this.previewScale += (float) delta * 6.0f;
            this.previewScale = Mth.clamp(this.previewScale, 15.0f, 150.0f);
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, delta);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);

        graphics.fill( 15, 30, width / 2 - 35, height - 35, 0xBB161412);
        graphics.drawCenteredString(font, Texts.tr("gui.faradayears.preview.help"), (width / 2 - 35) / 2 + 10, 35, 0xFFEE8C1E);

        if (Minecraft.getInstance().player != null) {
            int prevX = (width / 2 - 35) / 2 + 10;
            int prevY = height / 2 + 45;
            renderCustomEntityPreview(prevX, prevY, this.previewScale, this.playerPreviewRotation, this.previewPitch, this.previewRoll, this.previewOffsetX, this.previewOffsetY, Minecraft.getInstance().player);
        }

        graphics.drawString(font, Texts.tr("gui.faradayears.status.shape", getEarShapeName(localData.getEarShape())), 22, height - 64, 0xF5C037);
        graphics.drawString(font, Texts.tr("gui.faradayears.tail.count", getTailCountName(localData.getTailCount())), 22, height - 52, 0xF5C037);

        graphics.fill( width / 2 - 30, 35, width - 15, height - 35, 0xBB1E1A17);

        if (activeTab == 3) {
            int infoTop = 42 + 152;
            graphics.drawString(font, Texts.tr("gui.faradayears.extra.uv.title"), width / 2 - 20, infoTop, 0xFFEE8C1E);
            graphics.drawString(font, Texts.tr("gui.faradayears.extra.template.step1"), width / 2 - 20, infoTop + 12, 0xDDDDDD);
            graphics.drawString(font, Texts.tr("gui.faradayears.extra.template.step2"), width / 2 - 20, infoTop + 22, 0xAAAAAA);
            graphics.drawString(font, Texts.tr("gui.faradayears.extra.uv.line1"), width / 2 - 20, infoTop + 32, 0x37C0F5);
            graphics.drawString(font, Texts.tr("gui.faradayears.extra.uv.line2"), width / 2 - 20, infoTop + 42, 0x2ECC71);
            graphics.drawString(font, Texts.tr("gui.faradayears.extra.uv.line3"), width / 2 - 20, infoTop + 52, 0xF5C037);
            graphics.drawString(font, Texts.tr("gui.faradayears.extra.template.step3"), width / 2 - 20, infoTop + 62, 0xDDDDDD);
        }

        super.render(graphics, mouseX, mouseY, partialTick);
        if(activeTab==6)drawTailCatalog(graphics);
        if(activeTab==7)drawEarCatalog(graphics);
    }

    public static void renderCustomEntityPreview(int pPosX, int pPosY, float pScale, float yawDeg, float pitchDeg, float rollDeg, float offsetX, float offsetY, LivingEntity pLivingEntity) {
        PoseStack posestack = RenderSystem.getModelViewStack();
        posestack.pushPose();
        posestack.translate((double)pPosX + offsetX, (double)pPosY + offsetY, 1050.0D);
        posestack.scale(1.0F, 1.0F, -1.0F);
        RenderSystem.applyModelViewMatrix();
        PoseStack posestack1 = new PoseStack();
        posestack1.translate(0.0D, 0.0D, 1000.0D);
        posestack1.scale(pScale, pScale, pScale);

        org.joml.Quaternionf qRoll = com.mojang.math.Axis.ZP.rotationDegrees(180.0F + rollDeg);
        org.joml.Quaternionf qPitch = com.mojang.math.Axis.XP.rotationDegrees(pitchDeg);
        org.joml.Quaternionf qYaw = com.mojang.math.Axis.YP.rotationDegrees(yawDeg);

        qRoll.mul(qPitch);
        qRoll.mul(qYaw);
        posestack1.mulPose(qRoll);

        float f2 = pLivingEntity.yBodyRot;
        float f3 = pLivingEntity.getYRot();
        float f4 = pLivingEntity.getXRot();
        float f5 = pLivingEntity.yHeadRotO;
        float f6 = pLivingEntity.yHeadRot;

        pLivingEntity.yBodyRot = 0.0F;
        pLivingEntity.setYRot(0.0F);
        pLivingEntity.setXRot(0.0F);
        pLivingEntity.yHeadRot = 0.0F;
        pLivingEntity.yHeadRotO = 0.0F;

        net.minecraft.client.renderer.entity.EntityRenderDispatcher entityrenderdispatcher = Minecraft.getInstance().getEntityRenderDispatcher();
        qPitch.conjugate();
        entityrenderdispatcher.overrideCameraOrientation(qPitch);
        entityrenderdispatcher.setRenderShadow(false);
        ProceduralTailRenderer.IS_IN_GUI_PREVIEW = true;
        ProceduralTailRenderer.GUI_PREVIEW_REAL_YAW = f2;
        net.minecraft.client.renderer.MultiBufferSource.BufferSource multibuffersource$buffersource = Minecraft.getInstance().renderBuffers().bufferSource();
        RenderSystem.runAsFancy(() -> {
            entityrenderdispatcher.render(pLivingEntity, 0.0D, 0.0D, 0.0D, 0.0F, 1.0F, posestack1, multibuffersource$buffersource, 15728880);
        });
        multibuffersource$buffersource.endBatch();
        ProceduralTailRenderer.IS_IN_GUI_PREVIEW = false;
        entityrenderdispatcher.setRenderShadow(true);

        pLivingEntity.yBodyRot = f2;
        pLivingEntity.setYRot(f3);
        pLivingEntity.setXRot(f4);
        pLivingEntity.yHeadRotO = f5;
        pLivingEntity.yHeadRot = f6;
        posestack.popPose();
        RenderSystem.applyModelViewMatrix();
        Lighting.setupFor3DItems();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    public static class CustomSlider extends net.minecraft.client.gui.components.AbstractSliderButton {
        private final String prefix;
        private final float minVal;
        private final float maxVal;
        private final java.util.function.Consumer<Float> onChange;

        public CustomSlider(int x, int y, int width, int height, String prefix, float minVal, float maxVal, float currentVal, java.util.function.Consumer<Float> onChange) {
            super(x, y, width, height, Component.literal(prefix + String.format("%.2f", currentVal)), (Mth.clamp(currentVal, minVal, maxVal) - minVal) / (maxVal - minVal));
            this.prefix = prefix;
            this.minVal = minVal;
            this.maxVal = maxVal;
            this.onChange = onChange;
        }

        @Override
        protected void updateMessage() {
            float val = minVal + (float) value * (maxVal - minVal);
            setMessage(Component.literal(prefix + String.format("%.2f", val)));
        }

        @Override
        protected void applyValue() {
            float val = minVal + (float) value * (maxVal - minVal);
            onChange.accept(val);
        }
    }
}
