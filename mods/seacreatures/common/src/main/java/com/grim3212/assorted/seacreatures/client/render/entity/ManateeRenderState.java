package com.grim3212.assorted.seacreatures.client.render.entity;

import com.grim3212.assorted.seacreatures.common.entity.ManateeMoss;
import com.grim3212.assorted.seacreatures.common.entity.ManateeRoll;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

public class ManateeRenderState extends LivingEntityRenderState {
    /** The pitch it swims at, in radians; nose down is positive. */
    public float swimPitch;
    /** How far it leans into a turn, in radians. */
    public float bank;
    /** 0 swimming to 1 nose down in the seagrass. */
    public float grazeAmount;
    /** Flukes and the broad snout in place of the paddle and the muzzle. */
    public boolean dugong;
    /** How much algae the moss layer draws over it. */
    public ManateeMoss moss = ManateeMoss.NONE;
    /** The roll it is in the middle of, if any, and how far round it has got in radians. */
    public ManateeRoll roll = ManateeRoll.NONE;
    public float rollAngle;
}
