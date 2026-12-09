package com.grim3212.assorted.seacreatures.client.render.model;

import com.grim3212.assorted.seacreatures.client.render.entity.ManateeRenderState;
import com.grim3212.assorted.seacreatures.common.entity.ManateeRoll;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/**
 * The manatee at its own size: a barrel of a body in three lengths, with both the manatee's paddle and
 * muzzle and the dugong's flukes and snout, of which the variant shows one pair.
 */
public class ManateeModel extends EntityModel<ManateeRenderState> {

    private final ModelPart body;
    private final ModelPart head;
    private final ModelPart muzzle;
    private final ModelPart dugongMuzzle;
    private final ModelPart tail;
    private final ModelPart tailEnd;
    private final ModelPart paddle;
    private final ModelPart flukes;
    private final ModelPart leftFlipper;
    private final ModelPart rightFlipper;

    public ManateeModel(ModelPart root) {
        super(root);
        this.body = root.getChild("body");
        this.head = this.body.getChild("head");
        this.muzzle = this.head.getChild("muzzle");
        this.dugongMuzzle = this.head.getChild("dugong_muzzle");
        this.tail = this.body.getChild("tail");
        this.tailEnd = this.tail.getChild("tail_end");
        this.paddle = this.tailEnd.getChild("paddle");
        this.flukes = this.tailEnd.getChild("flukes");
        this.leftFlipper = this.body.getChild("left_flipper");
        this.rightFlipper = this.body.getChild("right_flipper");
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        // Pivoted at its middle, so it pitches into a dive and leans into a turn in place.
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 0).addBox(-7.0F, -5.5F, -9.0F, 14.0F, 11.0F, 18.0F), PartPose.offset(0.0F, 17.0F, 0.0F));
        PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create().texOffs(64, 0).addBox(-5.0F, -4.5F, -8.0F, 10.0F, 9.0F, 8.0F), PartPose.offset(0.0F, 0.5F, -9.0F));
        head.addOrReplaceChild("muzzle", CubeListBuilder.create().texOffs(100, 0).addBox(-4.0F, -1.5F, -4.0F, 8.0F, 5.0F, 4.0F), PartPose.offset(0.0F, 1.5F, -8.0F));
        head.addOrReplaceChild("dugong_muzzle", CubeListBuilder.create().texOffs(100, 10).addBox(-4.5F, -0.5F, -3.0F, 9.0F, 4.0F, 3.0F), PartPose.offset(0.0F, 2.5F, -8.0F));
        PartDefinition tail = body.addOrReplaceChild("tail", CubeListBuilder.create().texOffs(0, 30).addBox(-5.5F, -4.0F, 0.0F, 11.0F, 8.0F, 7.0F), PartPose.offset(0.0F, 0.0F, 9.0F));
        PartDefinition tailEnd = tail.addOrReplaceChild("tail_end", CubeListBuilder.create().texOffs(36, 30).addBox(-3.5F, -2.5F, 0.0F, 7.0F, 5.0F, 6.0F), PartPose.offset(0.0F, 0.5F, 7.0F));
        tailEnd.addOrReplaceChild("paddle", CubeListBuilder.create().texOffs(62, 30).addBox(-6.5F, -0.5F, 0.0F, 13.0F, 1.0F, 8.0F), PartPose.offset(0.0F, 0.0F, 6.0F));
        tailEnd.addOrReplaceChild("flukes", CubeListBuilder.create().texOffs(0, 46).addBox(-9.0F, -0.5F, 0.0F, 18.0F, 1.0F, 5.0F), PartPose.offset(0.0F, 0.0F, 6.0F));
        body.addOrReplaceChild("left_flipper", CubeListBuilder.create().texOffs(46, 46).addBox(0.0F, -0.5F, -2.5F, 6.0F, 1.0F, 5.0F), PartPose.offset(7.0F, 3.0F, -5.0F));
        // Mirrored, so the one flipper skin's rounded tip ends up at the outer end of both.
        body.addOrReplaceChild("right_flipper", CubeListBuilder.create().texOffs(46, 46).mirror().addBox(-6.0F, -0.5F, -2.5F, 6.0F, 1.0F, 5.0F), PartPose.offset(-7.0F, 3.0F, -5.0F));

        return LayerDefinition.create(mesh, 128, 64);
    }

    @Override
    public void setupAnim(ManateeRenderState state) {
        super.setupAnim(state);

        this.muzzle.visible = !state.dugong;
        this.paddle.visible = !state.dugong;
        this.dugongMuzzle.visible = state.dugong;
        this.flukes.visible = state.dugong;

        float speed = Math.min(state.walkAnimationSpeed, 1.0F);
        float stroke = state.ageInTicks * 0.12F;
        // Never quite still: hanging in the water is the same stroke, only lazier.
        float power = 0.25F + 0.75F * speed;
        float graze = state.grazeAmount;

        // Grazing, the body tips nose down and the head drops further, while the tail stays nearer level.
        this.body.xRot = state.swimPitch + Mth.sin(stroke) * 0.03F * power + graze * 0.45F;
        this.body.zRot = state.bank;
        // At play the whole animal turns about its middle: over on its length for a barrel roll, nose first for a somersault.
        if (state.roll == ManateeRoll.BARREL) {
            this.body.zRot += state.rollAngle;
        } else if (state.roll == ManateeRoll.SOMERSAULT) {
            this.body.xRot += state.rollAngle;
        }
        this.head.xRot = -state.swimPitch * 0.15F - Mth.sin(stroke - 0.3F) * 0.04F * power + graze * 0.35F;
        this.tail.xRot = Mth.sin(stroke - 0.9F) * 0.14F * power - graze * 0.25F;
        this.tailEnd.xRot = Mth.sin(stroke - 1.8F) * 0.22F * power - graze * 0.1F;
        float tailTip = Mth.sin(stroke - 2.7F) * 0.35F * power;
        this.paddle.xRot = tailTip;
        this.flukes.xRot = tailTip;

        // Flippers held out and trimmed back at speed, flapping gently, dipped on the inside of a turn, and sculling while it grazes.
        float flap = Mth.sin(stroke * 0.5F) * 0.12F;
        float scull = graze * Mth.sin(stroke * 1.5F) * 0.2F;
        this.leftFlipper.zRot = 0.35F + flap - state.bank * 0.5F;
        this.rightFlipper.zRot = -0.35F - flap - state.bank * 0.5F;
        this.leftFlipper.yRot = -0.4F - 0.3F * speed;
        this.rightFlipper.yRot = 0.4F + 0.3F * speed;
        this.leftFlipper.xRot = scull;
        this.rightFlipper.xRot = scull;
    }
}
