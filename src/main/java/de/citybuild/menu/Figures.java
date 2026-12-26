package de.citybuild.menu;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.npc.Villager;
import net.neoforged.neoforge.client.event.RenderLivingEvent;

import java.util.Map;

/** Ada, Bruno und Lotte sehen in der Stadt so aus wie im Questbuch. Ohne diese Mod sind sie Dorfbewohner. */
final class Figures {
    private Figures() {
    }

    private static final Map<String, String> SKINS = Map.of("Ada Kessler", "ada", "Bruno Zahnrad", "bruno", "Lotte Messing", "lotte");
    private static PlayerModel<Villager> model;

    static void onRender(RenderLivingEvent.Pre<?, ?> e) {
        if (!(e.getEntity() instanceof Villager v) || !v.isNoAi() || !v.hasCustomName()) {
            return;
        }
        String skin = SKINS.get(v.getCustomName().getString().replaceAll("§.", ""));
        if (skin == null) {
            return;
        }
        if (model == null) {
            model = new PlayerModel<>(Minecraft.getInstance().getEntityModels().bakeLayer(ModelLayers.PLAYER), false);
        }
        float pt = e.getPartialTick(), body = Mth.rotLerp(pt, v.yBodyRotO, v.yBodyRot), head = Mth.rotLerp(pt, v.yHeadRotO, v.yHeadRot) - body;
        PoseStack ps = e.getPoseStack();
        ps.pushPose();
        ps.mulPose(Axis.YP.rotationDegrees(180 - body));
        ps.scale(-0.9375f, -0.9375f, 0.9375f);
        ps.translate(0, -1.501f, 0);
        model.young = false;
        model.riding = false;
        model.attackTime = 0;
        model.setupAnim(v, 0, 0, v.tickCount + pt, Mth.wrapDegrees(head), Mth.lerp(pt, v.xRotO, v.getXRot()));
        model.renderToBuffer(ps, e.getMultiBufferSource().getBuffer(RenderType.entityTranslucent(ResourceLocation.fromNamespaceAndPath(CityBuildMenu.MODID, "textures/entity/" + skin + ".png"))),
                e.getPackedLight(), OverlayTexture.NO_OVERLAY);
        ps.popPose();
        name(e, v, ps);
        e.setCanceled(true);
    }

    /** Das Namensschild zeichnet sonst der Dorfbewohner selbst. */
    private static void name(RenderLivingEvent.Pre<?, ?> e, Villager v, PoseStack ps) {
        var disp = Minecraft.getInstance().getEntityRenderDispatcher();
        if (disp.distanceToSqr(v) > 24 * 24) {
            return;
        }
        var font = Minecraft.getInstance().font;
        ps.pushPose();
        ps.translate(0, v.getBbHeight() + 0.3, 0);
        ps.mulPose(disp.cameraOrientation());
        ps.scale(0.025f, -0.025f, 0.025f);
        var text = v.getCustomName();
        float x = -font.width(text) / 2f;
        int back = (int) (Minecraft.getInstance().options.getBackgroundOpacity(0.25f) * 255) << 24;
        font.drawInBatch(text, x, 0, 0x20FFFFFF, false, ps.last().pose(), e.getMultiBufferSource(), net.minecraft.client.gui.Font.DisplayMode.SEE_THROUGH, back, e.getPackedLight());
        font.drawInBatch(text, x, 0, -1, false, ps.last().pose(), e.getMultiBufferSource(), net.minecraft.client.gui.Font.DisplayMode.NORMAL, 0, e.getPackedLight());
        ps.popPose();
    }
}
