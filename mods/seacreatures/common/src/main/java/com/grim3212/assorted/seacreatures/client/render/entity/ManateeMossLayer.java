package com.grim3212.assorted.seacreatures.client.render.entity;

import com.grim3212.assorted.seacreatures.Constants;
import com.grim3212.assorted.seacreatures.client.render.model.ManateeModel;
import com.grim3212.assorted.seacreatures.common.entity.ManateeMoss;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.Identifier;

/** The algae on a mossy sea cow: the same model drawn again in a mostly clear overlay, over either skin. */
public class ManateeMossLayer extends RenderLayer<ManateeRenderState, ManateeModel> {

    private static final Identifier LIGHT = Identifier.fromNamespaceAndPath(Constants.MOD_ID, "textures/entity/manatee_moss_light.png");
    private static final Identifier HEAVY = Identifier.fromNamespaceAndPath(Constants.MOD_ID, "textures/entity/manatee_moss_heavy.png");

    public ManateeMossLayer(RenderLayerParent<ManateeRenderState, ManateeModel> renderer) {
        super(renderer);
    }

    @Override
    public void submit(PoseStack poseStack, SubmitNodeCollector submitNodeCollector, int lightCoords, ManateeRenderState state, float yRot, float xRot) {
        if (state.moss != ManateeMoss.NONE) {
            coloredCutoutModelCopyLayerRender(this.getParentModel(), state.moss == ManateeMoss.HEAVY ? HEAVY : LIGHT, poseStack, submitNodeCollector, lightCoords, state, -1, 1);
        }
    }
}
