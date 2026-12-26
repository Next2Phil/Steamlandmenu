package de.citybuild.menu;

import com.google.gson.JsonObject;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

import java.nio.ByteBuffer;
import java.util.Base64;
import java.util.UUID;

/** Parkour-Geist: ein aufgezeichneter Lauf, der durchsichtig neben dem Spieler herläuft. */
final class Ghost {
    private Ghost() {
    }

    private static double[][] points;
    private static double every = 0.2;
    private static UUID uuid;
    private static PlayerSkin skin;
    /** Startzeit in Nanosekunden, 0 = wartet noch am Start. */
    private static long start;
    private static PlayerModel<LocalPlayer> wide, slim;

    static void read(JsonObject o) {
        String what = o.has("do") ? o.get("do").getAsString() : "";
        switch (what) {
            case "load" -> {
                try {
                    points = decode(o.get("data").getAsString(), o.get("scale").getAsInt());
                    every = o.get("every").getAsInt() / 20.0;
                    uuid = UUID.fromString(o.get("uuid").getAsString());
                    skin = null;
                    start = 0;
                } catch (RuntimeException e) {
                    points = null;
                }
            }
            case "go" -> start = System.nanoTime();
            default -> points = null;
        }
    }

    static void clear() {
        points = null;
    }

    /** Gegenstück zu Ghosts.encode im Server-Mod. */
    static double[][] decode(String data, int scale) {
        ByteBuffer b = ByteBuffer.wrap(Base64.getDecoder().decode(data));
        long[] at = {b.getInt(), b.getInt(), b.getInt()};
        double[][] out = new double[b.remaining() / 7][4];
        for (double[] p : out) {
            for (int k = 0; k < 3; k++) {
                at[k] += b.getShort();
                p[k] = at[k] / (double) scale;
            }
            p[3] = (b.get() & 255) * 360 / 256.0;
        }
        return out;
    }

    static void render(RenderLevelStageEvent e) {
        double[][] pts = points;
        Minecraft mc = Minecraft.getInstance();
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES || pts == null || pts.length < 2 || mc.player == null || mc.level == null) {
            return;
        }
        double t = start == 0 ? 0 : (System.nanoTime() - start) / 1e9 / every;
        if (t > pts.length + 10) {
            points = null; // schon seit zwei Sekunden im Ziel
            return;
        }
        int i = Math.min((int) t, pts.length - 2);
        double f = Math.min(1, t - i);
        double[] a = pts[i], b = pts[i + 1];
        double dx = b[0] - a[0], dy = b[1] - a[1], dz = b[2] - a[2], way = Math.sqrt(dx * dx + dz * dz);
        if (way + Math.abs(dy) > 5) {
            f = f < 1 ? 0 : 1; // zurückgesetzt: nicht durch die Luft gleiten
        }
        Vec3 cam = e.getCamera().getPosition();
        double x = a[0] + dx * f, y = a[1] + dy * f, z = a[2] + dz * f;
        double near = Math.sqrt(mc.player.distanceToSqr(x, y, z));
        if (near > 96) {
            return;
        }
        float alpha = (float) Mth.clamp((near - 0.6) / 2, 0.06, 0.45);
        if (skin == null) {
            skin = skin(mc);
        }
        if (wide == null) {
            wide = new PlayerModel<>(mc.getEntityModels().bakeLayer(ModelLayers.PLAYER), false);
            slim = new PlayerModel<>(mc.getEntityModels().bakeLayer(ModelLayers.PLAYER_SLIM), true);
        }
        PlayerModel<LocalPlayer> m = skin.model() == PlayerSkin.Model.SLIM ? slim : wide;
        double speed = start == 0 || t >= pts.length - 1 ? 0 : way / every;
        pose(m, (float) (System.nanoTime() / 1e9 * 20 * 0.6662 * 0.75), (float) Mth.clamp(speed / 5.6, 0, 1), Math.abs(dy) > 0.25);
        PoseStack s = e.getPoseStack();
        s.pushPose();
        s.translate(x - cam.x, y - cam.y, z - cam.z);
        s.mulPose(Axis.YP.rotationDegrees(180 - (float) (a[3] + Mth.wrapDegrees(b[3] - a[3]) * f)));
        s.scale(-0.9375f, -0.9375f, 0.9375f);
        s.translate(0, -1.501, 0);
        MultiBufferSource.BufferSource buf = mc.renderBuffers().bufferSource();
        RenderType type = RenderType.entityTranslucent(skin.texture());
        int light = LevelRenderer.getLightColor(mc.level, BlockPos.containing(x, y + 1, z));
        m.renderToBuffer(s, buf.getBuffer(type), light, OverlayTexture.NO_OVERLAY, (int) (alpha * 255) << 24 | 0xC8E8FF);
        buf.endBatch(type);
        s.popPose();
    }

    private static void pose(PlayerModel<LocalPlayer> m, float walk, float amount, boolean air) {
        m.setAllVisible(true);
        m.young = false;
        m.crouching = false;
        m.head.setRotation(0, 0, 0);
        float swing = air ? 0.4f : amount;
        m.rightArm.xRot = Mth.cos(walk + Mth.PI) * swing;
        m.leftArm.xRot = Mth.cos(walk) * swing;
        m.rightLeg.xRot = Mth.cos(walk) * 1.4f * swing;
        m.leftLeg.xRot = Mth.cos(walk + Mth.PI) * 1.4f * swing;
        m.rightArm.zRot = air ? 0.35f : 0.05f;
        m.leftArm.zRot = air ? -0.35f : -0.05f;
        m.hat.copyFrom(m.head);
        m.jacket.copyFrom(m.body);
        m.leftSleeve.copyFrom(m.leftArm);
        m.rightSleeve.copyFrom(m.rightArm);
        m.leftPants.copyFrom(m.leftLeg);
        m.rightPants.copyFrom(m.rightLeg);
    }

    private static PlayerSkin skin(Minecraft mc) {
        if (mc.player != null && mc.player.getUUID().equals(uuid)) {
            return mc.player.getSkin();
        }
        PlayerInfo i = mc.getConnection() == null ? null : mc.getConnection().getPlayerInfo(uuid);
        return i != null ? i.getSkin() : DefaultPlayerSkin.get(uuid);
    }
}
