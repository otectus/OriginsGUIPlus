package com.otectus.originsguiplus.client.api;

import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.otectus.originsguiplus.OriginsGuiPlusMod;
import com.otectus.originsguiplus.client.compat.SoftCompatVisuals;
import com.otectus.originsguiplus.client.compat.TownsteadCompat;
import com.otectus.originsguiplus.client.data.OriginEntry;
import com.otectus.originsguiplus.client.data.OriginMetadataCache;
import com.otectus.originsguiplus.client.data.VisualPreviewProfile;
import com.otectus.originsguiplus.client.preview.PreviewPlayer;
import io.github.edwinmindcraft.origins.api.origin.Origin;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.model.ElytraModel;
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
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.PlayerModelPart;
import net.minecraft.world.item.ItemStack;
import org.joml.Quaternionf;
import org.lwjgl.opengl.GL11;

import javax.annotation.Nullable;
import java.util.Map;

/**
 * Reusable client-only origin inspection and isolated preview helpers for companion UIs.
 * Does not mutate live player state or add preview entities to the world.
 */
public final class OriginPresentation {
    private static final ResourceLocation ELYTRA_TEXTURE = new ResourceLocation("textures/entity/elytra.png");
    private static final float PLAYER_RENDER_SCALE = 0.9375F;

    private OriginPresentation() {}

    /** Synthetic entity id used by {@link IsolatedPreview} when staging Townstead preview looks. */
    public static int previewEntityId() {
        return PreviewPlayer.SYNTHETIC_ENTITY_ID;
    }

    /** Builds a read-only presentation entry (name, description, powers, badges, visual profile) for one origin. */
    public static OriginEntry inspect(Holder<Origin> originHolder, @Nullable Player player) {
        return OriginMetadataCache.buildSingleEntry(originHolder, player);
    }

    /** Returns true when Runic Races' own client wing layer is enabled (false when disabled in favor of Townstead wings). */
    public static boolean runicWingsEnabled() {
        return SoftCompatVisuals.runicWingsEnabled();
    }

    /**
     * Stateful isolated preview renderer backed by {@link PreviewPlayer}, safe to reuse across frames
     * and explicitly closed when the hosting screen closes.
     */
    public static final class IsolatedPreview implements AutoCloseable {
        @Nullable
        private PreviewPlayer dummy;
        @Nullable
        private ClientLevel cachedLevel;
        @Nullable
        private PlayerModel<AbstractClientPlayer> wideModel;
        @Nullable
        private PlayerModel<AbstractClientPlayer> slimModel;
        @Nullable
        private ElytraModel<AbstractClientPlayer> elytraModel;
        private boolean entityPathFailed;
        private final long createdNanos = System.nanoTime();

        public void render(
                GuiGraphics g,
                int stageX, int stageY, int stageW, int stageH,
                int floorY,
                float yawDegrees,
                float zoom,
                float headYawDeg,
                float headPitchDeg,
                boolean forceVanillaModel,
                @Nullable VisualPreviewProfile profile,
                @Nullable String stagedRootId,
                Map<EquipmentSlot, ItemStack> equipment,
                boolean showArmor,
                float scaleMultiplier
        ) {
            render(g, stageX, stageY, stageW, stageH, floorY, yawDegrees, zoom, headYawDeg, headPitchDeg,
                    forceVanillaModel, profile, stagedRootId, null, equipment, showArmor, scaleMultiplier);
        }

        /**
         * Renders an isolated player figure in the given stage rectangle using either the full entity renderer
         * (MCA player body, Townstead Root attachments, equipment) or the isolated vanilla PlayerModel (for
         * Vanilla model mode, translucent/ghostly races, or Apugli texture overlays).
         *
         * @param beforeEntityRender optional callback invoked on the client thread right before entity rendering
         *                           so a host can copy custom draft Townstead genes onto {@link #previewEntityId()}
         */
        public void render(
                GuiGraphics g,
                int stageX, int stageY, int stageW, int stageH,
                int floorY,
                float yawDegrees,
                float zoom,
                float headYawDeg,
                float headPitchDeg,
                boolean forceVanillaModel,
                @Nullable VisualPreviewProfile profile,
                @Nullable String stagedRootId,
                @Nullable Runnable beforeEntityRender,
                Map<EquipmentSlot, ItemStack> equipment,
                boolean showArmor,
                float scaleMultiplier
        ) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.player == null || mc.level == null) {
                return;
            }
            ensureModels(mc);
            PreviewPlayer player = getOrCreate(mc.level, mc.player);
            float seconds = (System.nanoTime() - createdNanos) / 1_000_000_000.0F;
            float ageInTicks = seconds * 20.0F;
            player.syncFrame((int) ageInTicks);

            VisualPreviewProfile effective = profile != null ? profile : VisualPreviewProfile.DEFAULT;
            float clampedScale = Mth.clamp(Float.isFinite(scaleMultiplier) && scaleMultiplier > 0.1F ? scaleMultiplier : 1.0F, 0.35F, 2.0F);
            float rawHeight = 1.8F;
            float basePx = Math.min(stageH * 0.36F, stageW * 0.56F) * zoom;
            float availableH = Math.max(40.0F, (floorY - stageY - 24));
            float fitCap = availableH * 0.88F / rawHeight;
            float pxPerBlock = Math.min(basePx * clampedScale, fitCap * Math.max(1.0F, zoom));
            if (rawHeight * clampedScale < 0.95F) {
                float minVisualPx = availableH * 0.34F / rawHeight;
                pxPerBlock = Math.max(pxPerBlock, minVisualPx * zoom);
            }
            float anchorX = stageX + stageW * 0.5F;
            float anchorY = floorY;
            float z = 50.0F + pxPerBlock * 2.0F;

            PoseStack pose = new PoseStack();
            pose.last().pose().set(g.pose().last().pose());
            pose.last().normal().set(g.pose().last().normal());
            MultiBufferSource.BufferSource buffers = g.bufferSource();

            boolean needsModelPath = forceVanillaModel || entityPathFailed
                    || effective.invisible() || effective.alpha() < 0.99F || !effective.textureOverlays().isEmpty();

            Lighting.setupForEntityInInventory();
            RenderSystem.enableDepthTest();
            try {
                boolean entityDrawn = false;
                if (!needsModelPath) {
                    entityDrawn = renderEntity(mc, pose, buffers, player, effective, stagedRootId, beforeEntityRender,
                            equipment, showArmor, anchorX, anchorY, z, pxPerBlock, yawDegrees, headYawDeg, headPitchDeg);
                }
                if (!entityDrawn) {
                    renderModel(pose, buffers, player, effective, equipment, showArmor,
                            anchorX, anchorY, z, pxPerBlock, yawDegrees, headYawDeg, headPitchDeg, ageInTicks, seconds);
                } else if (SoftCompatVisuals.runicWingsEnabled() && effective.hasRunicWings() && !effective.invisible()
                        && !effective.renderElytra()) {
                    pushModelSpace(pose, anchorX, anchorY, z, pxPerBlock, yawDegrees);
                    SoftCompatVisuals.renderRacialWings(effective.runicWingRaceName(), pose, buffers, LightTexture.FULL_BRIGHT,
                            ageInTicks, showArmor && equipment.containsKey(EquipmentSlot.CHEST), 1.0F);
                    pose.popPose();
                }
                buffers.endBatch();
                if (entityDrawn) {
                    g.flush();
                    TownsteadCompat.renderPreviewParticles(g, player, player,
                            stageX + 1, stageY + 1, stageX + stageW - 1, stageY + stageH - 1);
                }
            } finally {
                buffers.endBatch();
                RenderSystem.clear(GL11.GL_DEPTH_BUFFER_BIT, Minecraft.ON_OSX);
                Lighting.setupFor3DItems();
                RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
            }
        }

        private boolean renderEntity(
                Minecraft mc, PoseStack pose, MultiBufferSource.BufferSource buffers, PreviewPlayer player,
                VisualPreviewProfile profile, @Nullable String stagedRootId, @Nullable Runnable beforeEntityRender,
                Map<EquipmentSlot, ItemStack> equipment, boolean showArmor,
                float anchorX, float anchorY, float z, float pxPerBlock,
                float yawDegrees, float headYawDeg, float headPitchDeg
        ) {
            EntityRenderDispatcher dispatcher = mc.getEntityRenderDispatcher();
            boolean armor = showArmor && (!profile.invisible() || profile.invisibilityRendersArmor());
            player.setPreviewEquipment(armor, profile.renderElytra(), equipment);
            if (beforeEntityRender != null) {
                beforeEntityRender.run();
            } else {
                TownsteadCompat.preparePreview(player.getId(), mc.player.getId(),
                        (stagedRootId != null && !stagedRootId.isEmpty()) ? stagedRootId : null);
            }
            player.applyPreviewRotation(180.0F + yawDegrees, Mth.clamp(headYawDeg, -35.0F, 35.0F), Mth.clamp(headPitchDeg, -20.0F, 20.0F));
            pose.pushPose();
            pose.translate(anchorX, anchorY, z);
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
                RenderSystem.runAsFancy(() -> dispatcher.render(player, 0.0D, 0.0D, 0.0D, 0.0F, 1.0F, pose, buffers, LightTexture.FULL_BRIGHT));
                buffers.endBatch();
                return true;
            } catch (Throwable t) {
                entityPathFailed = true;
                OriginsGuiPlusMod.LOGGER.warn("[OriginsGUI+] Isolated entity preview failed; falling back to model path: {}", t.toString());
                return false;
            } finally {
                if (tinted) {
                    RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
                }
                dispatcher.setRenderShadow(true);
                pose.popPose();
            }
        }

        private void renderModel(
                PoseStack pose, MultiBufferSource.BufferSource buffers, PreviewPlayer player,
                VisualPreviewProfile profile, Map<EquipmentSlot, ItemStack> equipment, boolean showArmor,
                float anchorX, float anchorY, float z, float pxPerBlock,
                float yawDegrees, float headYawDeg, float headPitchDeg, float ageInTicks, float seconds
        ) {
            PlayerModel<AbstractClientPlayer> model = "slim".equals(player.getModelName()) ? slimModel : wideModel;
            if (model == null) {
                return;
            }
            model.setAllVisible(true);
            model.hat.visible = player.isModelPartShown(PlayerModelPart.HAT);
            model.jacket.visible = player.isModelPartShown(PlayerModelPart.JACKET);
            model.leftPants.visible = player.isModelPartShown(PlayerModelPart.LEFT_PANTS_LEG);
            model.rightPants.visible = player.isModelPartShown(PlayerModelPart.RIGHT_PANTS_LEG);
            model.leftSleeve.visible = player.isModelPartShown(PlayerModelPart.LEFT_SLEEVE);
            model.rightSleeve.visible = player.isModelPartShown(PlayerModelPart.RIGHT_SLEEVE);

            pushModelSpace(pose, anchorX, anchorY, z, pxPerBlock, yawDegrees);
            try {
                model.young = false;
                model.crouching = false;
                model.riding = false;
                model.attackTime = 0.0F;
                model.setupAnim(player, 0.0F, 0.0F, ageInTicks, Mth.clamp(headYawDeg, -35.0F, 35.0F), Mth.clamp(headPitchDeg, -20.0F, 20.0F));
                ResourceLocation skin = player.getSkinTextureLocation();
                float r = profile.red(), gr = profile.green(), b = profile.blue(), a = profile.effectiveAlpha();
                model.renderToBuffer(pose, buffers.getBuffer(RenderType.entityTranslucent(skin)),
                        LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, r, gr, b, a);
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
                        model.renderToBuffer(pose, buffers.getBuffer(overlayType),
                                LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, r, gr, b, Math.min(a, overlay.alpha()));
                        pose.popPose();
                    } catch (Throwable ignored) {
                    }
                }
                if (profile.renderElytra() && elytraModel != null) {
                    ResourceLocation tex = profile.elytraTexture() != null ? profile.elytraTexture() : ELYTRA_TEXTURE;
                    pose.pushPose();
                    pose.translate(0.0F, 0.0F, 0.125F);
                    elytraModel.setupAnim(player, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F);
                    elytraModel.renderToBuffer(pose, buffers.getBuffer(RenderType.entityTranslucent(tex)),
                            LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, a);
                    pose.popPose();
                } else if (SoftCompatVisuals.runicWingsEnabled() && profile.hasRunicWings() && !profile.invisible()) {
                    SoftCompatVisuals.renderRacialWings(profile.runicWingRaceName(), pose, buffers, LightTexture.FULL_BRIGHT,
                            ageInTicks, showArmor && equipment.containsKey(EquipmentSlot.CHEST), a);
                }
                if (profile.selfGlow()) {
                    buffers.endBatch();
                    pose.pushPose();
                    pose.scale(1.045F, 1.045F, 1.045F);
                    model.renderToBuffer(pose, buffers.getBuffer(RenderType.entityTranslucent(skin)),
                            LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, profile.glowR(), profile.glowG(), profile.glowB(), 0.30F);
                    pose.popPose();
                }
            } finally {
                pose.popPose();
            }
        }

        private static void pushModelSpace(PoseStack pose, float anchorX, float anchorY, float z, float pxPerBlock, float yawDegrees) {
            pose.pushPose();
            pose.translate(anchorX, anchorY, z);
            pose.scale(pxPerBlock, pxPerBlock, -pxPerBlock);
            pose.mulPose(Axis.YP.rotationDegrees(yawDegrees));
            pose.scale(PLAYER_RENDER_SCALE, PLAYER_RENDER_SCALE, PLAYER_RENDER_SCALE);
            pose.translate(0.0F, -1.501F, 0.0F);
        }

        private void ensureModels(Minecraft mc) {
            if (wideModel != null && slimModel != null && elytraModel != null) {
                return;
            }
            EntityModelSet set = mc.getEntityModels();
            wideModel = new PlayerModel<>(set.bakeLayer(ModelLayers.PLAYER), false);
            slimModel = new PlayerModel<>(set.bakeLayer(ModelLayers.PLAYER_SLIM), true);
            elytraModel = new ElytraModel<>(set.bakeLayer(ModelLayers.ELYTRA));
        }

        private PreviewPlayer getOrCreate(ClientLevel level, AbstractClientPlayer realPlayer) {
            if (dummy == null || cachedLevel != level || dummy.sourcePlayer() != realPlayer) {
                cachedLevel = level;
                dummy = new PreviewPlayer(level, realPlayer);
            }
            return dummy;
        }

        @Override
        public void close() {
            TownsteadCompat.clearPreview(PreviewPlayer.SYNTHETIC_ENTITY_ID);
            TownsteadCompat.clearPreviewParticles();
            dummy = null;
            cachedLevel = null;
        }
    }
}
