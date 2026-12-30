package com.kinetic.earstails.client.gui;
import com.kinetic.earstails.physics.TailPhysicsEngine;

import com.kinetic.earstails.ModAttachments;
import com.kinetic.earstails.capability.PlayerEarsTailData;
import com.kinetic.earstails.client.render.ProceduralTailRenderer;
import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import org.joml.Quaternionf;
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
    /** Local draft is loaded once. Rebuilding widgets must never overwrite a just-clicked value. */
    private boolean localDataLoaded = false;
    /** Rebuilding inside a button callback mutates Screen's child list during mouse dispatch. */
    private boolean widgetRebuildRequested = false;
    private float playerPreviewRotation = -35.0f; // Yaw
    private float previewPitch = 10.0f;           // Pitch
    private float previewRoll = 0.0f;             // Roll
    private float previewScale = 56.0f;           // Zoom
    private float previewOffsetX = 0.0f;          // Screen X offset
    private float previewOffsetY = 0.0f;          // Screen Y offset

    public EarsTailCustomizationScreen() {
        super(Component.translatable("gui.faradayears.title"));
        guiDirty = false; // a new screen starts a new draft, even after a disconnect
    }

    @Override
    protected void init() {
        super.init();
        this.clearWidgets();

        // Screen.init() is also called after resize and tab/preset/reset actions. Previously
        // every call copied the attachment back over localData at the END of init(), making
        // controls display stale values and occasionally undoing the click that triggered init.
        if (!localDataLoaded && Minecraft.getInstance().player != null) {
            localData.copyFrom(ModAttachments.get(Minecraft.getInstance().player));
            localDataLoaded = true;
        }

        int panelLeft = width / 2 - 25;
        int topPos = 42;
        int btnWidth = 195;
        // Separate local graphics page, outside the densely populated tail controls.
        addRenderableWidget(Button.builder(Component.translatable("gui.faradayears.fur.button"), b -> Minecraft.getInstance().setScreen(new FurOptionsScreen(this))).bounds(15, 6, Math.max(45, Math.min(105, width/2-65)), 20).build());


        addRenderableWidget(Button.builder(Component.translatable("gui.faradayears.tab.presets"), b -> switchTab(0)).bounds(panelLeft - 18, 16, 42, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("gui.faradayears.tab.ears"), b -> switchTab(1)).bounds(panelLeft + 26, 16, 38, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("gui.faradayears.tab.tail"), b -> switchTab(2)).bounds(panelLeft + 66, 16, 42, 20).build());
        // Body customization is disabled; retained legacy code is not exposed.
        // addRenderableWidget(Button.builder(Component.translatable("gui.faradayears.tab.body"), b -> switchTab(4)).bounds(panelLeft + 110, 16, 46, 20).build());
        /* Pouch prototype intentionally hidden from public releases.
        addRenderableWidget(Button.builder(Component.translatable("gui.faradayears.tab.pouch"), b -> switchTab(5)).bounds(panelLeft + 158, 16, 50, 20).build());
        */

        if (activeTab == 0) {
            int half=(btnWidth-4)/2;
            if (presetPage == 0) {
                addRenderableWidget(Button.builder(Component.translatable("gui.faradayears.animal.faraday"), b -> { localData.applyEmberTuftPreset(); applyLiveUpdate(); requestWidgetRebuild(); }).bounds(panelLeft, topPos + 0, half, 20).build());
                addRenderableWidget(Button.builder(Component.translatable("gui.faradayears.animal.fox"), b -> { localData.applyFoxPreset(); applyLiveUpdate(); requestWidgetRebuild(); }).bounds(panelLeft + half + 4, topPos + 0, half, 20).build());
                addRenderableWidget(Button.builder(Component.translatable("gui.faradayears.animal.wolf"), b -> { localData.applyWolfPreset(); applyLiveUpdate(); requestWidgetRebuild(); }).bounds(panelLeft, topPos + 22, half, 20).build());
                addRenderableWidget(Button.builder(Component.translatable("gui.faradayears.animal.bunny"), b -> { localData.applyBunnyPreset(); applyLiveUpdate(); requestWidgetRebuild(); }).bounds(panelLeft + half + 4, topPos + 22, half, 20).build());
                addRenderableWidget(Button.builder(Component.translatable("gui.faradayears.animal.tiger"), b -> { localData.applyTigerPreset(); applyLiveUpdate(); requestWidgetRebuild(); }).bounds(panelLeft, topPos + 44, half, 20).build());
                addRenderableWidget(Button.builder(Component.translatable("gui.faradayears.animal.white_tiger"), b -> { localData.applyWhiteTigerPreset(); applyLiveUpdate(); requestWidgetRebuild(); }).bounds(panelLeft + half + 4, topPos + 44, half, 20).build());
                addRenderableWidget(Button.builder(Component.translatable("gui.faradayears.animal.cat"), b -> { localData.applyCatPreset(); applyLiveUpdate(); requestWidgetRebuild(); }).bounds(panelLeft, topPos + 66, half, 20).build());
                addRenderableWidget(Button.builder(Component.translatable("gui.faradayears.animal.kitsune"), b -> { localData.applyKitsunePreset(); applyLiveUpdate(); requestWidgetRebuild(); }).bounds(panelLeft + half + 4, topPos + 66, half, 20).build());
            }
            if (presetPage == 1) {
                addRenderableWidget(Button.builder(Component.translatable("gui.faradayears.animal.deer"), b -> { localData.applyAnimalPreset(6); applyLiveUpdate(); requestWidgetRebuild(); }).bounds(panelLeft, topPos + 0, half, 20).build());
                addRenderableWidget(Button.builder(Component.translatable("gui.faradayears.animal.horse"), b -> { localData.applyAnimalPreset(7); applyLiveUpdate(); requestWidgetRebuild(); }).bounds(panelLeft + half + 4, topPos + 0, half, 20).build());
                addRenderableWidget(Button.builder(Component.translatable("gui.faradayears.animal.bear"), b -> { localData.applyAnimalPreset(8); applyLiveUpdate(); requestWidgetRebuild(); }).bounds(panelLeft, topPos + 22, half, 20).build());
                addRenderableWidget(Button.builder(Component.translatable("gui.faradayears.animal.raccoon"), b -> { localData.applyAnimalPreset(9); applyLiveUpdate(); requestWidgetRebuild(); }).bounds(panelLeft + half + 4, topPos + 22, half, 20).build());
                addRenderableWidget(Button.builder(Component.translatable("gui.faradayears.animal.squirrel"), b -> { localData.applyAnimalPreset(10); applyLiveUpdate(); requestWidgetRebuild(); }).bounds(panelLeft, topPos + 44, half, 20).build());
                addRenderableWidget(Button.builder(Component.translatable("gui.faradayears.animal.dog"), b -> { localData.applyAnimalPreset(11); applyLiveUpdate(); requestWidgetRebuild(); }).bounds(panelLeft + half + 4, topPos + 44, half, 20).build());
                addRenderableWidget(Button.builder(Component.translatable("gui.faradayears.animal.cow"), b -> { localData.applyAnimalPreset(12); applyLiveUpdate(); requestWidgetRebuild(); }).bounds(panelLeft, topPos + 66, half, 20).build());
                addRenderableWidget(Button.builder(Component.translatable("gui.faradayears.animal.goat"), b -> { localData.applyAnimalPreset(13); applyLiveUpdate(); requestWidgetRebuild(); }).bounds(panelLeft + half + 4, topPos + 66, half, 20).build());
            }
            if (presetPage == 2) {
                addRenderableWidget(Button.builder(Component.translatable("gui.faradayears.animal.sheep"), b -> { localData.applyAnimalPreset(14); applyLiveUpdate(); requestWidgetRebuild(); }).bounds(panelLeft, topPos + 0, half, 20).build());
                addRenderableWidget(Button.builder(Component.translatable("gui.faradayears.animal.pig"), b -> { localData.applyAnimalPreset(15); applyLiveUpdate(); requestWidgetRebuild(); }).bounds(panelLeft + half + 4, topPos + 0, half, 20).build());
                addRenderableWidget(Button.builder(Component.translatable("gui.faradayears.animal.lion"), b -> { localData.applyAnimalPreset(16); applyLiveUpdate(); requestWidgetRebuild(); }).bounds(panelLeft, topPos + 22, half, 20).build());
                addRenderableWidget(Button.builder(Component.translatable("gui.faradayears.animal.panda"), b -> { localData.applyAnimalPreset(17); applyLiveUpdate(); requestWidgetRebuild(); }).bounds(panelLeft + half + 4, topPos + 22, half, 20).build());
                addRenderableWidget(Button.builder(Component.translatable("gui.faradayears.animal.otter"), b -> { localData.applyAnimalPreset(18); applyLiveUpdate(); requestWidgetRebuild(); }).bounds(panelLeft, topPos + 44, half, 20).build());
                addRenderableWidget(Button.builder(Component.translatable("gui.faradayears.animal.mouse"), b -> { localData.applyAnimalPreset(19); applyLiveUpdate(); requestWidgetRebuild(); }).bounds(panelLeft + half + 4, topPos + 44, half, 20).build());
                addRenderableWidget(Button.builder(Component.translatable("gui.faradayears.animal.beaver"), b -> { localData.applyAnimalPreset(20); applyLiveUpdate(); requestWidgetRebuild(); }).bounds(panelLeft, topPos + 66, half, 20).build());
                addRenderableWidget(Button.builder(Component.translatable("gui.faradayears.animal.boar"), b -> { localData.applyAnimalPreset(21); applyLiveUpdate(); requestWidgetRebuild(); }).bounds(panelLeft + half + 4, topPos + 66, half, 20).build());
            }
            addRenderableWidget(Button.builder(Component.literal("< " + (presetPage+1) + "/3"), b -> { presetPage=(presetPage+2)%3; requestWidgetRebuild(); }).bounds(panelLeft, topPos+90, half, 20).build());
            addRenderableWidget(Button.builder(Component.literal((presetPage+1) + "/3 >"), b -> { presetPage=(presetPage+1)%3; requestWidgetRebuild(); }).bounds(panelLeft+half+4, topPos+90, half, 20).build());
            addRenderableWidget(Button.builder(Component.translatable("gui.faradayears.ear_catalog.open"), b -> switchTab(7)).bounds(panelLeft, topPos+114, half, 20).build());
            addRenderableWidget(Button.builder(Component.translatable("gui.faradayears.catalog.open"), b -> switchTab(6)).bounds(panelLeft+half+4, topPos+114, half, 20).build());
        } else if (activeTab == 6) {
            // The first entry follows the old preset, then stable tail profile IDs.
            int rows=catalogRows(), total=com.kinetic.earstails.appearance.AppearancePartCatalog.tailCount()+1;
            int pages=(total+rows-1)/rows;
            tailCatalogPage=Math.max(0,Math.min(pages-1,tailCatalogPage));
            for(int row=0;row<rows;row++) {
                final int shape=tailCatalogPage*rows+row-1;
                if(shape>=total-1)break;
                String key=shape<0 ? "gui.faradayears.catalog.follow" : "gui.faradayears.catalog.shape."+com.kinetic.earstails.appearance.AppearancePartCatalog.tailName(shape);
                String name=Component.translatable(key).getString();
                boolean selected=localData.getTailShapeOverride()==shape;
                addRenderableWidget(Button.builder(Component.literal("           " + name + (selected ? "  *" : "")), b -> { localData.selectTailShape(shape); applyLiveUpdate(); requestWidgetRebuild(); }).bounds(panelLeft, topPos+row*48, btnWidth, 46).build());
            }
            int controlsY=topPos+rows*48;
            addRenderableWidget(Button.builder(Component.literal("< " + (tailCatalogPage+1) + "/" + pages), b -> { tailCatalogPage=(tailCatalogPage+pages-1)%pages; requestWidgetRebuild(); }).bounds(panelLeft, controlsY, 95, 18).build());
            addRenderableWidget(Button.builder(Component.literal((tailCatalogPage+1) + "/" + pages + " >"), b -> { tailCatalogPage=(tailCatalogPage+1)%pages; requestWidgetRebuild(); }).bounds(panelLeft+100, controlsY, 95, 18).build());
            addRenderableWidget(Button.builder(Component.translatable("gui.faradayears.catalog.pattern", Component.translatable("gui.faradayears.catalog.pattern."+(localData.getTailPatternOverride()+1))), b -> { localData.setTailPatternOverride(localData.getTailPatternOverride()>=2 ? -1 : localData.getTailPatternOverride()+1); applyLiveUpdate(); requestWidgetRebuild(); }).bounds(panelLeft, controlsY+20, 195, 18).build());
            addRenderableWidget(Button.builder(Component.translatable("gui.faradayears.catalog.base"), b -> { localData.setTailColorPrimary(nextCatalogColor(localData.getTailColorPrimary())); applyLiveUpdate(); requestWidgetRebuild(); }).bounds(panelLeft, controlsY+40, 95, 18).build());
            addRenderableWidget(Button.builder(Component.translatable("gui.faradayears.catalog.tip"), b -> { localData.setTailColorSecondary(nextCatalogColor(localData.getTailColorSecondary())); applyLiveUpdate(); requestWidgetRebuild(); }).bounds(panelLeft+100, controlsY+40, 95, 18).build());
        } else if (activeTab == 7) {
            int rows=catalogRows(), pages=(16+rows-1)/rows;
            earCatalogPage=Math.max(0,Math.min(pages-1,earCatalogPage));
            for(int row=0;row<rows;row++) {
                final int shape=earCatalogPage*rows+row;
                if(shape>=16)break;
                String name=Component.translatable(getEarShapeKey(shape)).getString();
                if(font.width(name)>104)name=font.plainSubstrByWidth(name,94)+"…";
                boolean selected=localData.getEarShape()==shape;
                addRenderableWidget(Button.builder(Component.literal("           " + name + (selected ? "  *" : "")), b -> { localData.setEarShape(shape); applyLiveUpdate(); requestWidgetRebuild(); }).bounds(panelLeft, topPos+row*48, btnWidth, 46).build());
            }
            int cy=topPos+rows*48;
            addRenderableWidget(Button.builder(Component.literal("< " + (earCatalogPage+1) + "/" + pages), b -> { earCatalogPage=(earCatalogPage+pages-1)%pages; requestWidgetRebuild(); }).bounds(panelLeft, cy, 95, 18).build());
            addRenderableWidget(Button.builder(Component.literal((earCatalogPage+1) + "/" + pages + " >"), b -> { earCatalogPage=(earCatalogPage+1)%pages; requestWidgetRebuild(); }).bounds(panelLeft+100, cy, 95, 18).build());
            addRenderableWidget(Button.builder(Component.translatable("gui.faradayears.ear_catalog.back"), b -> { switchTab(1); }).bounds(panelLeft, cy+20, 195, 18).build());
            addRenderableWidget(Button.builder(Component.translatable("gui.faradayears.ear_catalog.outer"), b -> { localData.setEarColorPrimary(nextCatalogColor(localData.getEarColorPrimary())); applyLiveUpdate(); requestWidgetRebuild(); }).bounds(panelLeft, cy+40, 95, 18).build());
            addRenderableWidget(Button.builder(Component.translatable("gui.faradayears.ear_catalog.inner"), b -> { localData.setEarColorSecondary(nextCatalogColor(localData.getEarColorSecondary())); applyLiveUpdate(); requestWidgetRebuild(); }).bounds(panelLeft+100, cy+40, 95, 18).build());
        } else if (activeTab == 1) {
            addRenderableWidget(Button.builder(Component.translatable("gui.faradayears.ears.show", onOff(localData.isShowEars())), b -> {
                localData.setShowEars(!localData.isShowEars());
                b.setMessage(Component.translatable("gui.faradayears.ears.show", onOff(localData.isShowEars())));
                applyLiveUpdate();
            }).bounds(panelLeft, topPos, btnWidth, 20).build());

            addRenderableWidget(Button.builder(Component.translatable("gui.faradayears.ear_catalog.open"), b -> switchTab(7)).bounds(panelLeft, topPos+22, btnWidth, 20).build());

            addRenderableWidget(new CustomSlider(panelLeft, topPos + 46, btnWidth, 18, "slider.faradayears.ear_rot_z", -45.0f, 45.0f, localData.getEarRotZ(), val -> { localData.setEarRotZ(val); applyLiveUpdate(); }));
            addRenderableWidget(new CustomSlider(panelLeft, topPos + 66, btnWidth, 18, "slider.faradayears.ear_rot_x", -45.0f, 45.0f, localData.getEarRotX(), val -> { localData.setEarRotX(val); applyLiveUpdate(); }));
            addRenderableWidget(new CustomSlider(panelLeft, topPos + 86, btnWidth, 18, "slider.faradayears.ear_rot_y", -45.0f, 45.0f, localData.getEarRotY(), val -> { localData.setEarRotY(val); applyLiveUpdate(); }));

            addRenderableWidget(new CustomSlider(panelLeft, topPos + 108, btnWidth, 18, "slider.faradayears.ear_scale_x", 0.5f, 2.0f, localData.getEarScaleX(), val -> { localData.setEarScaleX(val); applyLiveUpdate(); }));
            addRenderableWidget(new CustomSlider(panelLeft, topPos + 128, btnWidth, 18, "slider.faradayears.ear_scale_y", 0.5f, 2.0f, localData.getEarScaleY(), val -> { localData.setEarScaleY(val); applyLiveUpdate(); }));
            addRenderableWidget(new CustomSlider(panelLeft, topPos + 148, btnWidth, 18, "slider.faradayears.ear_scale_z", 0.5f, 2.0f, localData.getEarScaleZ(), val -> { localData.setEarScaleZ(val); applyLiveUpdate(); }));

            addRenderableWidget(Button.builder(Component.translatable("gui.faradayears.ears.reset"), b -> {
                localData.resetEarsOnly();
                applyLiveUpdate();
                requestWidgetRebuild();
            }).bounds(panelLeft, topPos + 170, btnWidth, 18).build());
        } else if (activeTab == 2) {
            addRenderableWidget(Button.builder(Component.translatable("gui.faradayears.tail.show", onOff(localData.isShowTail())), b -> {
                localData.setShowTail(!localData.isShowTail());
                b.setMessage(Component.translatable("gui.faradayears.tail.show", onOff(localData.isShowTail())));
                applyLiveUpdate();
            }).bounds(panelLeft, topPos, btnWidth, 18).build());
            addRenderableWidget(Button.builder(Component.translatable("gui.faradayears.tail.count", Component.translatable(getTailCountKey(localData.getTailCount()))), b -> {
                int[] counts = {10, 1, 2, 3, 5, 7, 9};
                int nextIdx = 0;
                for (int i = 0; i < counts.length; i++) if (localData.getTailCount() == counts[i]) nextIdx = (i + 1) % counts.length;
                localData.setTailCount(counts[nextIdx]);
                b.setMessage(Component.translatable("gui.faradayears.tail.count", Component.translatable(getTailCountKey(localData.getTailCount()))));
                applyLiveUpdate();
                requestWidgetRebuild(); // показать/скрыть настройки веера
            }).bounds(panelLeft, topPos + 20, btnWidth, 18).build());

            // Два понятных режима — свободная классика и скелетно-мышечный хвост.
            addRenderableWidget(Button.builder(Component.translatable("gui.faradayears.physics", Component.translatable(getPhysicsModeKey(localData.getTailPhysicsMode()))), b -> {
                localData.setTailPhysicsMode((localData.getTailPhysicsMode() + 1) % 2);
                b.setMessage(Component.translatable("gui.faradayears.physics", Component.translatable(getPhysicsModeKey(localData.getTailPhysicsMode()))));
                applyLiveUpdate();
            }).bounds(panelLeft, topPos + 40, btnWidth, 18).build());

            if (localData.getTailCount() != 1) {
                addRenderableWidget(new CustomSlider(panelLeft, topPos + 60, btnWidth, 18, "slider.faradayears.tail_fan_spread", 20.0f, 160.0f, localData.getTailFanSpread(), val -> { localData.setTailFanSpread(val); applyLiveUpdate(); }));
            }

            addRenderableWidget(Button.builder(Component.translatable("gui.faradayears.tail.segments", localData.getTailSegments(), Component.translatable(getSegmentsDescKey(localData.getTailSegments()))), b -> {
                localData.setTailSegments(localData.getTailSegments() % 6 + 1);
                b.setMessage(Component.translatable("gui.faradayears.tail.segments", localData.getTailSegments(), Component.translatable(getSegmentsDescKey(localData.getTailSegments()))));
                applyLiveUpdate();
            }).bounds(panelLeft, topPos + 80, btnWidth, 18).build());

            addRenderableWidget(new CustomSlider(panelLeft, topPos + 100, btnWidth, 18, "slider.faradayears.tail_segment_length", 3.0f, 10.0f, localData.getTailSegmentLength(), val -> { localData.setTailSegmentLength(val); applyLiveUpdate(); }));
            addRenderableWidget(new CustomSlider(panelLeft, topPos + 120, btnWidth, 18, "slider.faradayears.tail_taper", 0.35f, 1.45f, localData.getTailTaper(), val -> { localData.setTailTaper(val); applyLiveUpdate(); }));
            addRenderableWidget(new CustomSlider(panelLeft, topPos + 140, btnWidth, 18, "slider.faradayears.tail_scale_x", 0.5f, 2.5f, localData.getTailScaleX(), val -> { localData.setTailScaleX(val); applyLiveUpdate(); }));
            addRenderableWidget(new CustomSlider(panelLeft, topPos + 160, btnWidth, 18, "slider.faradayears.tail_rot_x", -16.0f, 16.0f, localData.getTailRotX(), val -> { localData.setTailRotX(val); applyLiveUpdate(); }));

            Button wagAxisBtn = Button.builder(Component.translatable("gui.faradayears.extra.swing.axis", Component.translatable(getWagAxisKey(localData.getTailWagAxis()))), b -> {
                localData.setTailWagAxis((localData.getTailWagAxis() + 1) % 3);
                b.setMessage(Component.translatable("gui.faradayears.extra.swing.axis", Component.translatable(getWagAxisKey(localData.getTailWagAxis()))));
                applyLiveUpdate();
            }).bounds(panelLeft, topPos + 200, btnWidth, 18).build();
            CustomSlider wagAmpSlider = new CustomSlider(panelLeft, topPos + 220, btnWidth, 18, "slider.faradayears.wag_amplitude", 0.0f, 45.0f, localData.getTailWagAmplitude(), val -> { localData.setTailWagAmplitude(val); applyLiveUpdate(); });
            CustomSlider wagSpeedSlider = new CustomSlider(panelLeft, topPos + 240, btnWidth, 18, "slider.faradayears.wag_speed", 0.5f, 5.0f, localData.getTailWagSpeed(), val -> { localData.setTailWagSpeed(val); applyLiveUpdate(); });
            Button wagResetBtn = Button.builder(Component.translatable("gui.faradayears.tail.reset"), b -> {
                localData.resetTailOnly();
                applyLiveUpdate();
                requestWidgetRebuild();}).bounds(panelLeft, topPos + 242, btnWidth, 18).build();
            boolean wagCustomNow = localData.getTailWagMode() == 2;
            wagAxisBtn.visible = wagCustomNow; wagAmpSlider.visible = wagCustomNow; wagSpeedSlider.visible = wagCustomNow;
            Button wagModeBtn = Button.builder(Component.translatable("gui.faradayears.behavior", Component.translatable(getWagModeKey(localData.getTailWagMode()))), b -> {
                localData.setTailWagMode((localData.getTailWagMode() + 1) % 3);
                b.setMessage(Component.translatable("gui.faradayears.behavior", Component.translatable(getWagModeKey(localData.getTailWagMode()))));
                boolean custom = localData.getTailWagMode() == 2;
                wagAxisBtn.visible = custom; wagAmpSlider.visible = custom; wagSpeedSlider.visible = custom;
                applyLiveUpdate();
            }).bounds(panelLeft, topPos + 180, btnWidth, 18).build();
            addRenderableWidget(wagModeBtn); addRenderableWidget(wagAxisBtn); addRenderableWidget(wagAmpSlider); addRenderableWidget(wagSpeedSlider); addRenderableWidget(wagResetBtn);


        } else if (activeTab == 3) {
            // ★ 1.2.0: тумблер применения кастомной текстуры (единый лист 64x64):
            addRenderableWidget(Button.builder(Component.translatable("gui.faradayears.texture.toggle", onOff(localData.isCustomTextureEnabled())), b -> {
                localData.setCustomTextureEnabled(!localData.isCustomTextureEnabled());
                b.setMessage(Component.translatable("gui.faradayears.texture.toggle", onOff(localData.isCustomTextureEnabled())));
                applyLiveUpdate();
            }).bounds(panelLeft, topPos, btnWidth, 18).build());
            addRenderableWidget(Button.builder(Component.translatable("gui.faradayears.texture.template"), b -> exportCustom2StripTemplateToDisk(b)).bounds(panelLeft, topPos + 20, btnWidth, 18).build());
            addRenderableWidget(Button.builder(Component.translatable("gui.faradayears.texture.load"), b -> loadCustomTextureFromDisk(b)).bounds(panelLeft, topPos + 40, btnWidth, 18).build());

            canvasWidget = new TextureCanvasWidget(panelLeft, topPos + 62, 150, 150);
            canvasWidget.setOnPaintListener(() -> {
                localData.setCustomTextureBase64(canvasWidget.exportToBase64());
                localData.setCustomTextureEnabled(true); // рисуешь — значит, хочешь видеть текстуру
                applyLiveUpdate();
            });
            addRenderableWidget(canvasWidget);

            // Полноценный HSV picker вместо пяти фиксированных цветов.
            addRenderableWidget(new ColorPickerWidget(panelLeft + 156, topPos + 62, 88, 112,
                    rgb -> canvasWidget.setCurrentColor(rgb)));
            addRenderableWidget(Button.builder(Component.translatable("gui.faradayears.tool.eraser"), b -> canvasWidget.setCurrentColorTransparent()).bounds(panelLeft + 156, topPos + 176, 88, 18).build());
            addRenderableWidget(Button.builder(Component.translatable("gui.faradayears.texture.zones", onOff(canvasWidget.isZoneOverlayVisible())), b -> {
                canvasWidget.toggleZoneOverlay();
                b.setMessage(Component.translatable("gui.faradayears.texture.zones", onOff(canvasWidget.isZoneOverlayVisible())));
            }).bounds(panelLeft + 156, topPos + 196, 88, 18).build());
        } else if (false && activeTab == 4) { // Legacy body tab disabled
            addRenderableWidget(Button.builder(Component.translatable("gui.faradayears.body.gender", Component.translatable(getGenderKey(localData.getGender() == 3 ? 2 : localData.getGender() == 1 ? 0 : localData.getGender()))), b -> {
                localData.setGender((localData.getGender() == 2 || localData.getGender() == 3) ? 0 : 2);
                applyLiveUpdate();
                requestWidgetRebuild();
            }).bounds(panelLeft, topPos, btnWidth, 20).build());

            /* Chest/hips controls disabled; retained for possible future restoration.
            if (localData.getGender() == 1 || localData.getGender() == 3) {
                addRenderableWidget(Button.builder(Component.translatable("gui.faradayears.body.chest", onOff(localData.isShowChest())), b -> {
                    localData.setShowChest(!localData.isShowChest());
                    b.setMessage(Component.translatable("gui.faradayears.body.chest", onOff(localData.isShowChest())));
                    applyLiveUpdate();
                }).bounds(panelLeft, topPos + 22, btnWidth / 2 - 2, 18).build());
                addRenderableWidget(Button.builder(Component.translatable("gui.faradayears.body.hips", onOff(localData.isShowHips())), b -> {
                    localData.setShowHips(!localData.isShowHips());
                    b.setMessage(Component.translatable("gui.faradayears.body.hips", onOff(localData.isShowHips())));
                    applyLiveUpdate();
                }).bounds(panelLeft + btnWidth / 2 + 2, topPos + 22, btnWidth / 2 - 2, 18).build());

                addRenderableWidget(new CustomSlider(panelLeft, topPos + 44, btnWidth, 18, "slider.faradayears.chest_scale_z", 0.5f, 2.0f, localData.getChestScaleZ(), val -> { localData.setChestScaleZ(val); applyLiveUpdate(); }));
                addRenderableWidget(new CustomSlider(panelLeft, topPos + 64, btnWidth, 18, "slider.faradayears.chest_scale_x", 0.5f, 2.0f, localData.getChestScaleX(), val -> { localData.setChestScaleX(val); applyLiveUpdate(); }));
                addRenderableWidget(new CustomSlider(panelLeft, topPos + 84, btnWidth, 18, "slider.faradayears.chest_offset_y", -4.0f, 4.0f, localData.getChestOffsetY(), val -> { localData.setChestOffsetY(val); applyLiveUpdate(); }));

                addRenderableWidget(new CustomSlider(panelLeft, topPos + 104, btnWidth, 18, "slider.faradayears.hips_scale_z", 0.5f, 2.0f, localData.getHipsScaleZ(), val -> { localData.setHipsScaleZ(val); applyLiveUpdate(); }));
                addRenderableWidget(new CustomSlider(panelLeft, topPos + 124, btnWidth, 18, "slider.faradayears.hips_scale_x", 0.5f, 2.0f, localData.getHipsScaleX(), val -> { localData.setHipsScaleX(val); applyLiveUpdate(); }));
                addRenderableWidget(new CustomSlider(panelLeft, topPos + 144, btnWidth, 18, "slider.faradayears.jiggle", 0.0f, 2.0f, localData.getBodyJiggleStrength(), val -> { localData.setBodyJiggleStrength(val); applyLiveUpdate(); }));
            }

            */

            if (localData.getGender() == 2 || localData.getGender() == 3) {
                int startY = topPos + 22;
                addRenderableWidget(Button.builder(Component.translatable("gui.faradayears.body.shoulders", onOff(localData.isShowShoulders())), b -> {
                    localData.setShowShoulders(!localData.isShowShoulders());
                    b.setMessage(Component.translatable("gui.faradayears.body.shoulders", onOff(localData.isShowShoulders())));
                    applyLiveUpdate();
                }).bounds(panelLeft, startY, btnWidth, 18).build());
                addRenderableWidget(new CustomSlider(panelLeft, startY + 20, btnWidth, 18, "slider.faradayears.shoulders_scale_x", 0.8f, 1.8f, localData.getShouldersScaleX(), val -> { localData.setShouldersScaleX(val); applyLiveUpdate(); }));
                addRenderableWidget(new CustomSlider(panelLeft, startY + 40, btnWidth, 18, "slider.faradayears.shoulders_scale_z", 0.8f, 1.8f, localData.getShouldersScaleZ(), val -> { localData.setShouldersScaleZ(val); applyLiveUpdate(); }));
            }

            int jumpY = (localData.getGender() == 2 || localData.getGender() == 3) ? topPos + 84 : topPos + 24;
            /* Pouch prototype intentionally excluded from the public menu.
            addRenderableWidget(Button.builder(Component.translatable("gui.faradayears.body.goto_pouch"), b -> switchTab(5)).bounds(panelLeft, jumpY, btnWidth, 18).build());
            */

            int resetY = jumpY;
            addRenderableWidget(Button.builder(Component.translatable("gui.faradayears.body.reset"), b -> {
                localData.resetBodyOnly();
                applyLiveUpdate();
                requestWidgetRebuild();
            }).bounds(panelLeft, resetY, btnWidth, 18).build());
        } else if (false && activeTab == 5) { // Legacy pouch tab disabled
            addRenderableWidget(Button.builder(Component.translatable("gui.faradayears.pouch.show", onOff(localData.isShowPouch())), b -> {
                localData.setShowPouch(!localData.isShowPouch());
                b.setMessage(Component.translatable("gui.faradayears.pouch.show", onOff(localData.isShowPouch())));
                applyLiveUpdate();
                requestWidgetRebuild();
            }).bounds(panelLeft, topPos, btnWidth, 20).build());

            if (localData.isShowPouch()) {
                addRenderableWidget(new CustomSlider(panelLeft, topPos + 24, btnWidth, 18, "slider.faradayears.pouch_offset_x", -5.0f, 5.0f, localData.getPouchOffsetX(), val -> { localData.setPouchOffsetX(val); applyLiveUpdate(); }));
                addRenderableWidget(new CustomSlider(panelLeft, topPos + 44, btnWidth, 18, "slider.faradayears.pouch_offset_y", -6.0f, 6.0f, localData.getPouchOffsetY(), val -> { localData.setPouchOffsetY(val); applyLiveUpdate(); }));
                addRenderableWidget(new CustomSlider(panelLeft, topPos + 64, btnWidth, 18, "slider.faradayears.pouch_offset_z", -4.0f, 4.0f, localData.getPouchOffsetZ(), val -> { localData.setPouchOffsetZ(val); applyLiveUpdate(); }));

                addRenderableWidget(new CustomSlider(panelLeft, topPos + 88, btnWidth, 18, "slider.faradayears.pouch_scale_x", 0.10f, 0.50f, localData.getPouchScaleX(), val -> { localData.setPouchScaleX(val); applyLiveUpdate(); }));
                addRenderableWidget(new CustomSlider(panelLeft, topPos + 108, btnWidth, 18, "slider.faradayears.pouch_scale_y", 0.10f, 0.50f, localData.getPouchScaleY(), val -> { localData.setPouchScaleY(val); applyLiveUpdate(); }));
                addRenderableWidget(new CustomSlider(panelLeft, topPos + 128, btnWidth, 18, "slider.faradayears.pouch_scale_z", 0.10f, 0.50f, localData.getPouchScaleZ(), val -> { localData.setPouchScaleZ(val); applyLiveUpdate(); }));

                addRenderableWidget(Button.builder(Component.translatable("gui.faradayears.pouch.reset"), b -> {
                    localData.resetPouchOnly();
                    applyLiveUpdate();
                    requestWidgetRebuild();
                }).bounds(panelLeft, topPos + 152, btnWidth, 18).build());
            }

            addRenderableWidget(Button.builder(Component.translatable("gui.faradayears.pouch.goto_body"), b -> switchTab(4)).bounds(panelLeft, topPos + (localData.isShowPouch() ? 174 : 26), btnWidth, 18).build());
        }

        // Three non-overlapping bottom actions. The old preview button extended to width/2-40,
        // while Reset All started at width/2-165: they overlapped by 125 px at every normal
        // resolution, so the topmost widget won depending on the clicked part of the label.
        int bottomGap = 8;
        int bottomMargin = 18;
        int bottomWidth = Math.max(80, (width - bottomMargin * 2 - bottomGap * 2) / 3);
        int bottomY = height - 28;

        addRenderableWidget(Button.builder(Component.translatable("gui.faradayears.view.reset"), b -> {
            this.playerPreviewRotation = -35.0f;
            this.previewPitch = 10.0f;
            this.previewRoll = 0.0f;
            this.previewScale = 56.0f;
            this.previewOffsetX = 0.0f;
            this.previewOffsetY = 0.0f;
        }).bounds(bottomMargin, bottomY, bottomWidth, 20).build());

        addRenderableWidget(Button.builder(Component.translatable("gui.faradayears.reset_all"), b -> {
            // A preset only changes part of the model. "Reset all" must restore every field,
            // including body, pouch, custom texture and the realistic default physics mode.
            localData.copyFrom(new PlayerEarsTailData());
            applyLiveUpdate();
            requestWidgetRebuild();
        }).bounds(bottomMargin + bottomWidth + bottomGap, bottomY, bottomWidth, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("gui.faradayears.save_close"), b -> {
            onClose();
        }).bounds(bottomMargin + (bottomWidth + bottomGap) * 2, bottomY, bottomWidth, 20).build());

        if (canvasWidget != null && activeTab == 3) {
            canvasWidget.importFromBase64(localData.getCustomTextureBase64());
        }
    }

    private String getWagModeKey(int mode) {
        return mode == 0 ? "gui.faradayears.behavior.off" : (mode == 1 ? "gui.faradayears.behavior.realistic" : "gui.faradayears.behavior.custom");
    }
    /** Lang-ключ названия оси виляния (0..3). */
    private String getWagAxisKey(int axis) {
        return "gui.faradayears.wag." + axis;
    }

    /** ★ 1.3.1: ВКЛ/ВЫКЛ через lang-файлы. */
    private Component onOff(boolean on) {
        return Component.translatable(on ? "gui.faradayears.on" : "gui.faradayears.off");
    }

    /** ★ 1.3.1: ключ локализации режима физики хвоста. */
    private String getPhysicsModeKey(int mode) {
        return mode == 1 ? "gui.faradayears.physics.1" : "gui.faradayears.physics.0";
    }

    /** ★ 1.3.1: ключ локализации формы ушек. */
    private String getEarShapeKey(int shape) {
        return switch (shape) {
            case 1 -> "gui.faradayears.ear_shape.1";
            case 2 -> "gui.faradayears.ear_shape.2";
            case 3 -> "gui.faradayears.ear_shape.3";
            case 4 -> "gui.faradayears.ear_shape.4";
            case 5 -> "gui.faradayears.ear_shape.5";
            case 6 -> "gui.faradayears.ear_shape.6";
            case 7 -> "gui.faradayears.ear_shape.7";
            case 8 -> "gui.faradayears.ear_shape.8";
            case 9 -> "gui.faradayears.ear_shape.9";
            case 10 -> "gui.faradayears.ear_shape.10";
            case 11 -> "gui.faradayears.ear_shape.11";
            case 12 -> "gui.faradayears.ear_shape.12";
            case 13 -> "gui.faradayears.ear_shape.13";
            case 14 -> "gui.faradayears.ear_shape.14";
            case 15 -> "gui.faradayears.ear_shape.15";
            default -> "gui.faradayears.ear_shape.0";
        };
    }

    /** ★ 1.3.1: ключ локализации количества хвостов. */
    private String getTailCountKey(int count) {
        return switch (count) {
            case 10 -> "gui.faradayears.tail_count.10";
            case 1 -> "gui.faradayears.tail_count.1";
            case 2 -> "gui.faradayears.tail_count.2";
            case 3 -> "gui.faradayears.tail_count.3";
            case 5 -> "gui.faradayears.tail_count.5";
            case 7 -> "gui.faradayears.tail_count.7";
            case 9 -> "gui.faradayears.tail_count.9";
            default -> "gui.faradayears.tail_count.many";
        };
    }

    /** ★ 1.3.1: ключ локализации описания длины. */
    private String getSegmentsDescKey(int segs) {
        return switch (segs) {
            case 1 -> "gui.faradayears.segments.1";
            case 2 -> "gui.faradayears.segments.2";
            case 3 -> "gui.faradayears.segments.3";
            case 4 -> "gui.faradayears.segments.4";
            case 5 -> "gui.faradayears.segments.5";
            case 6 -> "gui.faradayears.segments.6";
            default -> "gui.faradayears.segments.3";
        };
    }

    /** ★ 1.3.1: ключ локализации гендера. */
    private String getGenderKey(int gender) {
        return switch (gender) {
            case 1 -> "gui.faradayears.gender.1";
            case 2 -> "gui.faradayears.gender.2";
            case 3 -> "gui.faradayears.gender.3";
            default -> "gui.faradayears.gender.0";
        };
    }

    private int catalogRows() { return Math.max(1,Math.min(4,(height-42-28-80)/48)); }
    private static int nextCatalogColor(int current) {
        int[] colors={0x262220,0xECE8DF,0xC58140,0x8B5A3C,0xB7B0A8,0xDB7927,0xF2D18D,0xB57F81,0x446080,0x5D7E4A};
        for(int i=0;i<colors.length;i++)if(colors[i]==(current&0xFFFFFF))return colors[(i+1)%colors.length];
        return colors[0];
    }

    private void drawEarCatalog(GuiGraphics guiGraphics) {
        int panelLeft=width/2-25,rows=catalogRows();
        guiGraphics.flush();
        for(int row=0;row<rows;row++) {
            int shape=earCatalogPage*rows+row;
            if(shape>=16)break;
            int effective=com.kinetic.earstails.physics.EarShapes.effective(shape,localData.getSpeciesProfile());
            float zoom=(float)Math.min(125D,34D/(com.kinetic.earstails.physics.EarShapes.height(effective)+(shape==0 ? .08D : 0D)));
            net.minecraft.client.Minecraft mc=net.minecraft.client.Minecraft.getInstance();
            double gs=mc.getWindow().getGuiScale();
            RenderSystem.enableScissor((int)((panelLeft+2)*gs),(int)(mc.getWindow().getHeight()-(42+row*48+46)*gs),(int)(66*gs),(int)(46*gs));
            guiGraphics.pose().pushPose();
            try {
                RenderSystem.clear(org.lwjgl.opengl.GL11.GL_DEPTH_BUFFER_BIT,net.minecraft.client.Minecraft.ON_OSX);
                RenderSystem.enableDepthTest();
                guiGraphics.pose().translate(panelLeft+34,42+row*48+40,150D);
                guiGraphics.pose().scale(zoom,zoom,zoom);
                guiGraphics.pose().mulPose(com.mojang.math.Axis.YP.rotationDegrees(198F));
                net.minecraft.client.renderer.MultiBufferSource.BufferSource buffers=mc.renderBuffers().bufferSource();
                com.mojang.blaze3d.vertex.VertexConsumer out=buffers.getBuffer(net.minecraft.client.renderer.RenderType.entityCutoutNoCull(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("faradayears","textures/entity/natural_ears_white.png")));
                com.kinetic.earstails.client.render.NaturalEarRenderer.renderCatalogEar(guiGraphics.pose(),out,15728880,localData,shape);
                buffers.endBatch();
            } finally {
                guiGraphics.pose().popPose();
                RenderSystem.disableScissor();
                RenderSystem.disableDepthTest();
                Lighting.setupFor3DItems();
            }
        }
        int cy=42+rows*48+40;
        guiGraphics.fill(panelLeft+5,cy+4,panelLeft+14,cy+14,0xFF000000 | (localData.getEarColorPrimary() & 0xFFFFFF));
        guiGraphics.fill(panelLeft+105,cy+4,panelLeft+114,cy+14,0xFF000000 | (localData.getEarColorSecondary() & 0xFFFFFF));
    }

    private void drawTailCatalog(GuiGraphics guiGraphics) {
        int panelLeft=width/2-25, rows=catalogRows();
        guiGraphics.flush();
        for(int row=0;row<rows;row++) {
            int shape=tailCatalogPage*rows+row-1;
            if(shape>=com.kinetic.earstails.appearance.AppearancePartCatalog.tailCount())break;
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
            guiGraphics.pose().pushPose();
            try {
                RenderSystem.clear(org.lwjgl.opengl.GL11.GL_DEPTH_BUFFER_BIT, net.minecraft.client.Minecraft.ON_OSX);
                RenderSystem.enableDepthTest();
                guiGraphics.pose().translate(x,y,150D);
                guiGraphics.pose().scale(zoom,-zoom,zoom);
                guiGraphics.pose().mulPose(com.mojang.math.Axis.ZP.rotationDegrees(-15.0F));
                guiGraphics.pose().mulPose(com.mojang.math.Axis.XP.rotationDegrees(15.0F));
                net.minecraft.client.renderer.MultiBufferSource.BufferSource buffers=mc.renderBuffers().bufferSource();
                ProceduralTailRenderer.renderCatalogModel(guiGraphics.pose(),buffers,15728880,preview,catalogModels[row]);
                buffers.endBatch();
            } finally {
                guiGraphics.pose().popPose();
                RenderSystem.disableScissor();
                RenderSystem.disableDepthTest();
                Lighting.setupFor3DItems();
            }
        }
        int cy=42+rows*48+40;
        guiGraphics.fill(panelLeft+5,cy+4,panelLeft+14,cy+14,0xFF000000 | (localData.getTailColorPrimary() & 0xFFFFFF));
        guiGraphics.fill(panelLeft+105,cy+4,panelLeft+114,cy+14,0xFF000000 | (localData.getTailColorSecondary() & 0xFFFFFF));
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

    /**
     * Never call init() from a widget's onPress handler. The vanilla mouse dispatcher is
     * iterating/focusing the current child list at that moment; clearing that list there
     * leaves a stale pressed/focused widget and causes the characteristic every-other-click.
     */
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
            PlayerEarsTailData data = ModAttachments.get(Minecraft.getInstance().player);
            data.copyFrom(localData);
        }
    }

    private void sendDraftToServer() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.getConnection() == null) return;
        ModAttachments.get(mc.player).copyFrom(localData);
        com.kinetic.earstails.network.ModPacketHandler.sendToServer(new com.kinetic.earstails.network.SyncEarsTailPacket(mc.player.getUUID(), localData.saveNBTData()));
        syncPending = false;
    }

    @Override
    public void onClose() {
        if (canvasWidget != null && activeTab == 3) {
            localData.setCustomTextureBase64(canvasWidget.exportToBase64());
            localData.setCustomTextureEnabled(true);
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
            g.fillRect(48, 16, 16, 16); // Бантики Феликса и внутренний мех кролика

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
            b.setMessage(Component.translatable("gui.faradayears.texture.saved"));
        } catch (Exception e) {
            b.setMessage(Component.translatable("gui.faradayears.texture.save_error"));
        }
    }

    private void loadCustomTextureFromDisk(Button b) {
        try {
            File file = new File(Minecraft.getInstance().gameDirectory, "kinetic_custom.png");
            if (!file.exists()) {
                b.setMessage(Component.translatable("gui.faradayears.texture.not_found"));
                return;
            }
            try (java.io.FileInputStream fis = new java.io.FileInputStream(file)) {
                com.mojang.blaze3d.platform.NativeImage img = com.mojang.blaze3d.platform.NativeImage.read(fis);
                if (img != null && canvasWidget != null) {
                    canvasWidget.importFromNativeImage(img);
                    localData.setCustomTextureBase64(canvasWidget.exportToBase64());
                    localData.setCustomTextureEnabled(true);
                    applyLiveUpdate();
                    b.setMessage(Component.translatable("gui.faradayears.texture.loaded"));
                }
            }
        } catch (Exception e) {
            b.setMessage(Component.translatable("gui.faradayears.texture.read_error"));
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
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (mouseX < width / 2 - 35 && mouseY > 30 && mouseY < height - 35) {
            this.previewScale += (float) scrollY * 6.0f;
            this.previewScale = Mth.clamp(this.previewScale, 15.0f, 150.0f);
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    /** ★ 1.3.4: БЕЗ ванильного блюра мира. Стандартный renderBackground в 1.21.1 размывает
     *  весь мир позади меню гауссовым блюром, а наши панели полупрозрачные — размытый
     *  мир просвечивал сквозь всё меню и 3D-превью, всё выглядело «мыльным».
     *  Кастомайзеру нужна читаемость: просто затемняем мир мягким градиентом. */
    @Override
    public void renderBackground(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        guiGraphics.fillGradient(0, 0, this.width, this.height, 0xB0100F0D, 0xC812100E);
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(guiGraphics, mouseX, mouseY, partialTick);

        guiGraphics.fill(15, 30, width / 2 - 35, height - 35, 0xBB161412);
        guiGraphics.drawCenteredString(font, Component.translatable("gui.faradayears.preview.help"), (width / 2 - 35) / 2 + 10, 35, 0xFFEE8C1E);

        if (Minecraft.getInstance().player != null) {
            int prevX = (width / 2 - 35) / 2 + 10;
            int prevY = height / 2 + 45;
            renderCustomEntityPreview(prevX, prevY, this.previewScale, this.playerPreviewRotation, this.previewPitch, this.previewRoll, this.previewOffsetX, this.previewOffsetY, Minecraft.getInstance().player);
        }

        guiGraphics.drawString(font, Component.translatable("gui.faradayears.status.shape", Component.translatable(getEarShapeKey(localData.getEarShape()))), 22, height - 64, 0xF5C037);
        guiGraphics.drawString(font, Component.translatable("gui.faradayears.status.mode", Component.translatable(getTailCountKey(localData.getTailCount()))), 22, height - 52, 0xF5C037);

        guiGraphics.fill(width / 2 - 30, 35, width - 15, height - 35, 0xBB1E1A17);

        if (activeTab == 3 && canvasWidget != null) {
            // ★ 1.3.0: индикатор текущего цвета — сразу видно, чем сейчас рисуешь:
            int cc = canvasWidget.getCurrentColorArgb();
            boolean eraser = (cc >>> 24) == 0;
            guiGraphics.fill(width / 2 + 131, 246, width / 2 + 143, 258, eraser ? 0xFF666666 : cc);
            guiGraphics.drawString(font, Component.translatable(eraser ? "gui.faradayears.indicator.eraser" : "gui.faradayears.indicator.color"), width / 2 + 147, 248, 0xFFEEEEEE, false);
            if (height > 280) {
                // ★ 1.3.0: короткая шпаргалка по развёртке (теперь v идёт ВДОЛЬ хвоста):
                guiGraphics.drawString(font, Component.translatable("gui.faradayears.hint.vertical"), width / 2 - 25, 259, 0xFFEE8C1E, false);
                guiGraphics.drawString(font, Component.translatable("gui.faradayears.hint.horizontal"), width / 2 - 25, 270, 0xFFBBBBBB, false);
            }
        }

        super.render(guiGraphics, mouseX, mouseY, partialTick);
        if(activeTab==6)drawTailCatalog(guiGraphics);
        if(activeTab==7)drawEarCatalog(guiGraphics);
    }

    public static void renderCustomEntityPreview(int pPosX, int pPosY, float pScale, float yawDeg, float pitchDeg, float rollDeg, float offsetX, float offsetY, LivingEntity pLivingEntity) {
        org.joml.Matrix4fStack modelViewStack = RenderSystem.getModelViewStack();
        modelViewStack.pushMatrix();
        modelViewStack.translate((float) pPosX + offsetX, (float) pPosY + offsetY, 1050.0F);
        modelViewStack.scale(1.0F, 1.0F, -1.0F);
        RenderSystem.applyModelViewMatrix();
        PoseStack posestack1 = new PoseStack();
        posestack1.translate(0.0D, 0.0D, 1000.0D);
        posestack1.scale(pScale, pScale, pScale);

        Quaternionf qRoll = Axis.ZP.rotationDegrees(180.0F + rollDeg);
        Quaternionf qPitch = Axis.XP.rotationDegrees(pitchDeg);
        Quaternionf qYaw = Axis.YP.rotationDegrees(yawDeg);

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
        modelViewStack.popMatrix();
        RenderSystem.applyModelViewMatrix();
        Lighting.setupFor3DItems();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    public static class CustomSlider extends AbstractSliderButton {
        private final String prefix;
        private final float minVal;
        private final float maxVal;
        private final java.util.function.Consumer<Float> onChange;

        public CustomSlider(int x, int y, int width, int height, String prefix, float minVal, float maxVal, float currentVal, java.util.function.Consumer<Float> onChange) {
            super(x, y, width, height, Component.translatable(prefix, String.format("%.2f", currentVal)), (Mth.clamp(currentVal, minVal, maxVal) - minVal) / (maxVal - minVal));
            this.prefix = prefix;
            this.minVal = minVal;
            this.maxVal = maxVal;
            this.onChange = onChange;
        }

        @Override
        protected void updateMessage() {
            float val = minVal + (float) value * (maxVal - minVal);
            setMessage(Component.translatable(prefix, String.format("%.2f", val)));
        }

        @Override
        protected void applyValue() {
            float val = minVal + (float) value * (maxVal - minVal);
            onChange.accept(val);
        }
    }
}

