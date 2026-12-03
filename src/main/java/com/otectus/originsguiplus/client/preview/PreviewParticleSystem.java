package com.otectus.originsguiplus.client.preview;

import com.otectus.originsguiplus.client.data.VisualPreviewProfile;
import io.github.edwinmindcraft.apoli.common.power.configuration.ParticleConfiguration;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Lightweight, scissor-safe 2D GUI particle preview emitter for Apoli {@code particle} powers.
 */
public final class PreviewParticleSystem {
    private static final int MAX_PARTICLES = 28;

    private static final class Particle {
        float x;
        float y;
        float vx;
        float vy;
        float size;
        int rgb;
        float ageSec;
        float maxAgeSec;
    }

    private final List<Particle> particles = new ArrayList<>(MAX_PARTICLES);
    private float spawnAccumulator;
    private Object lastProfileIdentity;

    public void reset() {
        particles.clear();
        spawnAccumulator = 0.0F;
        lastProfileIdentity = null;
    }

    public void updateAndRender(
            GuiGraphics guiGraphics,
            int stageX,
            int stageY,
            int stageW,
            int stageH,
            int floorY,
            float deltaSeconds,
            VisualPreviewProfile profile
    ) {
        if (profile != lastProfileIdentity) {
            particles.clear();
            spawnAccumulator = 0.0F;
            lastProfileIdentity = profile;
        }
        List<ParticleConfiguration> configs = profile.particles();
        if (configs.isEmpty()) {
            particles.clear();
            return;
        }

        float dt = Math.min(0.1F, Math.max(0.001F, deltaSeconds));

        spawnAccumulator += dt * 10.0F;
        if (spawnAccumulator >= 1.0F && particles.size() < MAX_PARTICLES) {
            int spawns = Math.min(2, (int) spawnAccumulator);
            spawnAccumulator -= spawns;
            ThreadLocalRandom rng = ThreadLocalRandom.current();
            float centerX = stageX + stageW * 0.5F;
            float baseBottomY = floorY;
            float modelHeightPx = Math.min(stageH * 0.68F, Math.max(24.0F, stageH * 0.52F * profile.entityScale()));

            for (int i = 0; i < spawns && particles.size() < MAX_PARTICLES; i++) {
                ParticleConfiguration cfg = configs.get(rng.nextInt(configs.size()));
                if (cfg.count() <= 0) {
                    continue;
                }
                Particle p = new Particle();
                float spreadX = (float) Math.max(12.0, Math.min(stageW * 0.28, (cfg.spread().x + 0.35) * 34.0));
                float yFactor = Mth.clamp(cfg.offsetY() * 0.45F, -0.2F, 1.05F);
                p.x = centerX + (rng.nextFloat() * 2.0F - 1.0F) * spreadX;
                p.y = baseBottomY - (yFactor * modelHeightPx) - rng.nextFloat() * (modelHeightPx * 0.45F);
                p.vx = (rng.nextFloat() * 2.0F - 1.0F) * (8.0F + cfg.speed() * 20.0F);
                p.vy = -(10.0F + rng.nextFloat() * 14.0F + cfg.speed() * 18.0F);
                p.size = rng.nextBoolean() ? 2.5F : 2.0F;
                p.rgb = resolveColor(cfg.particle());
                p.ageSec = 0.0F;
                p.maxAgeSec = (24 + rng.nextInt(20)) / 20.0F;
                particles.add(p);
            }
        }

        Iterator<Particle> it = particles.iterator();
        while (it.hasNext()) {
            Particle p = it.next();
            p.x += p.vx * dt;
            p.y += p.vy * dt;
            p.ageSec += dt;
            if (p.ageSec >= p.maxAgeSec) {
                it.remove();
                continue;
            }
            float life = 1.0F - (p.ageSec / p.maxAgeSec);
            float fade = life < 0.25F ? life / 0.25F : (life > 0.85F ? (1.0F - life) / 0.15F : 1.0F);
            int alpha = Mth.clamp((int) (fade * 215.0F), 0, 255);
            int color = (alpha << 24) | (p.rgb & 0x00FFFFFF);
            int glow = ((alpha / 3) << 24) | (p.rgb & 0x00FFFFFF);

            int px = Math.round(p.x);
            int py = Math.round(p.y);
            int r = Math.round(p.size);
            guiGraphics.fill(px - r - 1, py - r - 1, px + r + 1, py + r + 1, glow);
            guiGraphics.fill(px - r / 2, py - r / 2, px + Math.max(1, r / 2), py + Math.max(1, r / 2), color);
        }
    }

    private static int resolveColor(ParticleOptions options) {
        if (options instanceof DustParticleOptions dust) {
            var c = dust.getColor();
            int r = Mth.clamp((int) (c.x() * 255.0F), 0, 255);
            int g = Mth.clamp((int) (c.y() * 255.0F), 0, 255);
            int b = Mth.clamp((int) (c.z() * 255.0F), 0, 255);
            return (r << 16) | (g << 8) | b;
        }
        var type = options.getType();
        if (type == ParticleTypes.FLAME || type == ParticleTypes.LAVA) return 0xFF7B29;
        if (type == ParticleTypes.SOUL_FIRE_FLAME || type == ParticleTypes.SOUL) return 0x4CE6FF;
        if (type == ParticleTypes.PORTAL || type == ParticleTypes.REVERSE_PORTAL) return 0xB86BFF;
        if (type == ParticleTypes.WITCH || type == ParticleTypes.DRAGON_BREATH) return 0xC959FF;
        if (type == ParticleTypes.END_ROD || type == ParticleTypes.FIREWORK) return 0xFFF7D6;
        if (type == ParticleTypes.SNOWFLAKE || type == ParticleTypes.ITEM_SNOWBALL) return 0xD8F3FF;
        if (type == ParticleTypes.BUBBLE || type == ParticleTypes.SPLASH || type == ParticleTypes.DRIPPING_WATER) return 0x5CC8FF;
        if (type == ParticleTypes.HEART) return 0xFF4D6D;
        if (type == ParticleTypes.HAPPY_VILLAGER || type == ParticleTypes.COMPOSTER) return 0x6EEB6E;
        if (type == ParticleTypes.CRIMSON_SPORE) return 0xD94B5A;
        if (type == ParticleTypes.WARPED_SPORE) return 0x45C4B0;
        if (type == ParticleTypes.ELECTRIC_SPARK) return 0x70ECFF;
        if (type == ParticleTypes.ENCHANT) return 0x99E6FF;
        if (type == ParticleTypes.SMOKE || type == ParticleTypes.LARGE_SMOKE || type == ParticleTypes.ASH) return 0xA8B0BC;
        if (type == ParticleTypes.SCULK_SOUL || type == ParticleTypes.SCULK_CHARGE_POP) return 0x33C7D6;
        return 0xDDE6F2;
    }
}
