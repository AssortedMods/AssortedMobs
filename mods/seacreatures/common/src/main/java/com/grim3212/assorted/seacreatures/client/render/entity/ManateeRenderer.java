package com.grim3212.assorted.seacreatures.client.render.entity;

import com.grim3212.assorted.seacreatures.Constants;
import com.grim3212.assorted.seacreatures.client.render.model.ManateeModel;
import com.grim3212.assorted.seacreatures.client.render.model.SeaCreaturesModelLayers;
import com.grim3212.assorted.seacreatures.common.entity.Manatee;
import com.grim3212.assorted.seacreatures.common.entity.ManateeVariant;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

/** One model for both sea cows, skinned by variant; a calf is the same skin at half size. */
public class ManateeRenderer extends MobRenderer<Manatee, ManateeRenderState, ManateeModel> {

    private static final Identifier MANATEE = Identifier.fromNamespaceAndPath(Constants.MOD_ID, "textures/entity/manatee.png");
    private static final Identifier DUGONG = Identifier.fromNamespaceAndPath(Constants.MOD_ID, "textures/entity/dugong.png");

    public ManateeRenderer(EntityRendererProvider.Context context) {
        super(context, new ManateeModel(context.bakeLayer(SeaCreaturesModelLayers.MANATEE)), 0.7F);
        this.addLayer(new ManateeMossLayer(this));
    }

    @Override
    public ManateeRenderState createRenderState() {
        return new ManateeRenderState();
    }

    @Override
    public void extractRenderState(Manatee entity, ManateeRenderState state, float partialTicks) {
        super.extractRenderState(entity, state, partialTicks);
        state.swimPitch = entity.getSwimPitch(partialTicks) * Mth.DEG_TO_RAD;
        state.bank = entity.getBank(partialTicks);
        state.grazeAmount = entity.getGrazeAmount(partialTicks);
        state.dugong = entity.getVariant() == ManateeVariant.DUGONG;
        state.moss = entity.getMoss();
        state.roll = entity.getRoll();
        state.rollAngle = entity.getRollAngle(partialTicks);
    }

    /** The same half LivingEntity#getAgeScale shrinks a calf's hitbox to, so what you see is what it collides with. 1 for an adult. */
    @Override
    protected void scale(ManateeRenderState state, PoseStack poseStack) {
        poseStack.scale(state.ageScale, state.ageScale, state.ageScale);
    }

    @Override
    public Identifier getTextureLocation(ManateeRenderState state) {
        return state.dugong ? DUGONG : MANATEE;
    }
}
