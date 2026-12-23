package com.otectus.originsguiplus.client.preview;

import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.otectus.originsguiplus.OriginsGuiPlusMod;
import com.otectus.originsguiplus.api.PreviewEquipment;
import com.otectus.originsguiplus.client.compat.SoftCompatVisuals;
import com.otectus.originsguiplus.client.compat.TownsteadCompat;
import com.otectus.originsguiplus.client.data.OriginEntry;
import com.otectus.originsguiplus.client.data.VisualPreviewProfile;
import com.otectus.originsguiplus.client.screen.GuiRenderUtils;
import com.otectus.originsguiplus.client.theme.GuiTheme;
import com.otectus.originsguiplus.client.theme.ThemeColor;
import com.otectus.originsguiplus.config.OriginsGuiPlusConfig;
import com.otectus.originsguiplus.config.OriginsGuiPlusConfig.PreviewRenderMode;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.model.ElytraModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.texture.OverlayTexture;
import io.github.edwinmindcraft.origins.api.origin.OriginLayer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.PlayerModelPart;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.DyeableLeatherItem;
import net.minecraft.world.item.ElytraItem;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.ForgeHooksClient;
import org.joml.Quaternionf;
import org.lwjgl.opengl.GL11;

import javax.annotation.Nullable;
import java.util.Locale;

/**
 * 3D player preview for the selection and view screens.
 * <p>
 * Two paths share one camera so switching between them never changes framing or facing:
 * <ul>
 *   <li><b>Entity path</b> (default): renders a {@link PreviewPlayer} through the game's entity renderer, the
 *   way the vanilla inventory does. MCA's villager-style player bodies, Townstead Roots race attachments
 *   (staged on the preview's own entity id), capes, cosmetic layers and equipment all appear as in-world.</li>
 *   <li><b>Model path</b>: the isolated vanilla {@link PlayerModel}, used for the Random silhouette and for
 *   origins whose preview needs translucency or texture overlays, or when the entity path is disabled or
 *   has thrown.</li>
 * </ul>
 * Both paths render on a private {@link PoseStack} seeded from the GUI's current matrix, so a failure inside
 * a third-party render layer can never leave the screen's own pose stack unbalanced.
 */
public final class PlayerPreviewRenderer {
    private static final ResourceLocation ELYTRA_TEXTURE = new ResourceLocation("textures/entity/elytra.png");
    /** Slight three-quarter turn so the front and one side read at once. */
    private static final float BASE_YAW_DEG = -22.0F;
    /** PlayerRenderer scales the player model by 15/16; the model path matches it. */
    private static final float PLAYER_RENDER_SCALE = 0.9375F;
    /** Depth for stage overlays (particles, badges); the figure's depth buffer is cleared before they draw. */
    private static final float OVERLAY_Z = 200.0F;

    private static boolean entityPathFailed;

    private final PreviewParticleSystem particleSystem = new PreviewParticleSystem();

    private float yawDegrees = BASE_YAW_DEG;
    private boolean autoRotate;
    private boolean showArmor;
    private boolean dragging;
    private double lastDragX;
    private boolean hasDraggedOnce;
    private float smoothScale = 1.0F;
    private long lastFrameNanos = System.nanoTime();

    @Nullable
    private PreviewPlayer previewPlayer;
    @Nullable
    private ResourceKey<OriginLayer> currentLayer;
    private InheritedLook inherited = InheritedLook.NONE;
    @Nullable
    private ClientLevel cachedLevel;
    @Nullable
    private PlayerModel<AbstractClientPlayer> wideModel;
    @Nullable
    private PlayerModel<AbstractClientPlayer> slimModel;
    @Nullable
    private HumanoidModel<AbstractClientPlayer> innerArmorModel;
    @Nullable
    private HumanoidModel<AbstractClientPlayer> outerArmorModel;
    @Nullable
    private ElytraModel<AbstractClientPlayer> elytraModel;

    public PlayerPreviewRenderer() {
        this.autoRotate = OriginsGuiPlusConfig.AUTO_ROTATE_PREVIEW.get();
        this.showArmor = !OriginsGuiPlusConfig.HIDE_ARMOR_IN_PREVIEW_BY_DEFAULT.get();
    }

    public void onOriginChanged() {
        this.particleSystem.reset();
    }

    public boolean isAutoRotate() {
        return autoRotate;
    }

    public void toggleAutoRotate() {
        autoRotate = !autoRotate;
    }

    public boolean isShowArmor() {
        return showArmor;
    }

    /**
     * The layer being chosen on this screen. Origins already chosen on other layers (the race, while picking a
     * class) then stay on the figure under the previewed origin. Null shows each origin on its own.
     */
    public void setCurrentLayer(@Nullable ResourceKey<OriginLayer> layer) {
        this.currentLayer = layer;
        this.inherited = InheritedLook.NONE;
    }

    public void setShowArmor(boolean show) {
        showArmor = show;
    }

    public void toggleShowArmor() {
        showArmor = !showArmor;
    }

    public void resetCamera() {
        yawDegrees = BASE_YAW_DEG;
        dragging = false;
    }

    /** Release per-entity third-party state staged for the preview (call when the screen closes). */
    public void close() {
        TownsteadCompat.clearPreview(PreviewPlayer.SYNTHETIC_ENTITY_ID);
        TownsteadCompat.clearPreviewParticles();
        previewPlayer = null;
        cachedLevel = null;
    }

    public boolean mouseClicked(double mouseX, double mouseY, int button, int stageX, int stageY, int stageW, int stageH) {
        if (button == 0 && mouseX >= stageX && mouseX < stageX + stageW && mouseY >= stageY && mouseY < stageY + stageH) {
            dragging = true;
            lastDragX = mouseX;
            return true;
        }
        return false;
    }

    public boolean mouseDragged(double mouseX, double mouseY, int button) {
        if (!dragging || button != 0) {
            return false;
        }
        double dx = mouseX - lastDragX;
        lastDragX = mouseX;
        yawDegrees = Mth.wrapDegrees(yawDegrees + (float) (dx * 1.15));
        hasDraggedOnce = true;
        return true;
    }

    public void mouseReleased(int button) {
        if (button == 0) {
            dragging = false;
        }
    }

    public void render(
            GuiGraphics g,
            Font font,
            int stageX,
            int stageY,
            int stageW,
            int stageH,
            int mouseX,
            int mouseY,
            float seconds,
            @Nullable OriginEntry entry
    ) {
        long now = System.nanoTime();
        float deltaSec = Math.min(0.1F, Math.max(0.001F, (now - lastFrameNanos) / 1_000_000_000.0F));
        lastFrameNanos = now;
        if (autoRotate && !dragging) {
            yawDegrees = Mth.wrapDegrees(yawDegrees + deltaSec * 28.0F);
        }

        GuiTheme theme = GuiTheme.get();
        theme.draw(g, "stage", stageX, stageY, stageW, stageH);
        int floorY = stageY + stageH - Math.max(14, stageH / 10);
        int pedestalW = Math.min(stageW - 16, 84);
        int pedestalH = Math.max(6, pedestalW / 6);
        theme.draw(g, "pedestal", stageX + (stageW - pedestalW) / 2, floorY - pedestalH / 2, pedestalW, pedestalH);

        if (entry == null) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) {
            return;
        }

        ensureModels(mc);
        inherited = InheritedLook.resolve(mc.player, currentLayer, inherited);
        VisualPreviewProfile profile = entry.random() ? entry.visualProfile() : inherited.merge(entry.visualProfile());
        float targetScale = entry.random() ? 1.0F : profile.entityScale();
        smoothScale += (targetScale - smoothScale) * Math.min(1.0F, deltaSec * 12.0F);

        g.enableScissor(stageX + 1, stageY + 1, stageX + stageW - 1, stageY + stageH - 1);
        try {
            boolean entityRendered = renderFigure(g, mc, stageX, stageY, stageW, stageH, floorY, mouseX, mouseY, seconds, entry, profile);
            if (!entry.random()) {
                // The figure's depth is already cleared, so motes drift in front of it.
                g.pose().pushPose();
                g.pose().translate(0.0F, 0.0F, OVERLAY_Z);
                particleSystem.updateAndRender(g, stageX, stageY, stageW, stageH, floorY, deltaSec, profile);
                g.pose().popPose();
                if (entityRendered && previewPlayer != null) {
                    // Flush queued GUI quads before PreviewParticles swaps projection matrix and viewport.
                    g.flush();
                    TownsteadCompat.renderPreviewParticles(g, previewPlayer, previewPlayer,
                            stageX + 1, stageY + 1, stageX + stageW - 1, stageY + stageH - 1);
                }
            } else {
                particleSystem.reset();
                TownsteadCompat.clearPreviewParticles();
            }
        } finally {
            g.disableScissor();
        }

        if (entry.random()) {
            g.pose().pushPose();
            g.pose().translate(stageX + stageW * 0.5F, stageY + stageH * 0.43F, 260.0F);
            g.pose().scale(2.4F, 2.4F, 1.0F);
            Component mark = Component.literal("?");
            g.drawString(font, mark, -font.width(mark) / 2, -4, theme.color(ThemeColor.RANDOM_MARK), true);
            g.pose().popPose();
        }

        g.pose().pushPose();
        g.pose().translate(0.0F, 0.0F, OVERLAY_Z);
        renderStageBadges(g, font, stageX, stageY, stageW, stageH, entry, profile);
        g.pose().popPose();
    }

    private boolean useEntityPath(OriginEntry entry, VisualPreviewProfile profile) {
        if (entityPathFailed || entry.random()) {
            return false;
        }
        PreviewRenderMode mode = OriginsGuiPlusConfig.PREVIEW_RENDER_MODE.get();
        return switch (mode) {
            case MODEL -> false;
            case ENTITY -> true;
            case AUTO -> !(profile.invisible() || profile.alpha() < 0.99F || !profile.textureOverlays().isEmpty());
        };
    }

    private boolean renderFigure(
            GuiGraphics g,
            Minecraft mc,
            int stageX,
            int stageY,
            int stageW,
            int stageH,
            int floorY,
            int mouseX,
            int mouseY,
            float seconds,
            OriginEntry entry,
            VisualPreviewProfile profile
    ) {
        PreviewPlayer dummy = getOrCreatePreviewPlayer(mc.level, mc.player);
        float ageInTicks = seconds * 20.0F;
        dummy.syncFrame((int) ageInTicks);

        // A standard 1.8-block player fills ~62% of the stage; very tall or tiny origins are refit so they
        // stay inside it, and the scale badge plus reference silhouette carry the true size.
        float standardPxPerBlock = Math.min(stageH * 0.36F, stageW * 0.6F);
        float fitModifier = smoothScale > 1.35F ? (1.35F / smoothScale) : (smoothScale < 0.45F ? (0.45F / smoothScale) : 1.0F);
        float pxPerBlock = standardPxPerBlock * smoothScale * fitModifier;
        float anchorX = stageX + stageW * 0.5F;
        float anchorY = floorY;

        // Head follows the cursor like the vanilla inventory figure, but stays neutral while dragging.
        float eyeY = anchorY - 1.62F * pxPerBlock;
        float headYaw = dragging ? 0.0F : (float) Math.atan((anchorX - mouseX) / 40.0F) * 20.0F;
        float headPitch = dragging ? 0.0F : -(float) Math.atan((eyeY - mouseY) / 40.0F) * 20.0F;

        PoseStack pose = new PoseStack();
        pose.last().pose().set(g.pose().last().pose());
        pose.last().normal().set(g.pose().last().normal());
        MultiBufferSource.BufferSource buffers = g.bufferSource();

        Lighting.setupForEntityInInventory();
        RenderSystem.enableDepthTest();
        try {
            boolean entityRendered = false;
            if (useEntityPath(entry, profile)) {
                entityRendered = renderEntityPath(g, mc, pose, buffers, dummy, entry, profile, anchorX, anchorY, pxPerBlock, headYaw, headPitch);
            }
            if (!entityRendered) {
                renderModelPath(mc, pose, buffers, dummy, entry, profile, anchorX, anchorY, pxPerBlock, headYaw, headPitch, ageInTicks, seconds);
            } else if (SoftCompatVisuals.runicWingsEnabled() && profile.hasRunicWings() && !profile.invisible()
                    && !profile.renderElytra() && !dummy.getItemBySlot(EquipmentSlot.CHEST).is(net.minecraft.world.item.Items.ELYTRA)) {
                // Runic Races' own wing layer resolves the race from the origin container, which the preview
                // entity does not have, so the previewed race's wings are drawn here in model space.
                pushModelSpace(pose, anchorX, anchorY, pxPerBlock);
                SoftCompatVisuals.renderRacialWings(profile.runicWingRaceName(), pose, buffers, LightTexture.FULL_BRIGHT,
                        ageInTicks, !dummy.getItemBySlot(EquipmentSlot.CHEST).isEmpty(), 1.0F);
                pose.popPose();
            }
            if (entityRendered && profile.selfGlow()) {
                renderGlowAura(pose, buffers, dummy, profile, anchorX, anchorY, pxPerBlock);
            }
            buffers.endBatch();
            return entityRendered;
        } finally {
            buffers.endBatch();
            // The figure sits at whatever depth its size needs; drop that depth so nothing drawn later
            // (overlays, widgets, tooltips) is hidden behind it. Earlier GUI pixels are already in colour.
            RenderSystem.clear(GL11.GL_DEPTH_BUFFER_BIT, Minecraft.ON_OSX);
            Lighting.setupFor3DItems();
            RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        }
    }

    /** Model-space transform shared by both paths: feet at the anchor, body yawed by the camera angle. */
    private void pushModelSpace(PoseStack pose, float anchorX, float anchorY, float pxPerBlock) {
        pose.pushPose();
        pose.translate(anchorX, anchorY, modelZ(pxPerBlock));
        pose.scale(pxPerBlock, pxPerBlock, -pxPerBlock);
        pose.mulPose(Axis.YP.rotationDegrees(yawDegrees));
        pose.scale(PLAYER_RENDER_SCALE, PLAYER_RENDER_SCALE, PLAYER_RENDER_SCALE);
        pose.translate(0.0F, -1.501F, 0.0F);
    }

    /**
     * Uniform scale (a squashed depth axis skews normals, which shows as patchy lighting and overlay z-fighting).
     * The figure is pushed forward by twice its block size so wings, tails and capes stay in front of the stage
     * drawn at z=0; its depth is cleared after the pass.
     */
    private static float modelZ(float pxPerBlock) {
        return 50.0F + pxPerBlock * 2.0F;
    }

    private boolean renderEntityPath(
            GuiGraphics g,
            Minecraft mc,
            PoseStack pose,
            MultiBufferSource.BufferSource buffers,
            PreviewPlayer dummy,
            OriginEntry entry,
            VisualPreviewProfile profile,
            float anchorX,
            float anchorY,
            float pxPerBlock,
            float headYaw,
            float headPitch
    ) {
        EntityRenderDispatcher dispatcher = mc.getEntityRenderDispatcher();
        boolean armor = showArmor && (!profile.invisible() || profile.invisibilityRendersArmor());
        dummy.setPreviewEquipment(armor, profile.renderElytra(), PreviewEquipment.forOrigin(entry.originId()));
        String root = SoftCompatVisuals.resolvePreviewRoot(entry.originId());
        TownsteadCompat.preparePreview(dummy.getId(), mc.player.getId(), root != null ? root : inherited.root());
        // yBodyRot 180 faces the camera in the inventory transform; the drag angle turns it from there.
        dummy.applyPreviewRotation(180.0F + yawDegrees, Mth.clamp(headYaw, -35.0F, 35.0F), Mth.clamp(headPitch, -25.0F, 25.0F));

        pose.pushPose();
        pose.translate(anchorX, anchorY, modelZ(pxPerBlock));
        pose.scale(pxPerBlock, pxPerBlock, -pxPerBlock);
        pose.mulPose(Axis.ZP.rotationDegrees(180.0F));
        boolean tinted = profile.hasModelColor();
        try {
            buffers.endBatch();
            dispatcher.overrideCameraOrientation(new Quaternionf());
            dispatcher.setRenderShadow(false);
            if (tinted) {
                RenderSystem.setShaderColor(profile.red(), profile.green(), profile.blue(), 1.0F);
            }
            RenderSystem.runAsFancy(() -> dispatcher.render(dummy, 0.0D, 0.0D, 0.0D, 0.0F, 1.0F, pose, buffers, LightTexture.FULL_BRIGHT));
            buffers.endBatch();
            return true;
        } catch (Throwable t) {
            entityPathFailed = true;
            OriginsGuiPlusMod.LOGGER.error("[OriginsGUI+] Entity preview rendering failed; using the model preview for this session", t);
            return false;
        } finally {
            if (tinted) {
                RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
            }
            dispatcher.setRenderShadow(true);
            pose.popPose();
        }
    }

    private void renderModelPath(
            Minecraft mc,
            PoseStack pose,
            MultiBufferSource.BufferSource buffers,
            PreviewPlayer dummy,
            OriginEntry entry,
            VisualPreviewProfile profile,
            float anchorX,
            float anchorY,
            float pxPerBlock,
            float headYaw,
            float headPitch,
            float ageInTicks,
            float seconds
    ) {
        PlayerModel<AbstractClientPlayer> playerModel = "slim".equals(dummy.getModelName()) ? slimModel : wideModel;
        if (playerModel == null) {
            return;
        }
        syncModelParts(playerModel, dummy);
        pushModelSpace(pose, anchorX, anchorY, pxPerBlock);
        try {
            playerModel.young = false;
            playerModel.crouching = false;
            playerModel.riding = false;
            playerModel.attackTime = 0.0F;
            playerModel.setupAnim(dummy, 0.0F, 0.0F, ageInTicks, Mth.clamp(headYaw, -35.0F, 35.0F), Mth.clamp(headPitch, -25.0F, 25.0F));
            ResourceLocation skin = dummy.getSkinTextureLocation();

            if (entry.random()) {
                float pulse = 0.72F + 0.15F * Mth.sin(seconds * 2.6F);
                VertexConsumer consumer = buffers.getBuffer(RenderType.entityTranslucent(skin));
                playerModel.renderToBuffer(pose, consumer, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY,
                        0.28F * pulse, 0.34F * pulse, 0.48F * pulse, 0.55F);
                return;
            }

            float r = profile.red();
            float gr = profile.green();
            float b = profile.blue();
            float a = profile.effectiveAlpha();

            playerModel.renderToBuffer(pose, buffers.getBuffer(RenderType.entityTranslucent(skin)), LightTexture.FULL_BRIGHT,
                    OverlayTexture.NO_OVERLAY, r, gr, b, a);

            for (VisualPreviewProfile.OverlaySpec overlay : profile.textureOverlays()) {
                try {
                    float scroll = (seconds * overlay.speed() * 10.0F) % 1.0F;
                    RenderType overlayType = overlay.swirl()
                            ? RenderType.energySwirl(overlay.texture(), scroll, scroll)
                            : RenderType.entityTranslucent(overlay.texture());
                    pose.pushPose();
                    if (overlay.swirl()) {
                        pose.scale(1.03F, 1.03F, 1.03F);
                    }
                    playerModel.renderToBuffer(pose, buffers.getBuffer(overlayType), LightTexture.FULL_BRIGHT,
                            OverlayTexture.NO_OVERLAY, r, gr, b, Math.min(a, overlay.alpha()));
                    pose.popPose();
                } catch (Throwable ignored) {
                }
            }

            boolean hasChestElytra = false;
            boolean hasChestArmor = false;
            if (showArmor && (!profile.invisible() || profile.invisibilityRendersArmor())) {
                ItemStack chest = mc.player.getItemBySlot(EquipmentSlot.CHEST);
                hasChestArmor = !chest.isEmpty();
                hasChestElytra = chest.getItem() instanceof ElytraItem;
                renderEquippedArmor(mc.player, dummy, playerModel, pose, buffers, a);
            }

            if ((profile.renderElytra() || hasChestElytra) && elytraModel != null) {
                ResourceLocation elytraTex = profile.elytraTexture() != null
                        ? profile.elytraTexture()
                        : (dummy.isElytraLoaded() && dummy.getElytraTextureLocation() != null ? dummy.getElytraTextureLocation() : ELYTRA_TEXTURE);
                renderElytra(dummy, pose, buffers, elytraTex, a);
            } else if (SoftCompatVisuals.runicWingsEnabled() && profile.hasRunicWings() && !profile.invisible()) {
                SoftCompatVisuals.renderRacialWings(profile.runicWingRaceName(), pose, buffers, LightTexture.FULL_BRIGHT,
                        ageInTicks, hasChestArmor, a);
            }

            if (profile.selfGlow()) {
                buffers.endBatch();
                pose.pushPose();
                pose.scale(1.045F, 1.045F, 1.045F);
                playerModel.renderToBuffer(pose, buffers.getBuffer(RenderType.entityTranslucent(skin)), LightTexture.FULL_BRIGHT,
                        OverlayTexture.NO_OVERLAY, profile.glowR(), profile.glowG(), profile.glowB(), 0.30F);
                pose.popPose();
            }
        } finally {
            pose.popPose();
        }
    }

    private void renderGlowAura(
            PoseStack pose,
            MultiBufferSource.BufferSource buffers,
            PreviewPlayer dummy,
            VisualPreviewProfile profile,
            float anchorX,
            float anchorY,
            float pxPerBlock
    ) {
        PlayerModel<AbstractClientPlayer> model = "slim".equals(dummy.getModelName()) ? slimModel : wideModel;
        if (model == null) {
            return;
        }
        pushModelSpace(pose, anchorX, anchorY, pxPerBlock);
        try {
            pose.scale(1.06F, 1.06F, 1.06F);
            model.setupAnim(dummy, 0.0F, 0.0F, dummy.tickCount, 0.0F, 0.0F);
            model.renderToBuffer(pose, buffers.getBuffer(RenderType.entityTranslucent(dummy.getSkinTextureLocation())),
                    LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, profile.glowR(), profile.glowG(), profile.glowB(), 0.30F);
            buffers.endBatch();
        } finally {
            pose.popPose();
        }
    }

    private void renderEquippedArmor(
            AbstractClientPlayer realPlayer,
            PreviewPlayer dummy,
            PlayerModel<AbstractClientPlayer> playerModel,
            PoseStack poseStack,
            MultiBufferSource bufferSource,
            float alpha
    ) {
        if (innerArmorModel == null || outerArmorModel == null) {
            return;
        }
        renderArmorSlot(realPlayer, dummy, playerModel, poseStack, bufferSource, EquipmentSlot.HEAD, outerArmorModel, alpha);
        renderArmorSlot(realPlayer, dummy, playerModel, poseStack, bufferSource, EquipmentSlot.CHEST, outerArmorModel, alpha);
        renderArmorSlot(realPlayer, dummy, playerModel, poseStack, bufferSource, EquipmentSlot.LEGS, innerArmorModel, alpha);
        renderArmorSlot(realPlayer, dummy, playerModel, poseStack, bufferSource, EquipmentSlot.FEET, outerArmorModel, alpha);
    }

    private void renderArmorSlot(
            AbstractClientPlayer realPlayer,
            PreviewPlayer dummy,
            PlayerModel<AbstractClientPlayer> playerModel,
            PoseStack poseStack,
            MultiBufferSource bufferSource,
            EquipmentSlot slot,
            HumanoidModel<AbstractClientPlayer> armorModel,
            float alpha
    ) {
        try {
            ItemStack stack = realPlayer.getItemBySlot(slot);
            if (stack.isEmpty() || !(stack.getItem() instanceof ArmorItem armorItem) || armorItem.getEquipmentSlot() != slot) {
                return;
            }
            playerModel.copyPropertiesTo(armorModel);
            armorModel.setAllVisible(false);
            switch (slot) {
                case HEAD -> {
                    armorModel.head.visible = true;
                    armorModel.hat.visible = true;
                }
                case CHEST -> {
                    armorModel.body.visible = true;
                    armorModel.rightArm.visible = true;
                    armorModel.leftArm.visible = true;
                }
                case LEGS -> {
                    armorModel.body.visible = true;
                    armorModel.rightLeg.visible = true;
                    armorModel.leftLeg.visible = true;
                }
                case FEET -> {
                    armorModel.rightLeg.visible = true;
                    armorModel.leftLeg.visible = true;
                }
                default -> {
                    return;
                }
            }

            boolean inner = slot == EquipmentSlot.LEGS;
            String defaultTex = ForgeHooksClient.getArmorTexture(
                    dummy, stack,
                    "minecraft:textures/models/armor/" + armorItem.getMaterial().getName() + "_layer_" + (inner ? 2 : 1) + ".png",
                    slot, null
            );
            ResourceLocation armorLoc = ResourceLocation.tryParse(defaultTex);
            if (armorLoc == null) {
                return;
            }
            float r = 1.0F;
            float g = 1.0F;
            float b = 1.0F;
            if (armorItem instanceof DyeableLeatherItem dyeable) {
                int color = dyeable.getColor(stack);
                r = (color >> 16 & 255) / 255.0F;
                g = (color >> 8 & 255) / 255.0F;
                b = (color & 255) / 255.0F;
            }
            armorModel.renderToBuffer(poseStack, bufferSource.getBuffer(RenderType.entityTranslucent(armorLoc)),
                    LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, r, g, b, alpha);
        } catch (Throwable ignored) {
        }
    }

    private void renderElytra(PreviewPlayer dummy, PoseStack poseStack, MultiBufferSource bufferSource, ResourceLocation texture, float alpha) {
        if (elytraModel == null) {
            return;
        }
        try {
            poseStack.pushPose();
            poseStack.translate(0.0F, 0.0F, 0.125F);
            elytraModel.setupAnim(dummy, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F);
            elytraModel.renderToBuffer(poseStack, bufferSource.getBuffer(RenderType.entityTranslucent(texture)),
                    LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, alpha);
            poseStack.popPose();
        } catch (Throwable ignored) {
        }
    }

    private void renderStageBadges(
            GuiGraphics g,
            Font font,
            int stageX,
            int stageY,
            int stageW,
            int stageH,
            OriginEntry entry,
            VisualPreviewProfile profile
    ) {
        int badgeY = stageY + 6;
        if (!entry.random()) {
            int leftX = stageX + 6;
            if (profile.hasScaleChange()) {
                String scaleStr = String.format(Locale.ROOT, "%.2f", profile.entityScale());
                String blocksStr = String.format(Locale.ROOT, "%.1f", profile.approxBlockHeight());
                Component badge = Component.translatable("gui.originsguiplus.preview.height_badge", blocksStr, scaleStr);
                if (GuiRenderUtils.badgeWidth(font, badge) > stageW / 2 + 20) {
                    badge = Component.translatable("gui.originsguiplus.preview.height_badge.short", blocksStr);
                }
                GuiRenderUtils.drawBadge(g, font, badge, leftX, badgeY, ThemeColor.BADGE_SCALE);
            }
            Component rightBadge = null;
            ThemeColor rightColor = ThemeColor.BADGE_TEXT;
            if (profile.invisible()) {
                rightBadge = Component.translatable("gui.originsguiplus.preview.ghosted_badge");
                rightColor = ThemeColor.BADGE_GHOST;
            } else if (profile.renderElytra()) {
                rightBadge = Component.translatable("gui.originsguiplus.preview.elytra_badge");
                rightColor = ThemeColor.BADGE_WINGS;
            } else if (profile.hasRunicWings()) {
                rightBadge = Component.translatable("gui.originsguiplus.preview.wings_badge");
                rightColor = ThemeColor.BADGE_WINGS;
            }
            if (rightBadge != null) {
                int bw = GuiRenderUtils.badgeWidth(font, rightBadge);
                GuiRenderUtils.drawBadge(g, font, rightBadge, stageX + stageW - bw - 6, badgeY, rightColor);
            }
        }

        if (!hasDraggedOnce) {
            Component hint = Component.translatable("gui.originsguiplus.preview.drag_hint");
            GuiRenderUtils.stageText(g, font, hint, stageX + (stageW - font.width(hint)) / 2, stageY + stageH - font.lineHeight - 3,
                    ThemeColor.STAGE_HINT);
        }
    }

    private void ensureModels(Minecraft mc) {
        if (wideModel != null && slimModel != null && innerArmorModel != null && outerArmorModel != null && elytraModel != null) {
            return;
        }
        EntityModelSet modelSet = mc.getEntityModels();
        wideModel = new PlayerModel<>(modelSet.bakeLayer(ModelLayers.PLAYER), false);
        slimModel = new PlayerModel<>(modelSet.bakeLayer(ModelLayers.PLAYER_SLIM), true);
        innerArmorModel = new HumanoidModel<>(modelSet.bakeLayer(ModelLayers.PLAYER_INNER_ARMOR));
        outerArmorModel = new HumanoidModel<>(modelSet.bakeLayer(ModelLayers.PLAYER_OUTER_ARMOR));
        elytraModel = new ElytraModel<>(modelSet.bakeLayer(ModelLayers.ELYTRA));
    }

    private PreviewPlayer getOrCreatePreviewPlayer(ClientLevel level, AbstractClientPlayer realPlayer) {
        if (previewPlayer == null || cachedLevel != level || previewPlayer.sourcePlayer() != realPlayer) {
            cachedLevel = level;
            previewPlayer = new PreviewPlayer(level, realPlayer);
        }
        return previewPlayer;
    }

    private static void syncModelParts(PlayerModel<AbstractClientPlayer> model, PreviewPlayer player) {
        model.setAllVisible(true);
        model.hat.visible = player.isModelPartShown(PlayerModelPart.HAT);
        model.jacket.visible = player.isModelPartShown(PlayerModelPart.JACKET);
        model.leftPants.visible = player.isModelPartShown(PlayerModelPart.LEFT_PANTS_LEG);
        model.rightPants.visible = player.isModelPartShown(PlayerModelPart.RIGHT_PANTS_LEG);
        model.leftSleeve.visible = player.isModelPartShown(PlayerModelPart.LEFT_SLEEVE);
        model.rightSleeve.visible = player.isModelPartShown(PlayerModelPart.RIGHT_SLEEVE);
    }
}
