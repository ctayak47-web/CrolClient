package crolclient.client.render.world;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import crolclient.client.modules.cosmetics.Crown3D;
import crolclient.client.modules.render.Afterimage;
import crolclient.client.modules.render.SwordTrail;
import crolclient.client.modules.world.AmbientParticles;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

public final class WorldRender3D_global_fx {
    private WorldRender3D_global_fx() {}

    private static final Vector3f F = new Vector3f(), R = new Vector3f(), U = new Vector3f(), S = new Vector3f();
    private static final Vector3f CR = new Vector3f(), CU = new Vector3f();
    private static final Vector3f P0 = new Vector3f(), P1 = new Vector3f(), P2 = new Vector3f(), P3 = new Vector3f();
    private static final float[] POS = new float[4]; // x, y, z, fade

    // ===================== SWORD TRAIL =====================

    private static float lastSwing;
    private static boolean swingFlip;

    public static void renderSwordTrail(PoseStack pose, MultiBufferSource.BufferSource buf, Camera cam, Vec3 camPos, float partial) {
        SwordTrail mod = SwordTrail.instance();
        LocalPlayer p = Minecraft.getInstance().player;
        if (mod == null || !mod.enabled || p == null) return;

        float swing = p.getAttackAnim(partial);
        if (swing > 0f && (lastSwing <= 0f || swing < lastSwing - 0.3f)) swingFlip = !swingFlip;
        lastSwing = swing;
        if (swing <= 0f || p.isSpectator()) return;
        if (mod.onlyWeapons.isEnabled() && !isWeapon(p.getMainHandItem())) return;

        float yaw = p.getViewYRot(partial) * Mth.DEG_TO_RAD;
        float pitch = p.getViewXRot(partial) * Mth.DEG_TO_RAD;
        float sy = Mth.sin(yaw), cy = Mth.cos(yaw), sp = Mth.sin(pitch), cp = Mth.cos(pitch);
        F.set(-sy * cp, -sp, cy * cp);
        R.set(-cy, 0f, -sy);
        R.cross(F, U);
        float tilt = (swingFlip ? 28f : -28f) * Mth.DEG_TO_RAD;
        S.set(R).mul(Mth.cos(tilt)).add(U.x * Mth.sin(tilt), U.y * Mth.sin(tilt), U.z * Mth.sin(tilt));

        Vec3 pos = p.getPosition(partial);
        float ox = (float) (pos.x - camPos.x) - U.x * 0.3f;
        float oy = (float) (pos.y + p.getEyeHeight() - camPos.y) - U.y * 0.3f;
        float oz = (float) (pos.z - camPos.z) - U.z * 0.3f;

        String mode = mod.mode.get();
        int c1 = mod.color.getRgb(), c2 = mod.color2.getRgb();
        float scale = mod.size.getFloat();
        float head = 1f - (1f - swing) * (1f - swing);
        float tail = Math.max(0f, head - 0.6f);
        float a = mod.alpha.getFloat() * Mth.clamp((1f - swing) / 0.3f, 0f, 1f);
        float time = p.tickCount + partial;
        float dir = swingFlip ? 1f : -1f;
        float rad = 1.55f * scale;
        Matrix4f mat = pose.last().pose();

        VertexConsumer vc = buf.getBuffer(CrolRenderTypes.FACES);
        if (mode.equals("Flame")) {
            arc(vc, mat, ox, oy, oz, rad, 0.65f * scale, 0f, c2, c1, 0f, a * 0.7f, head, tail, dir, time, 0.16f);
        } else if (mode.equals("Neon")) {
            arc(vc, mat, ox, oy, oz, rad, 0.20f * scale, 0f, c1, c1, a * 0.15f, a * 0.8f, head, tail, dir, time, 0f);
            arc(vc, mat, ox, oy, oz, rad - 0.27f * scale, 0.13f * scale, 0f, c2, c2, a * 0.15f, a * 0.7f, head, tail, dir, time, 0f);
        } else {
            arc(vc, mat, ox, oy, oz, rad, 0.30f * scale, 0f, c1, c1, 0f, a * 0.8f, head, tail, dir, time, 0f);
        }

        vc = buf.getBuffer(CrolRenderTypes.GLOW);
        if (mode.equals("Flame")) {
            arc(vc, mat, ox, oy, oz, rad, 0.35f * scale, 0f, c1, 0xFFE9A0, 0f, a * 0.6f, head, tail, dir, time, 0.11f);
            CR.set(1f, 0f, 0f).rotate(cam.rotation());
            CU.set(0f, 1f, 0f).rotate(cam.rotation());
            for (int i = 0; i < 22; i++) {
                float u = frac(hash(i, 1) + time * 0.02f);
                float t = Mth.lerp(u, tail, head);
                arcPoint(P0, ox, oy, oz, t, dir, rad + 0.05f + hash(i, 2) * 0.35f * scale * (1f - u));
                float lift = (1f - u) * 0.3f * hash(i, 3);
                diamond(vc, mat, P0.x, P0.y + lift, P0.z, 0.025f * scale * (0.4f + u), argb(mix(c2, c1, u), a * u), argb(c2, 0f));
            }
        } else {
            int edge = mode.equals("Neon") ? mix(c1, 0xFFFFFF, 0.6f) : 0xFFFFFF;
            arc(vc, mat, ox, oy, oz, rad + 0.01f, 0.045f * scale, 0f, edge, edge, a * 0.3f, a, head, tail, dir, time, 0f);
            arc(vc, mat, ox, oy, oz, rad + 0.12f * scale, 0.12f * scale, 0f, c1, c1, a * 0.35f, 0f, head, tail, dir, time, 0f);
            if (mode.equals("Neon")) {
                arc(vc, mat, ox, oy, oz, rad - 0.27f * scale, 0.05f * scale, 0f, c2, 0xFFFFFF, a * 0.2f, a * 0.8f, head, tail, dir, time, 0f);
            }
        }
    }

    private static void arcPoint(Vector3f out, float ox, float oy, float oz, float t, float dir, float r) {
        float ang = (t - 0.5f) * 170f * Mth.DEG_TO_RAD * dir;
        float c = Mth.cos(ang) * r, s = Mth.sin(ang) * r;
        out.set(ox + F.x * c + S.x * s, oy + F.y * c + S.y * s, oz + F.z * c + S.z * s);
    }

    /** Полоса вдоль дуги: от внешнего радиуса внутрь на width. Хвост тает, кончик заострён. */
    private static void arc(VertexConsumer vc, Matrix4f mat, float ox, float oy, float oz, float outer, float width, float lift,
                            int innerRgb, int outerRgb, float innerA, float outerA, float head, float tail, float dir, float time, float jag) {
        int n = 26;
        for (int i = 0; i < n; i++) {
            float u0 = (float) i / n, u1 = (float) (i + 1) / n;
            float t0 = Mth.lerp(u0, tail, head), t1 = Mth.lerp(u1, tail, head);
            float w0 = width * taper(u0), w1 = width * taper(u1);
            float r0 = outer + jag * u0 * Mth.sin(i * 2.7f + time * 1.9f);
            float r1 = outer + jag * u1 * Mth.sin((i + 1) * 2.7f + time * 1.9f);
            arcPoint(P0, ox, oy + lift, oz, t0, dir, r0 - w0);
            arcPoint(P1, ox, oy + lift, oz, t0, dir, r0);
            arcPoint(P2, ox, oy + lift, oz, t1, dir, r1);
            arcPoint(P3, ox, oy + lift, oz, t1, dir, r1 - w1);
            quad(vc, mat,
                    P0, argb(innerRgb, innerA * u0), P1, argb(outerRgb, outerA * u0),
                    P2, argb(outerRgb, outerA * u1), P3, argb(innerRgb, innerA * u1));
        }
    }

    private static float taper(float u) {
        float u3 = u * u * u;
        return Mth.sqrt(u) * (1f - u3 * u3 * 0.92f);
    }

    private static boolean isWeapon(ItemStack stack) {
        return stack.is(ItemTags.SWORDS) || stack.is(ItemTags.AXES) || stack.is(ItemTags.SPEARS)
                || stack.is(Items.MACE) || stack.is(Items.TRIDENT);
    }

    // ===================== CROWN =====================

    public static void renderCrown3D(PoseStack pose, MultiBufferSource.BufferSource buf, Camera cam, Vec3 camPos, float partial) {
        Crown3D mod = Crown3D.instance();
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        if (mod == null || !mod.enabled || p == null) return;
        if (p.isInvisible() || p.isSpectator() || p.isSleeping() || p.isSwimming() || p.isFallFlying()) return;
        if (mc.options.getCameraType().isFirstPerson() && !mod.firstPerson.isEnabled()) return;

        Vec3 pos = p.getPosition(partial);
        float time = p.tickCount + partial;
        float headYaw = Mth.rotLerp(partial, p.yHeadRotO, p.yHeadRot);
        float pivotY = p.isCrouching() ? 1.04f : 1.41f;
        float s = mod.size.getFloat();

        pose.pushPose();
        pose.translate(pos.x - camPos.x, pos.y + pivotY - camPos.y, pos.z - camPos.z);
        pose.mulPose(Axis.YP.rotationDegrees(-headYaw));
        pose.mulPose(Axis.XP.rotationDegrees(p.getViewXRot(partial)));
        pose.translate(0.0, 0.48 + mod.height.getFloat() + Mth.sin(time * 0.08f) * 0.015f, 0.0);
        pose.scale(s, s, s);
        Matrix4f mat = pose.last().pose();

        String mode = mod.mode.get();
        int c = mod.color.getRgb(), gem = mod.gemColor.getRgb();

        VertexConsumer vc = buf.getBuffer(CrolRenderTypes.FACES);
        if (mode.equals("Astral")) {
            ring(vc, mat, 0.29f, 0.29f, 0f, 0.018f, argb(c, 0.9f), argb(c, 0.9f));
            for (int i = 0; i < 4; i++) {
                float a = time * 0.05f + i * Mth.HALF_PI;
                octa(vc, mat, Mth.cos(a) * 0.40f, 0.10f + Mth.sin(time * 0.1f + i) * 0.04f, Mth.sin(a) * 0.40f, 0.025f, 0.055f, gem, 0.85f);
            }
        } else if (mode.equals("Dark")) {
            int dark = shade(c, 0.16f);
            ring(vc, mat, 0.27f, 0.27f, 0f, 0.06f, argb(shade(c, 0.08f), 0.95f), argb(dark, 0.95f));
            for (int i = 0; i < 10; i++) {
                float a = i * Mth.TWO_PI / 10f;
                spike(vc, mat, a, 0.27f, 0.06f, (i & 1) == 0 ? 0.22f : 0.12f, 0.045f, dark, 0.95f, 0.05f);
            }
        } else {
            ring(vc, mat, 0.27f, 0.27f, 0f, 0.075f, argb(shade(c, 0.65f), 0.96f), argb(c, 0.96f));
            ring(vc, mat, 0.285f, 0.285f, 0f, 0.014f, argb(shade(c, 1.15f), 1f), argb(shade(c, 1.15f), 1f));
            for (int i = 0; i < 6; i++) {
                float a = i * Mth.TWO_PI / 6f;
                float cx = Mth.cos(a), cz = Mth.sin(a);
                spike(vc, mat, a, 0.27f, 0.075f, 0.13f, 0.065f, c, 0.96f, 0.02f);
                octa(vc, mat, cx * 0.29f, 0.225f, cz * 0.29f, 0.022f, 0.026f, gem, 0.95f);
                octa(vc, mat, cx * 0.29f, 0.042f, cz * 0.29f, 0.022f, 0.028f, gem, 0.95f);
            }
        }

        vc = buf.getBuffer(CrolRenderTypes.GLOW);
        if (mode.equals("Astral")) {
            ring(vc, mat, 0.29f, 0.36f, 0.009f, 0f, argb(c, 0.45f), argb(c, 0f));
            ring(vc, mat, 0.29f, 0.23f, 0.009f, 0f, argb(c, 0.35f), argb(c, 0f));
            for (int i = 0; i < 8; i++) {
                float a = i * Mth.TWO_PI / 8f - time * 0.02f;
                float len = 0.055f + 0.025f * Mth.sin(time * 0.15f + i * 2f);
                star(vc, mat, Mth.cos(a) * 0.29f, 0.04f, Mth.sin(a) * 0.29f, len, argb(mix(c, 0xFFFFFF, 0.5f), 0.95f), argb(c, 0f));
            }
            for (int i = 0; i < 4; i++) {
                float a = time * 0.05f + i * Mth.HALF_PI;
                star(vc, mat, Mth.cos(a) * 0.40f, 0.10f + Mth.sin(time * 0.1f + i) * 0.04f, Mth.sin(a) * 0.40f, 0.085f, argb(gem, 0.4f), argb(gem, 0f));
            }
        } else if (mode.equals("Dark")) {
            float pulse = 0.65f + 0.35f * Mth.sin(time * 0.12f);
            for (int i = 0; i < 10; i++) {
                float a = i * Mth.TWO_PI / 10f;
                float h = 0.06f + ((i & 1) == 0 ? 0.22f : 0.12f);
                star(vc, mat, Mth.cos(a) * 0.32f, h, Mth.sin(a) * 0.32f, 0.06f, argb(gem, pulse), argb(gem, 0f));
            }
            ring(vc, mat, 0.275f, 0.275f, 0.02f, 0.012f, argb(gem, pulse * 0.8f), argb(gem, pulse * 0.8f));
        } else {
            ring(vc, mat, 0.29f, 0.38f, 0.04f, 0f, argb(c, 0.28f), argb(c, 0f));
            for (int i = 0; i < 6; i++) {
                float a = i * Mth.TWO_PI / 6f;
                float tw = 0.5f + 0.5f * Mth.sin(time * 0.1f + i * 1.7f);
                star(vc, mat, Mth.cos(a) * 0.29f, 0.225f, Mth.sin(a) * 0.29f, 0.03f + 0.035f * tw, argb(gem, 0.4f + 0.4f * tw), argb(gem, 0f));
            }
        }
        pose.popPose();
    }

    /** Кольцо: нижний край (r0, y0), верхний (r1, y0 + h). */
    private static void ring(VertexConsumer vc, Matrix4f mat, float r0, float r1, float y0, float h, int c0, int c1) {
        int n = 30;
        for (int i = 0; i < n; i++) {
            float a = i * Mth.TWO_PI / n, b = (i + 1) * Mth.TWO_PI / n;
            float k = 0.8f + 0.2f * Mth.cos(a * 2f);
            int lo = scaleRgb(c0, k), hi = scaleRgb(c1, k);
            vert(vc, mat, Mth.cos(a) * r0, y0, Mth.sin(a) * r0, lo);
            vert(vc, mat, Mth.cos(b) * r0, y0, Mth.sin(b) * r0, lo);
            vert(vc, mat, Mth.cos(b) * r1, y0 + h, Mth.sin(b) * r1, hi);
            vert(vc, mat, Mth.cos(a) * r1, y0 + h, Mth.sin(a) * r1, hi);
        }
    }

    /** Гранёный четырёхсторонний зубец (вершина как вырожденный quad). */
    private static void spike(VertexConsumer vc, Matrix4f mat, float ang, float r, float y, float h, float hw, int rgb, float a, float flare) {
        float cx = Mth.cos(ang), cz = Mth.sin(ang), tx = -cz * hw, tz = cx * hw, d = 0.022f;
        P0.set(cx * (r + d) + tx, y, cz * (r + d) + tz);
        P1.set(cx * (r + d) - tx, y, cz * (r + d) - tz);
        P2.set(cx * (r - d) - tx, y, cz * (r - d) - tz);
        P3.set(cx * (r - d) + tx, y, cz * (r - d) + tz);
        float x = cx * (r + flare), z = cz * (r + flare), top = y + h;
        tri(vc, mat, P0, P1, x, top, z, argb(shade(rgb, 1.1f), a));
        tri(vc, mat, P1, P2, x, top, z, argb(shade(rgb, 0.8f), a));
        tri(vc, mat, P2, P3, x, top, z, argb(shade(rgb, 0.6f), a));
        tri(vc, mat, P3, P0, x, top, z, argb(shade(rgb, 0.9f), a));
    }

    private static void octa(VertexConsumer vc, Matrix4f mat, float x, float y, float z, float r, float h, int rgb, float a) {
        for (int i = 0; i < 4; i++) {
            float a0 = i * Mth.HALF_PI, a1 = a0 + Mth.HALF_PI;
            P0.set(x + Mth.cos(a0) * r, y, z + Mth.sin(a0) * r);
            P1.set(x + Mth.cos(a1) * r, y, z + Mth.sin(a1) * r);
            float k = 0.7f + 0.17f * i;
            tri(vc, mat, P0, P1, x, y + h, z, argb(shade(rgb, k + 0.2f), a));
            tri(vc, mat, P0, P1, x, y - h, z, argb(shade(rgb, k * 0.6f), a));
        }
    }

    /** 4-лучевая звезда в двух вертикальных плоскостях. */
    private static void star(VertexConsumer vc, Matrix4f mat, float x, float y, float z, float len, int core, int edge) {
        float w = len * 0.18f;
        for (int k = 0; k < 2; k++) {
            float dx = k == 0 ? 1f : 0f, dz = k == 0 ? 0f : 1f;
            vert(vc, mat, x, y + len, z, edge);
            vert(vc, mat, x + dx * w, y, z + dz * w, core);
            vert(vc, mat, x, y - len, z, edge);
            vert(vc, mat, x - dx * w, y, z - dz * w, core);
            vert(vc, mat, x + dx * len, y, z + dz * len, edge);
            vert(vc, mat, x, y + w, z, core);
            vert(vc, mat, x - dx * len, y, z - dz * len, edge);
            vert(vc, mat, x, y - w, z, core);
        }
    }

    // ===================== AMBIENT PARTICLES =====================

    public static void renderAmbientParticles(PoseStack pose, MultiBufferSource.BufferSource buf, Camera cam, Vec3 camPos, float partial) {
        AmbientParticles mod = AmbientParticles.instance();
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        if (mod == null || !mod.enabled || p == null || mc.level == null) return;

        Vec3 pos = p.getPosition(partial);
        double t = (mc.level.getGameTime() + partial) / 20.0 * mod.speed.getFloat();
        int count = Math.min(250, (int) mod.count.getFloat());
        float radius = mod.radius.getFloat();
        String mode = mod.mode.get();
        int c1 = mod.color.getRgb(), c2 = mod.color2.getRgb();
        Matrix4f mat = pose.last().pose();
        CR.set(1f, 0f, 0f).rotate(cam.rotation());
        CU.set(0f, 1f, 0f).rotate(cam.rotation());
        boolean embers = mode.equals("Embers");
        boolean dust = mode.equals("StarDust");
        boolean leaves = mode.equals("Leaves");

        VertexConsumer vc = buf.getBuffer(CrolRenderTypes.FACES);
        for (int i = 0; i < count; i++) {
            if (!particle(i, t, radius, embers, dust, pos, camPos)) continue;
            int rgb = mix(c1, c2, hash(i, 7) * (embers || leaves ? 1f : 0.35f));
            float a = POS[3];
            float x = POS[0], y = POS[1], z = POS[2];
            if (embers) {
                diamond(vc, mat, x, y, z, 0.035f, argb(rgb, a), argb(rgb, a * 0.7f));
            } else if (dust) {
                diamond(vc, mat, x, y, z, 0.016f, argb(rgb, a * 0.8f), argb(rgb, a * 0.3f));
            } else {
                leaf(vc, mat, i, t, x, y, z, leaves ? 0.13f : 0.085f, rgb, a * 0.92f, leaves);
            }
        }

        vc = buf.getBuffer(CrolRenderTypes.GLOW);
        for (int i = 0; i < count; i++) {
            if (!particle(i, t, radius, embers, dust, pos, camPos)) continue;
            int rgb = mix(c1, c2, hash(i, 7) * (embers || leaves ? 1f : 0.35f));
            float a = POS[3];
            float x = POS[0], y = POS[1], z = POS[2];
            if (embers) {
                float flick = 0.65f + 0.35f * Mth.sin((float) (t % 1000.0) * 9f + i * 3.1f);
                diamond(vc, mat, x, y, z, 0.11f, argb(rgb, a * 0.5f * flick), argb(rgb, 0f));
                diamond(vc, mat, x, y, z, 0.022f, argb(0xFFE6B0, a * flick), argb(rgb, 0f));
            } else if (dust) {
                float tw = 0.5f + 0.5f * Mth.sin((float) (t % 1000.0) * 4f + hash(i, 8) * Mth.TWO_PI);
                float len = 0.05f + 0.09f * tw * tw;
                flare(vc, mat, x, y, z, len, len * 0.13f, argb(mix(rgb, 0xFFFFFF, 0.35f), a * tw), argb(rgb, 0f));
                diamond(vc, mat, x, y, z, len * 0.55f, argb(rgb, a * 0.3f * tw), argb(rgb, 0f));
            } else {
                diamond(vc, mat, x, y, z, leaves ? 0.12f : 0.1f, argb(rgb, a * 0.10f), argb(rgb, 0f));
            }
        }
    }

    /** Детерминированная позиция в POS; объём «заворачивается» вокруг игрока, частицы привязаны к миру. */
    private static boolean particle(int i, double t, float radius, boolean rising, boolean dust, Vec3 pos, Vec3 cam) {
        double span = radius * 2.0, tall = 8.0;
        float phase = hash(i, 3) * Mth.TWO_PI;
        float tm = (float) (t % (Math.PI * 2000.0));
        double vy = dust ? 0.06 : rising ? 0.55 + hash(i, 4) * 0.5 : -(0.45 + hash(i, 4) * 0.4);
        double wx = hash(i, 0) * span + t * (dust ? 0.08 : 0.35) + Mth.sin(tm * 1.3f + phase) * 0.45;
        double wz = hash(i, 1) * span + t * (dust ? 0.03 : 0.16) + Mth.cos(tm + phase) * 0.45;
        double wy = hash(i, 2) * tall + t * vy;

        float rx = (float) (wrap(wx - pos.x, span) - radius);
        float rz = (float) (wrap(wz - pos.z, span) - radius);
        float ry = (float) (wrap(wy - pos.y, tall) - 2.0);
        float dist = Mth.sqrt(rx * rx + rz * rz);
        float edge = Mth.clamp((radius - dist) / (radius * 0.25f), 0f, 1f)
                * Mth.clamp(Math.min(ry + 2f, 6f - ry), 0f, 1f);
        if (edge <= 0.01f) return false;

        POS[0] = (float) (pos.x + rx - cam.x);
        POS[1] = (float) (pos.y + ry - cam.y);
        POS[2] = (float) (pos.z + rz - cam.z);
        float near = Mth.sqrt(POS[0] * POS[0] + POS[1] * POS[1] + POS[2] * POS[2]);
        POS[3] = edge * Mth.clamp((near - 0.5f) / 1.2f, 0f, 1f);
        return POS[3] > 0.01f;
    }

    /** Лепесток/лист из двух половинок, согнутых по средней жилке. */
    private static void leaf(VertexConsumer vc, Matrix4f mat, int i, double t, float x, float y, float z, float s, int rgb, float a, boolean autumn) {
        float tm = (float) (t % (Math.PI * 2000.0));
        float yaw = hash(i, 5) * Mth.TWO_PI + tm * (0.6f + hash(i, 6));
        float flip = Mth.sin(tm * 1.8f + hash(i, 3) * Mth.TWO_PI) * 1.2f;
        float cy = Mth.cos(yaw), sy = Mth.sin(yaw), cf = Mth.cos(flip), sf = Mth.sin(flip);
        float lx = cy * s, lz = sy * s;                                  // ось листа
        float wx = -sy * cf * s * 0.62f, wy = sf * s * 0.62f, wz = cy * cf * s * 0.62f; // ширина
        float fold = s * 0.22f;
        for (int side = -1; side <= 1; side += 2) {
            float tip = autumn ? 1.25f : 0.85f;
            int col = argb(shade(rgb, side < 0 ? 0.82f : 1.08f), a);
            vert(vc, mat, x - lx, y, z - lz, col);
            vert(vc, mat, x - lx * 0.25f + wx * side, y + wy * side + fold, z - lz * 0.25f + wz * side, col);
            vert(vc, mat, x + lx * 0.65f + wx * side * 0.75f, y + wy * side * 0.75f + fold, z + lz * 0.65f + wz * side * 0.75f, col);
            vert(vc, mat, x + lx * tip, y, z + lz * tip, argb(shade(rgb, 1.2f), a));
        }
    }

    // ===================== AFTERIMAGE =====================

    private static final int MAX = 24;
    private static final double[] GX = new double[MAX], GY = new double[MAX], GZ = new double[MAX], GT = new double[MAX];
    private static final float[] BODY = new float[MAX], HEAD = new float[MAX], PITCH = new float[MAX];
    private static final float[] WALK = new float[MAX], WSPD = new float[MAX], ATK = new float[MAX];
    private static final boolean[] CROUCH = new boolean[MAX], USED = new boolean[MAX];
    private static int next;
    private static double lastCapture;
    private static Object lastLevel;

    public static void renderAfterimage(PoseStack pose, MultiBufferSource.BufferSource buf, Camera cam, Vec3 camPos, float partial) {
        Afterimage mod = Afterimage.instance();
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        if (mod == null || !mod.enabled || p == null || mc.level == null) {
            clearGhosts();
            return;
        }
        double now = (mc.level.getGameTime() + partial) / 20.0;
        if (lastLevel != mc.level || now < lastCapture - 1.0) {
            clearGhosts();
            lastLevel = mc.level;
        }

        double dx = p.getX() - p.xo, dy = p.getY() - p.yo, dz = p.getZ() - p.zo;
        boolean moving = dx * dx + dz * dz > 0.01 || (!p.onGround() && Math.abs(dy) > 0.05) || p.getAttackAnim(partial) > 0f;
        if (now - lastCapture >= mod.interval.getFloat() && !p.isInvisible() && !p.isSpectator()
                && !p.isSleeping() && !p.isSwimming() && !p.isFallFlying()
                && (moving || !mod.onlyMoving.isEnabled())) {
            Vec3 pos = p.getPosition(partial);
            int k = next;
            next = (next + 1) % MAX;
            GX[k] = pos.x; GY[k] = pos.y; GZ[k] = pos.z; GT[k] = now;
            BODY[k] = Mth.rotLerp(partial, p.yBodyRotO, p.yBodyRot);
            HEAD[k] = Mth.rotLerp(partial, p.yHeadRotO, p.yHeadRot);
            PITCH[k] = p.getViewXRot(partial);
            WALK[k] = p.walkAnimation.position(partial);
            WSPD[k] = Math.min(1f, p.walkAnimation.speed(partial));
            ATK[k] = p.getAttackAnim(partial);
            CROUCH[k] = p.isCrouching();
            USED[k] = true;
            lastCapture = now;
        }

        float life = mod.life.getFloat();
        String mode = mod.mode.get();
        int c1 = mod.color.getRgb(), c2 = mod.color2.getRgb();
        boolean first = mc.options.getCameraType().isFirstPerson();
        Vec3 cur = p.getPosition(partial);

        ghosts(pose, buf.getBuffer(CrolRenderTypes.FACES), camPos, cur, now, life, mode, c1, c2, first, false);
        ghosts(pose, buf.getBuffer(CrolRenderTypes.GLOW), camPos, cur, now, life, mode, c1, c2, first, true);
    }

    private static void clearGhosts() {
        for (int i = 0; i < MAX; i++) USED[i] = false;
        lastCapture = 0.0;
    }

    private static void ghosts(PoseStack pose, VertexConsumer vc, Vec3 camPos, Vec3 cur, double now, float life,
                               String mode, int c1, int c2, boolean first, boolean glow) {
        for (int k = 0; k < MAX; k++) {
            if (!USED[k]) continue;
            float age = (float) (now - GT[k]);
            if (age < 0f || age >= life) continue;
            double ddx = GX[k] - cur.x, ddz = GZ[k] - cur.z;
            double d2 = ddx * ddx + ddz * ddz;
            if (first && d2 < 0.8) continue; // не закрываем обзор от первого лица

            float f = 1f - age / life;
            // ближний к игроку силуэт приглушён, чтобы не слипаться с моделью
            float sep = Mth.clamp((float) d2 / 0.5f, 0.25f, 1f);
            float a = f * f * sep;
            int rgb;
            float fa, ga;
            if (mode.equals("Neon")) {
                rgb = mix(c1, c2, 0.5f + 0.5f * Mth.sin((float) (GT[k] % 1000.0) * 7f + age * 5f));
                fa = 0.16f * a; ga = 0.85f * a;
            } else if (mode.equals("FadeWhite")) {
                rgb = mix(0xFFFFFF, 0xB8C4D6, 1f - f);
                fa = 0.28f * a; ga = 0.22f * a;
            } else {
                rgb = c1;
                fa = 0.38f * a; ga = 0.35f * a;
            }
            int col = argb(rgb, glow ? ga : fa);
            float drift = mode.equals("FadeWhite") ? age * 0.25f : 0f;

            pose.pushPose();
            pose.translate(GX[k] - camPos.x, GY[k] + drift - camPos.y, GZ[k] - camPos.z);
            pose.mulPose(Axis.YP.rotationDegrees(-BODY[k]));
            pose.scale(0.0586f, 0.0586f, 0.0586f); // пиксель модели: 0.9375 / 16

            boolean cr = CROUCH[k];
            float lean = cr ? 0.5f : 0f;
            float hipY = cr ? 11f : 12f, hipZ = cr ? -4f : 0f;
            float neckY = hipY + 12f * Mth.cos(lean) - (cr ? 1f : 0f), neckZ = hipZ + 12f * Mth.sin(lean);
            float swing = Mth.cos(WALK[k] * 0.6662f) * WSPD[k];
            float attack = Mth.sin(Mth.sqrt(ATK[k]) * Mth.PI) * 1.6f;

            // торс
            limb(pose, vc, 0f, hipY, hipZ, lean, -4f, 0f, -2f, 4f, 12f, 2f, col, glow);
            // руки
            limb(pose, vc, -6f, neckY - 2f, neckZ, swing - attack + lean * 0.5f, -2f, -10f, -2f, 2f, 2f, 2f, col, glow);
            limb(pose, vc, 6f, neckY - 2f, neckZ, -swing + lean * 0.5f, -2f, -10f, -2f, 2f, 2f, 2f, col, glow);
            // ноги
            limb(pose, vc, -2f, hipY, hipZ, -swing * 1.4f, -2f, -12f, -2f, 2f, 0f, 2f, col, glow);
            limb(pose, vc, 2f, hipY, hipZ, swing * 1.4f, -2f, -12f, -2f, 2f, 0f, 2f, col, glow);
            // голова
            pose.pushPose();
            pose.translate(0.0, neckY, neckZ);
            pose.mulPose(Axis.YP.rotationDegrees(-Mth.wrapDegrees(HEAD[k] - BODY[k])));
            pose.mulPose(Axis.XP.rotationDegrees(PITCH[k]));
            box(vc, pose.last().pose(), -4f, 0f, -4f, 4f, 8f, 4f, col, glow);
            pose.popPose();

            pose.popPose();
        }
    }

    private static void limb(PoseStack pose, VertexConsumer vc, float px, float py, float pz, float rot,
                             float x0, float y0, float z0, float x1, float y1, float z1, int col, boolean glow) {
        pose.pushPose();
        pose.translate(px, py, pz);
        pose.mulPose(Axis.XP.rotation(rot));
        box(vc, pose.last().pose(), x0, y0, z0, x1, y1, z1, col, glow);
        pose.popPose();
    }

    private static void box(VertexConsumer vc, Matrix4f m, float x0, float y0, float z0, float x1, float y1, float z1, int col, boolean glow) {
        if (!glow) {
            int top = col, side = scaleRgb(col, 0.78f), front = scaleRgb(col, 0.9f), bottom = scaleRgb(col, 0.6f);
            face(vc, m, x0, y1, z0, x1, y1, z0, x1, y1, z1, x0, y1, z1, top);
            face(vc, m, x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1, bottom);
            face(vc, m, x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1, front);
            face(vc, m, x0, y0, z0, x1, y0, z0, x1, y1, z0, x0, y1, z0, front);
            face(vc, m, x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0, side);
            face(vc, m, x1, y0, z0, x1, y0, z1, x1, y1, z1, x1, y1, z0, side);
            return;
        }
        float w = 0.28f; // полутолщина обводки в пикселях модели
        for (int i = 0; i < 4; i++) {
            boolean u = (i & 1) != 0, v = (i & 2) != 0;
            // вертикальное ребро
            float x = u ? x1 : x0, z = v ? z1 : z0;
            face(vc, m, x - w, y0, z, x + w, y0, z, x + w, y1, z, x - w, y1, z, col);
            // ребро вдоль X
            float y = u ? y1 : y0;
            face(vc, m, x0, y - w, z, x1, y - w, z, x1, y + w, z, x0, y + w, z, col);
            // ребро вдоль Z
            float yz = v ? y1 : y0;
            face(vc, m, x, yz - w, z0, x, yz - w, z1, x, yz + w, z1, x, yz + w, z0, col);
        }
    }

    // ===================== ПРИМИТИВЫ =====================

    private static void vert(VertexConsumer vc, Matrix4f m, float x, float y, float z, int argb) {
        vc.addVertex(m, x, y, z).setColor(argb);
    }

    private static void face(VertexConsumer vc, Matrix4f m, float ax, float ay, float az, float bx, float by, float bz,
                             float cx, float cy, float cz, float dx, float dy, float dz, int col) {
        vert(vc, m, ax, ay, az, col);
        vert(vc, m, bx, by, bz, col);
        vert(vc, m, cx, cy, cz, col);
        vert(vc, m, dx, dy, dz, col);
    }

    private static void quad(VertexConsumer vc, Matrix4f m, Vector3f a, int ca, Vector3f b, int cb, Vector3f c, int cc, Vector3f d, int cd) {
        vert(vc, m, a.x, a.y, a.z, ca);
        vert(vc, m, b.x, b.y, b.z, cb);
        vert(vc, m, c.x, c.y, c.z, cc);
        vert(vc, m, d.x, d.y, d.z, cd);
    }

    private static void tri(VertexConsumer vc, Matrix4f m, Vector3f a, Vector3f b, float x, float y, float z, int col) {
        face(vc, m, a.x, a.y, a.z, b.x, b.y, b.z, x, y, z, x, y, z, col);
    }

    /** Ромб лицом к камере: 4 сектора с градиентом от центра. Требует заполненных CR/CU. */
    private static void diamond(VertexConsumer vc, Matrix4f m, float x, float y, float z, float r, int core, int edge) {
        for (int i = 0; i < 4; i++) {
            float a0 = i * Mth.HALF_PI, am = a0 + Mth.HALF_PI * 0.5f, a1 = a0 + Mth.HALF_PI;
            vert(vc, m, x, y, z, core);
            billboard(vc, m, x, y, z, a0, r, edge);
            billboard(vc, m, x, y, z, am, r * 0.72f, edge);
            billboard(vc, m, x, y, z, a1, r, edge);
        }
    }

    /** 4-лучевая пылинка лицом к камере. */
    private static void flare(VertexConsumer vc, Matrix4f m, float x, float y, float z, float len, float w, int core, int edge) {
        for (int i = 0; i < 4; i++) {
            float a = i * Mth.HALF_PI;
            vert(vc, m, x, y, z, core);
            billboard(vc, m, x, y, z, a - Mth.HALF_PI * 0.5f, w, core);
            billboard(vc, m, x, y, z, a, len, edge);
            billboard(vc, m, x, y, z, a + Mth.HALF_PI * 0.5f, w, core);
        }
    }

    private static void billboard(VertexConsumer vc, Matrix4f m, float x, float y, float z, float ang, float r, int col) {
        float c = Mth.cos(ang) * r, s = Mth.sin(ang) * r;
        vert(vc, m, x + CR.x * c + CU.x * s, y + CR.y * c + CU.y * s, z + CR.z * c + CU.z * s, col);
    }

    private static int argb(int rgb, float a) {
        return ((int) (Mth.clamp(a, 0f, 1f) * 255f) << 24) | (rgb & 0xFFFFFF);
    }

    private static int mix(int a, int b, float t) {
        int r = (int) Mth.lerp(t, (a >> 16) & 255, (b >> 16) & 255);
        int g = (int) Mth.lerp(t, (a >> 8) & 255, (b >> 8) & 255);
        int bl = (int) Mth.lerp(t, a & 255, b & 255);
        return (r << 16) | (g << 8) | bl;
    }

    private static int shade(int rgb, float k) {
        int r = Math.min(255, (int) (((rgb >> 16) & 255) * k));
        int g = Math.min(255, (int) (((rgb >> 8) & 255) * k));
        int b = Math.min(255, (int) ((rgb & 255) * k));
        return (r << 16) | (g << 8) | b;
    }

    private static int scaleRgb(int argb, float k) {
        return (argb & 0xFF000000) | shade(argb, k);
    }

    private static float hash(int i, int salt) {
        int h = i * 374761393 + salt * 668265263;
        h = (h ^ (h >>> 13)) * 1274126177;
        return ((h ^ (h >>> 16)) & 0xFFFF) / 65535f;
    }

    private static float frac(float v) {
        return v - Mth.floor(v);
    }

    private static double wrap(double v, double span) {
        double m = v % span;
        return m < 0 ? m + span : m;
    }
}
