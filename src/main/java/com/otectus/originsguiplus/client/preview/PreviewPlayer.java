package com.otectus.originsguiplus.client.preview;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.PlayerModelPart;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nullable;
import java.util.Map;

/**
 * Client-only stand-in for the local player, rendered by the preview stage and never added to a level.
 * <p>
 * It shares the real player's {@link com.mojang.authlib.GameProfile} so renderers that key appearance by
 * UUID (MCA's villager-style player model and genetics, skins, capes) draw it exactly like the real player,
 * while its own synthetic entity id lets per-entity stores (Townstead Roots) hold a previewed race without
 * touching the real player's data. Equipment is copied into its own inventory only; the real player is
 * never mutated.
 */
public final class PreviewPlayer extends RemotePlayer {
    public static final int SYNTHETIC_ENTITY_ID = -9001;

    private final AbstractClientPlayer sourcePlayer;

    public PreviewPlayer(ClientLevel level, AbstractClientPlayer sourcePlayer) {
        super(level, sourcePlayer.getGameProfile());
        this.sourcePlayer = sourcePlayer;
        this.setId(SYNTHETIC_ENTITY_ID);
        this.setPos(sourcePlayer.getX(), sourcePlayer.getY(), sourcePlayer.getZ());
        this.xo = getX();
        this.yo = getY();
        this.zo = getZ();
        this.noPhysics = true;
    }

    public AbstractClientPlayer sourcePlayer() {
        return sourcePlayer;
    }

    /** Follow the real player's position (biome/light-aware layers) and drive idle animation time. */
    public void syncFrame(int ageTicks) {
        this.setPosRaw(sourcePlayer.getX(), sourcePlayer.getY(), sourcePlayer.getZ());
        this.xo = getX();
        this.yo = getY();
        this.zo = getZ();
        this.xOld = getX();
        this.yOld = getY();
        this.zOld = getZ();
        // The cape layer swings by (cloak position - entity position); left at the origin while the stand-in
        // follows the real player, that offset is huge and flings the cape upward. Pin it to the body.
        this.xCloak = this.xCloakO = getX();
        this.yCloak = this.yCloakO = getY();
        this.zCloak = this.zCloakO = getZ();
        this.bob = this.oBob = 0.0F;
        this.walkDist = this.walkDistO = 0.0F;
        this.tickCount = Math.max(0, ageTicks);
    }

    /**
     * Writes straight into this dummy's inventory lists (not {@code setItemSlot}) so no equip sounds,
     * attribute updates or events fire. {@code shown} (from {@link com.otectus.originsguiplus.api.PreviewEquipment})
     * replaces the real player's armour and fills the hands; its armour obeys {@code showArmor} too.
     */
    public void setPreviewEquipment(boolean showArmor, boolean forceElytra, Map<EquipmentSlot, ItemStack> shown) {
        Inventory inv = getInventory();
        boolean dressed = shown.keySet().stream().anyMatch(slot -> slot.getType() == EquipmentSlot.Type.ARMOR);
        for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.FEET, EquipmentSlot.LEGS, EquipmentSlot.CHEST, EquipmentSlot.HEAD}) {
            ItemStack stack = !showArmor ? ItemStack.EMPTY
                    : dressed ? shown.getOrDefault(slot, ItemStack.EMPTY)
                    : sourcePlayer.getItemBySlot(slot).copy();
            inv.armor.set(slot.getIndex(), stack);
        }
        if (forceElytra && !inv.armor.get(EquipmentSlot.CHEST.getIndex()).is(net.minecraft.world.item.Items.ELYTRA)) {
            inv.armor.set(EquipmentSlot.CHEST.getIndex(), new ItemStack(net.minecraft.world.item.Items.ELYTRA));
        }
        inv.items.set(inv.selected, shown.getOrDefault(EquipmentSlot.MAINHAND, ItemStack.EMPTY));
        inv.offhand.set(0, shown.getOrDefault(EquipmentSlot.OFFHAND, ItemStack.EMPTY));
    }

    /** Pose the dummy for a GUI render: body yaw, plus head yaw/pitch relative to the body. */
    public void applyPreviewRotation(float bodyYaw, float headYawOffset, float headPitch) {
        this.yBodyRot = bodyYaw;
        this.yBodyRotO = bodyYaw;
        this.setYRot(bodyYaw + headYawOffset);
        this.yRotO = getYRot();
        this.yHeadRot = getYRot();
        this.yHeadRotO = getYRot();
        this.setXRot(headPitch);
        this.xRotO = headPitch;
    }

    @Override
    public ResourceLocation getSkinTextureLocation() {
        return sourcePlayer.getSkinTextureLocation();
    }

    @Override
    public String getModelName() {
        return sourcePlayer.getModelName();
    }

    @Override
    public boolean isSkinLoaded() {
        return sourcePlayer.isSkinLoaded();
    }

    @Override
    @Nullable
    public ResourceLocation getCloakTextureLocation() {
        return sourcePlayer.getCloakTextureLocation();
    }

    @Override
    @Nullable
    public ResourceLocation getElytraTextureLocation() {
        return sourcePlayer.getElytraTextureLocation();
    }

    @Override
    public boolean isModelPartShown(PlayerModelPart part) {
        return sourcePlayer.isModelPartShown(part);
    }

    @Override
    public boolean isSpectator() {
        return false;
    }

    @Override
    public boolean isCrouching() {
        return false;
    }

    @Override
    public boolean isShiftKeyDown() {
        return false;
    }

    @Override
    public boolean isFallFlying() {
        return false;
    }

    @Override
    public boolean isVisuallySwimming() {
        return false;
    }

    @Override
    public boolean isPassenger() {
        return false;
    }

    @Override
    public boolean isSleeping() {
        return false;
    }

    @Override
    public boolean isUsingItem() {
        return false;
    }

    @Override
    public boolean isInvisible() {
        return false;
    }

    @Override
    public boolean isOnFire() {
        return false;
    }

    @Override
    public boolean isCurrentlyGlowing() {
        return false;
    }

    @Override
    public boolean shouldShowName() {
        return false;
    }

    @Override
    public float getAttackAnim(float partialTick) {
        return 0.0F;
    }
}
