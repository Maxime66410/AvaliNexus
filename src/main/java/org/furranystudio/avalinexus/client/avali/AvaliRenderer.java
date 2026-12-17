/**
 * File: AvaliRenderer.java
 * Author: Maxime66410
 * Created: 2026-09-27
 * Last Modified: 2026-12-18
 */
package org.furranystudio.avalinexus.client.avali;

import com.geckolib.cache.model.BakedGeoModel;
import com.geckolib.cache.model.GeoBone;
import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.renderer.GeoEntityRenderer;
import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.RenderPassInfo;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.AnimationUtils;
import net.minecraft.client.model.effects.SpearAnimations;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.OrderedSubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.Ease;
import net.minecraft.util.Mth;
import net.minecraft.util.profiling.Profiler;
import net.minecraft.util.profiling.Zone;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwingAnimationType;
import org.furranystudio.avalinexus.Config;
import org.furranystudio.avalinexus.entity.avali.AvaliEntity;
import org.furranystudio.avalinexus.entity.avali.expression.AvaliFace;
import org.furranystudio.avalinexus.item.weapon.RailGunItem;

import java.util.Arrays;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public class AvaliRenderer<R extends LivingEntityRenderState & GeoRenderState> extends GeoEntityRenderer<AvaliEntity, R> {

    // Puts the top of the adult skull (31 px) at player height, ears and crest stick out above like a hat
    private static final float SCALE = 1.8F * 16.0F / 31.0F;

    private static final DataTicket<Boolean> BLINKING = DataTicket.create("avalinexus_blinking", Boolean.class);
    private static final DataTicket<Float> SWIM_AMOUNT = DataTicket.create("avalinexus_swim_amount", Float.class);
    private static final DataTicket<Float> SWIM_PITCH = DataTicket.create("avalinexus_swim_pitch", Float.class);
    private static final DataTicket<AvaliFace> FACE = DataTicket.create("avalinexus_face", AvaliFace.class);
    private static final DataTicket<Boolean> RIDING = DataTicket.create("avalinexus_riding", Boolean.class);
    private static final DataTicket<Boolean> RIGHT_HOLDING = DataTicket.create("avalinexus_right_holding", Boolean.class);
    private static final DataTicket<Boolean> LEFT_HOLDING = DataTicket.create("avalinexus_left_holding", Boolean.class);
    private static final DataTicket<Float> SWING = DataTicket.create("avalinexus_swing", Float.class);
    private static final DataTicket<Boolean> SWING_LEFT = DataTicket.create("avalinexus_swing_left", Boolean.class);
    private static final DataTicket<Boolean> BLOCKING = DataTicket.create("avalinexus_blocking", Boolean.class);
    private static final DataTicket<Boolean> BLOCK_LEFT = DataTicket.create("avalinexus_block_left", Boolean.class);
    private static final DataTicket<Boolean> RAIL_HOLD = DataTicket.create("avalinexus_rail_hold", Boolean.class);
    private static final DataTicket<Boolean> RIGHT_HANDED = DataTicket.create("avalinexus_right_handed", Boolean.class);
    private static final DataTicket<Boolean> RIGHT_SPEAR = DataTicket.create("avalinexus_right_spear", Boolean.class);
    private static final DataTicket<Boolean> LEFT_SPEAR = DataTicket.create("avalinexus_left_spear", Boolean.class);
    private static final DataTicket<Boolean> SWING_STAB = DataTicket.create("avalinexus_swing_stab", Boolean.class);
    private static final DataTicket<Float> SPEAR_USE_TICKS = DataTicket.create("avalinexus_spear_use_ticks", Float.class);
    private static final DataTicket<Boolean> SPEAR_USE_RIGHT = DataTicket.create("avalinexus_spear_use_right", Boolean.class);
    private static final DataTicket<ItemStack> SPEAR_USE_STACK = DataTicket.create("avalinexus_spear_use_stack", ItemStack.class);
    private static final ModelPart SPEAR_ARM = new ModelPart(List.of(), Map.of());
    private static final ModelPart SPEAR_HEAD = new ModelPart(List.of(), Map.of());
    private static final HumanoidRenderState SPEAR_STATE = new HumanoidRenderState();
    private static final DataTicket<Integer> RANGED_POSE = DataTicket.create("avalinexus_ranged_pose", Integer.class);
    private static final DataTicket<Float> CROSSBOW_CHARGE_MAX = DataTicket.create("avalinexus_crossbow_charge_max", Float.class);
    private static final DataTicket<Float> CROSSBOW_CHARGE_TICKS = DataTicket.create("avalinexus_crossbow_charge_ticks", Float.class);
    private static final int NO_RANGED_POSE = 0;
    private static final int BOW_POSE = 1;
    private static final int CROSSBOW_CHARGE_POSE = 2;
    private static final int CROSSBOW_HOLD_POSE = 3;
    private static final ModelPart POSE_RIGHT_ARM = new ModelPart(List.of(), Map.of());
    private static final ModelPart POSE_LEFT_ARM = new ModelPart(List.of(), Map.of());
    private static final String[] MOUTHS = {"Mouth Left 0", "Mouth Right 0", "Mouth Left 1", "Mouth Right 1", "Mouth Front"};
    private static final int BLINK_CYCLE = 300;
    private static final Map<String, String> ARMOR_ROOTS = Map.of(
        "armor_helmet", "head",
        "armor_body", "body",
        "armor_left_arm", "left_arm",
        "armor_right_arm", "right_arm",
        "armor_leggings_body", "body",
        "armor_left_leg", "left_leg",
        "armor_right_leg", "right_leg",
        "armor_left_foot", "left_leg",
        "armor_right_foot", "right_leg");

    private final Map<BakedGeoModel, FaceBones> faceBones = new IdentityHashMap<>();

    public AvaliRenderer(EntityRendererProvider.Context context) {
        super(context, new AvaliModel());
        withScale(SCALE);
        withRenderLayer(new AvaliOverlayLayer<>(this, AvaliLooks.COMMON_PATTERN, AvaliLooks::commonPattern, 1));
        withRenderLayer(new AvaliOverlayLayer<>(this, AvaliLooks.PATTERN, AvaliLooks::pattern, 2));
        withRenderLayer(new AvaliOverlayLayer<>(this, AvaliLooks.FEATHERS, AvaliLooks::feathers, 3));
        withRenderLayer(new AvaliOverlayLayer<>(this, AvaliLooks.FIXED, AvaliLooks::fixed, 4));
        withRenderLayer(new AvaliArmorLayer<>(this, context.getEquipmentAssets()));
        withRenderLayer(new AvaliItemLayer<>(context, this));
    }

    @Override
    public boolean shouldShowName(AvaliEntity avali, double distanceSq) {
        return switch (Config.AVALI_NAMES.get()) {
            case "always" -> avali.hasCustomName() && !avali.isInvisibleTo(Minecraft.getInstance().player);
            case "never" -> false;
            default -> super.shouldShowName(avali, distanceSq);
        };
    }

    @Override
    public R fillRenderState(AvaliEntity avali, Void relatedObject, R state, float partialTick) {
        try (Zone zone = Profiler.get().zone("avali_extract")) {
            return super.fillRenderState(avali, relatedObject, state, partialTick);
        }
    }

    @Override
    public void addRenderData(AvaliEntity avali, Void relatedObject, R state, float partialTick) {
        try (Zone zone = Profiler.get().zone("avali_render_data")) {
            fillAvaliData(avali, relatedObject, state, partialTick);
        }
    }

    @Override
    public void applyAnimationControllers(RenderPassInfo<R> renderPassInfo, BoneSnapshots snapshots) {
        try (Zone zone = Profiler.get().zone("avali_animations")) {
            super.applyAnimationControllers(renderPassInfo, snapshots);
        }
    }

    private void fillAvaliData(AvaliEntity avali, Void relatedObject, R state, float partialTick) {
        super.addRenderData(avali, relatedObject, state, partialTick);
        state.addGeckolibData(BLINKING, isBlinking(avali));
        state.addGeckolibData(SWIM_AMOUNT, avali.getSwimAmount(partialTick));
        state.addGeckolibData(SWIM_PITCH, avali.getSwimPitch(partialTick));
        state.addGeckolibData(FACE, avali.getFace());
        state.addGeckolibData(RIDING, avali.isPassenger());
        AvaliComposedTexture.Composed composed = AvaliComposedTexture.get(avali);
        if (composed != null) {
            state.addGeckolibData(AvaliComposedTexture.TICKET, composed);
        }
        state.addGeckolibData(AvaliLooks.TEXTURE, composed != null ? composed.texture() : AvaliLooks.texture(avali));
        HumanoidArm mainArm = avali.getMainArm();
        boolean rightHanded = mainArm == HumanoidArm.RIGHT;
        state.addGeckolibData(RIGHT_HOLDING, !(rightHanded ? avali.getMainHandItem() : avali.getOffhandItem()).isEmpty());
        state.addGeckolibData(LEFT_HOLDING, !(rightHanded ? avali.getOffhandItem() : avali.getMainHandItem()).isEmpty());
        LivingEntity.SwingDescription swing = avali.getCurrentSwing();
        state.addGeckolibData(SWING, swing == null ? 0.0F : avali.getSwingAnimation(partialTick));
        state.addGeckolibData(SWING_LEFT, swing != null && swing.hand().asArm(mainArm) == HumanoidArm.LEFT);
        state.addGeckolibData(BLOCKING, avali.isUsingItem() && avali.getUsedItemHand() == InteractionHand.OFF_HAND);
        state.addGeckolibData(BLOCK_LEFT, InteractionHand.OFF_HAND.asArm(mainArm) == HumanoidArm.LEFT);
        state.addGeckolibData(RAIL_HOLD, swing == null && avali.getMainHandItem().getItem() instanceof RailGunItem);
        state.addGeckolibData(RIGHT_HANDED, rightHanded);
        state.addGeckolibData(RIGHT_SPEAR, HumanoidMobRenderer.usesSpearPose(avali.getItemHeldByArm(HumanoidArm.RIGHT), HumanoidArm.RIGHT, avali));
        state.addGeckolibData(LEFT_SPEAR, HumanoidMobRenderer.usesSpearPose(avali.getItemHeldByArm(HumanoidArm.LEFT), HumanoidArm.LEFT, avali));
        state.addGeckolibData(SWING_STAB, swing != null && swing.animation().type() == SwingAnimationType.STAB);
        boolean spearUse = avali.isUsingItem() && avali.getUseItem().has(DataComponents.KINETIC_WEAPON);
        state.addGeckolibData(SPEAR_USE_TICKS, spearUse ? avali.getTicksUsingItem(partialTick) : 0.0F);
        state.addGeckolibData(SPEAR_USE_RIGHT, spearUse && avali.getUsedItemHand().asArm(mainArm) == HumanoidArm.RIGHT);
        state.addGeckolibData(SPEAR_USE_STACK, spearUse ? avali.getUseItem() : ItemStack.EMPTY);
        int rangedPose = rangedPose(avali);
        state.addGeckolibData(RANGED_POSE, rangedPose);
        state.addGeckolibData(CROSSBOW_CHARGE_MAX, rangedPose == CROSSBOW_CHARGE_POSE
            ? (float) CrossbowItem.getChargeDuration(avali.getUseItem(), avali) : 1.0F);
        state.addGeckolibData(CROSSBOW_CHARGE_TICKS, rangedPose == CROSSBOW_CHARGE_POSE ? avali.getTicksUsingItem(partialTick) : 0.0F);
    }

    @Override
    public void submitRenderTasks(RenderPassInfo<R> renderPassInfo, OrderedSubmitNodeCollector renderTasks, RenderType renderType) {
        if (renderType == null || renderPassInfo.model().isMissingno()) {
            super.submitRenderTasks(renderPassInfo, renderTasks, renderType);
            return;
        }
        AvaliComposedTexture.Composed composed = renderPassInfo.getOrDefaultGeckolibData(AvaliComposedTexture.TICKET, null);
        List<Identifier> textures = composed != null ? composed.sources() : List.of(getTextureLocation(renderPassInfo.renderState()));
        int light = renderPassInfo.packedLight();
        int overlay = renderPassInfo.packedOverlay();
        int color = composed != null ? ARGB.color(ARGB.alpha(renderPassInfo.renderColor()), 0xFFFFFF) : renderPassInfo.renderColor();
        renderTasks.submitCustomGeometry(renderPassInfo.poseStack(), renderType, (pose, buffer) -> {
            PoseStack poseStack = renderPassInfo.poseStack();
            poseStack.pushPose();
            poseStack.last().set(pose);
            renderPassInfo.renderPosed(() -> AvaliVisibleFaces.render(renderPassInfo, textures, buffer, light, overlay, color));
            poseStack.popPose();
        });
    }

    @Override
    public int getRenderColor(AvaliEntity avali, Void relatedObject, float partialTick) {
        int color = super.getRenderColor(avali, relatedObject, partialTick);
        return AvaliLooks.tinted(avali) ? ARGB.multiply(color, ARGB.opaque(avali.getColors().base())) : color;
    }

    @Override
    protected void applyRotations(RenderPassInfo<R> renderPassInfo, PoseStack poseStack, float nativeScale) {
        super.applyRotations(renderPassInfo, poseStack, nativeScale);

        R state = renderPassInfo.renderState();
        float swim = state.getOrDefaultGeckolibData(SWIM_AMOUNT, 0.0F);
        if (swim > 0.0F) {
            float pitch = state.getOrDefaultGeckolibData(SWIM_PITCH, 0.0F);
            poseStack.rotateDegrees(Axis.XP, Mth.lerp(swim, 0.0F, -90.0F - pitch));
            poseStack.translate(0.0F, -swim, 0.3F * swim);
        }
    }

    @Override
    public void adjustModelBonesForRender(RenderPassInfo<R> renderPassInfo, BoneSnapshots snapshots) {
        try (Zone zone = Profiler.get().zone("avali_pose")) {
            adjustBones(renderPassInfo, snapshots);
        }
    }

    private void adjustBones(RenderPassInfo<R> renderPassInfo, BoneSnapshots snapshots) {
        super.adjustModelBonesForRender(renderPassInfo, snapshots);

        R state = renderPassInfo.renderState();
        float swim = state.getOrDefaultGeckolibData(SWIM_AMOUNT, 0.0F);
        float pos = state.walkAnimationPos;
        boolean sleeping = state.hasPose(Pose.SLEEPING);
        boolean riding = state.getOrDefaultGeckolibData(RIDING, false);
        float speed = sleeping || riding ? 0.0F : Math.min(state.walkAnimationSpeed, 1.0F);

        Rotation head = sleeping ? new Rotation(0.0F, 0.0F, 0.0F)
            : new Rotation(state.xRot * Mth.DEG_TO_RAD, state.yRot * Mth.DEG_TO_RAD, 0.0F);
        Rotation rightArm = new Rotation(Mth.cos(pos * 0.6662F + Mth.PI) * speed, 0.0F, 0.0F);
        Rotation leftArm = new Rotation(Mth.cos(pos * 0.6662F) * speed, 0.0F, 0.0F);
        Rotation rightLeg = new Rotation(Mth.cos(pos * 0.6662F) * 1.4F * speed, 0.0F, 0.0F);
        Rotation leftLeg = new Rotation(Mth.cos(pos * 0.6662F + Mth.PI) * 1.4F * speed, 0.0F, 0.0F);

        // Vanilla sitting pose, the CPM riding animation goes on top of it
        if (riding) {
            rightArm = new Rotation(rightArm.x - Mth.PI / 5.0F, rightArm.y, rightArm.z);
            leftArm = new Rotation(leftArm.x - Mth.PI / 5.0F, leftArm.y, leftArm.z);
            rightLeg = new Rotation(-1.4137167F, Mth.PI / 10.0F, 0.07853982F);
            leftLeg = new Rotation(-1.4137167F, -Mth.PI / 10.0F, -0.07853982F);
        }

        if (state.getOrDefaultGeckolibData(RIGHT_HOLDING, false)) {
            rightArm = holding(rightArm);
        }
        if (state.getOrDefaultGeckolibData(LEFT_HOLDING, false)) {
            leftArm = holding(leftArm);
        }
        if (state.getOrDefaultGeckolibData(BLOCKING, false)) {
            if (state.getOrDefaultGeckolibData(BLOCK_LEFT, true)) {
                leftArm = new Rotation(leftArm.x - 0.4F, 0.3F, leftArm.z);
            } else {
                rightArm = new Rotation(rightArm.x - 0.4F, -0.3F, rightArm.z);
            }
        }

        boolean rightSpear = state.getOrDefaultGeckolibData(RIGHT_SPEAR, false);
        boolean leftSpear = state.getOrDefaultGeckolibData(LEFT_SPEAR, false);
        float spearUseTicks = state.getOrDefaultGeckolibData(SPEAR_USE_TICKS, 0.0F);
        boolean spearUseRight = state.getOrDefaultGeckolibData(SPEAR_USE_RIGHT, false);
        ItemStack spearUseStack = state.getOrDefaultGeckolibData(SPEAR_USE_STACK, ItemStack.EMPTY);
        if (rightSpear) {
            rightArm = spearHold(head, HumanoidArm.RIGHT, swim > 0.0F, spearUseRight ? spearUseTicks : 0.0F, spearUseRight ? spearUseStack : ItemStack.EMPTY);
        }
        if (leftSpear) {
            leftArm = spearHold(head, HumanoidArm.LEFT, swim > 0.0F, spearUseRight ? 0.0F : spearUseTicks, spearUseRight ? ItemStack.EMPTY : spearUseStack);
        }

        if (state.getOrDefaultGeckolibData(RAIL_HOLD, false)) {
            boolean right = state.getOrDefaultGeckolibData(RIGHT_HANDED, true);
            Rotation holdingArm = new Rotation(-Mth.HALF_PI + head.x + 0.1F, (right ? -0.3F : 0.3F) + head.y, 0.0F);
            Rotation shootingArm = new Rotation(-1.5F + head.x, (right ? 0.6F : -0.6F) + head.y, 0.0F);
            rightArm = right ? holdingArm : shootingArm;
            leftArm = right ? shootingArm : holdingArm;
        }

        int rangedPose = state.getOrDefaultGeckolibData(RANGED_POSE, NO_RANGED_POSE);
        if (rangedPose != NO_RANGED_POSE) {
            boolean right = state.getOrDefaultGeckolibData(RIGHT_HANDED, true);
            POSE_RIGHT_ARM.setRotation(rightArm.x, rightArm.y, rightArm.z);
            POSE_LEFT_ARM.setRotation(leftArm.x, leftArm.y, leftArm.z);
            SPEAR_HEAD.setRotation(head.x, head.y, head.z);
            if (rangedPose == BOW_POSE) {
                POSE_RIGHT_ARM.yRot = -0.1F + head.y - (right ? 0.0F : 0.4F);
                POSE_LEFT_ARM.yRot = 0.1F + head.y + (right ? 0.4F : 0.0F);
                POSE_RIGHT_ARM.xRot = -Mth.HALF_PI + head.x;
                POSE_LEFT_ARM.xRot = -Mth.HALF_PI + head.x;
            } else if (rangedPose == CROSSBOW_CHARGE_POSE) {
                AnimationUtils.animateCrossbowCharge(POSE_RIGHT_ARM, POSE_LEFT_ARM, state.getOrDefaultGeckolibData(CROSSBOW_CHARGE_MAX, 1.0F),
                    state.getOrDefaultGeckolibData(CROSSBOW_CHARGE_TICKS, 0.0F), right);
            } else {
                AnimationUtils.animateCrossbowHold(POSE_RIGHT_ARM, POSE_LEFT_ARM, SPEAR_HEAD, right);
            }
            rightArm = new Rotation(POSE_RIGHT_ARM.xRot, POSE_RIGHT_ARM.yRot, POSE_RIGHT_ARM.zRot);
            leftArm = new Rotation(POSE_LEFT_ARM.xRot, POSE_LEFT_ARM.yRot, POSE_LEFT_ARM.zRot);
        }

        float swing = state.getOrDefaultGeckolibData(SWING, 0.0F);
        if (swing > 0.0F) {
            boolean swingLeft = state.getOrDefaultGeckolibData(SWING_LEFT, false);
            float twist = Mth.sin(Mth.sqrt(swing) * Mth.PI * 2.0F) * 0.2F * (swingLeft ? -1.0F : 1.0F);
            if (state.getOrDefaultGeckolibData(SWING_STAB, false)) {
                float stab = (90.0F * SpearMotion.prepare(swing) - 120.0F * SpearMotion.attack(swing)
                    + 30.0F * SpearMotion.retract(swing)) * Mth.DEG_TO_RAD;
                if (swingLeft) {
                    leftArm = new Rotation(leftArm.x + stab, leftArm.y, leftArm.z);
                } else {
                    rightArm = new Rotation(rightArm.x + stab, rightArm.y, rightArm.z);
                }
            } else {
                rightArm = new Rotation(rightArm.x, rightArm.y + twist, rightArm.z);
                leftArm = new Rotation(leftArm.x + twist, leftArm.y + twist, leftArm.z);
                float lift = Mth.sin(Ease.outQuart(swing) * Mth.PI) * 1.2F + Mth.sin(swing * Mth.PI) * -(head.x - 0.7F) * 0.75F;
                float roll = Mth.sin(swing * Mth.PI) * -0.4F;
                if (swingLeft) {
                    leftArm = new Rotation(leftArm.x - lift, leftArm.y + twist * 2.0F, leftArm.z + roll);
                } else {
                    rightArm = new Rotation(rightArm.x - lift, rightArm.y + twist * 2.0F, rightArm.z + roll);
                }
            }
            rotateBone(snapshots, "body", new Rotation(0.0F, twist, 0.0F));
        }

        if (swim > 0.0F) {
            head = new Rotation(Mth.rotLerpRad(swim, head.x, -Mth.PI / 4.0F), head.y, head.z);
            Rotation[] stroke = swimStroke(pos);
            if (!leftSpear) {
                leftArm = leftArm.lerpTo(stroke[0], swim);
            }
            if (!rightSpear) {
                rightArm = rightArm.lerpTo(stroke[1], swim);
            }
            leftLeg = new Rotation(Mth.lerp(swim, leftLeg.x, 0.3F * Mth.cos(pos * 0.33333334F + Mth.PI)), 0.0F, 0.0F);
            rightLeg = new Rotation(Mth.lerp(swim, rightLeg.x, 0.3F * Mth.cos(pos * 0.33333334F)), 0.0F, 0.0F);
        }

        rotateBone(snapshots, "head", head);
        rotateBone(snapshots, "left_arm", leftArm);
        rotateBone(snapshots, "right_arm", rightArm);
        rotateBone(snapshots, "left_leg", leftLeg);
        rotateBone(snapshots, "right_leg", rightLeg);
        ARMOR_ROOTS.forEach((armor, part) -> snapshots.get(part).ifPresent(source -> snapshots.ifPresent(armor, target -> target
            .setRotation(source.getRotX(), source.getRotY(), source.getRotZ())
            .setTranslation(source.getTranslateX(), source.getTranslateY(), source.getTranslateZ()))));

        FaceBones bones = faceBones.computeIfAbsent(renderPassInfo.model(), FaceBones::new);
        setVisible(snapshots, bones.hidden, false);

        applyFace(snapshots, bones, state.getOrDefaultGeckolibData(FACE, AvaliFace.NEUTRAL), state.getOrDefaultGeckolibData(BLINKING, false));
    }

    private static void applyFace(BoneSnapshots snapshots, FaceBones bones, AvaliFace face, boolean blinking) {
        String eyes = blinking ? "Closed" : face.eyes();
        if (!eyes.equals("Normal")) {
            setVisible(snapshots, bones.eyes("Normal"), false);
            setVisible(snapshots, bones.eyes(eyes), true);
        }
        if (!face.mouth().equals("Normal")) {
            setVisible(snapshots, bones.mouths("Normal"), false);
            setVisible(snapshots, bones.mouths(face.mouth()), true);
        }
        if (face.blush()) {
            setVisible(snapshots, bones.blush, true);
        }
        if (face.tongue()) {
            setVisible(snapshots, bones.tongue, true);
        }
    }

    // Player crawl stroke over a 26 unit cycle, returns left then right arm
    private static Rotation[] swimStroke(float pos) {
        float cycle = pos % 26.0F;
        if (cycle < 14.0F) {
            float progress = quadraticArmUpdate(cycle) / quadraticArmUpdate(14.0F);
            return new Rotation[] {
                new Rotation(0.0F, Mth.PI, Mth.PI + 1.8707964F * progress),
                new Rotation(0.0F, Mth.PI, Mth.PI - 1.8707964F * progress)};
        }
        if (cycle < 22.0F) {
            float progress = (cycle - 14.0F) / 8.0F;
            return new Rotation[] {
                new Rotation(Mth.HALF_PI * progress, Mth.PI, 5.012389F - 1.8707964F * progress),
                new Rotation(Mth.HALF_PI * progress, Mth.PI, 1.2707963F + 1.8707964F * progress)};
        }
        float progress = (cycle - 22.0F) / 4.0F;
        float x = Mth.HALF_PI - Mth.HALF_PI * progress;
        return new Rotation[] {new Rotation(x, Mth.PI, Mth.PI), new Rotation(x, Mth.PI, Mth.PI)};
    }

    private static int rangedPose(AvaliEntity avali) {
        ItemStack weapon = avali.getMainHandItem();
        boolean using = avali.isUsingItem() && avali.getUsedItemHand() == InteractionHand.MAIN_HAND;
        if (weapon.getItem() instanceof BowItem) {
            return using || avali.isAggressive() ? BOW_POSE : NO_RANGED_POSE;
        }
        if (weapon.getItem() instanceof CrossbowItem) {
            if (using) {
                return CROSSBOW_CHARGE_POSE;
            }
            return CrossbowItem.isCharged(weapon) || avali.isAggressive() ? CROSSBOW_HOLD_POSE : NO_RANGED_POSE;
        }
        return NO_RANGED_POSE;
    }

    private static Rotation spearHold(Rotation head, HumanoidArm arm, boolean swimming, float useTicks, ItemStack useStack) {
        SPEAR_ARM.setRotation(0.0F, 0.0F, 0.0F);
        SPEAR_HEAD.setRotation(head.x, head.y, head.z);
        SPEAR_STATE.swimAmount = swimming ? 1.0F : 0.0F;
        SPEAR_STATE.isFallFlying = false;
        SPEAR_STATE.ticksUsingItem = useTicks;
        SPEAR_STATE.isUsingItem = useTicks > 0.0F;
        SPEAR_STATE.mainArm = arm;
        SPEAR_STATE.useItemHand = InteractionHand.MAIN_HAND;
        SpearAnimations.thirdPersonHandUse(SPEAR_ARM, SPEAR_HEAD, arm, useStack, SPEAR_STATE);
        return new Rotation(SPEAR_ARM.xRot, SPEAR_ARM.yRot, SPEAR_ARM.zRot);
    }

    private static Rotation holding(Rotation arm) {
        return new Rotation(arm.x * 0.5F - Mth.PI / 10.0F, 0.0F, arm.z);
    }

    private static float quadraticArmUpdate(float value) {
        return -65.0F * value + value * value;
    }

    // Geo bones have X and Y flipped compared to vanilla model parts
    private static void rotateBone(BoneSnapshots snapshots, String bone, Rotation rotation) {
        snapshots.ifPresent(bone, snapshot -> snapshot.setRotation(
            snapshot.getRotX() - rotation.x,
            snapshot.getRotY() - rotation.y,
            snapshot.getRotZ() + rotation.z));
    }

    // Same timing as the CPM blink: two short blinks every 15 seconds, offset per Avali so they don't sync up
    private static boolean isBlinking(AvaliEntity avali) {
        int tick = Math.floorMod(avali.tickCount + avali.getId() * 97, BLINK_CYCLE);
        return (tick >= 10 && tick < 15) || (tick >= 128 && tick < 133);
    }

    private static void setVisible(BoneSnapshots snapshots, GeoBone[] bones, boolean visible) {
        for (GeoBone bone : bones) {
            snapshots.get(bone).skipRender(!visible);
        }
    }

    // Hidden in Blockbench but the geo export doesn't keep that, so alt expressions and armor would all show
    private static boolean isHiddenByDefault(String bone) {
        if (bone.startsWith("Eye ") || bone.startsWith("Mouth ")) {
            return !bone.endsWith(" Normal");
        }
        return bone.startsWith("Cheek ") || bone.startsWith("Tongue") || bone.startsWith("Feathers Crest Front")
            || bone.startsWith("Outfit Thigh") || bone.startsWith("Outfit Calf") || bone.startsWith("Outfit Foot")
            || bone.startsWith("Outfit Toes") || bone.startsWith("Helmet") || bone.startsWith("Earplate")
            || bone.startsWith("Chestplate") || bone.startsWith("Leggings") || bone.startsWith("Boots");
    }

    private static final class FaceBones {

        private final Map<String, GeoBone> lookup;
        private final GeoBone[] hidden;
        private final GeoBone[] blush;
        private final GeoBone[] tongue;
        private final Map<String, GeoBone[]> eyes = new HashMap<>();
        private final Map<String, GeoBone[]> mouths = new HashMap<>();

        private FaceBones(BakedGeoModel model) {
            lookup = model.boneLookup().get();
            hidden = lookup.entrySet().stream().filter(entry -> isHiddenByDefault(entry.getKey())).map(Map.Entry::getValue).toArray(GeoBone[]::new);
            blush = find("Cheek Left Blush", "Cheek Right Blush");
            tongue = find("Tongue");
        }

        private GeoBone[] eyes(String variant) {
            return eyes.computeIfAbsent(variant, key -> find("Eye Left " + key, "Eye Glow Left " + key, "Eye Right " + key, "Eye Glow Right " + key));
        }

        private GeoBone[] mouths(String variant) {
            return mouths.computeIfAbsent(variant, key -> find(Arrays.stream(MOUTHS).map(mouth -> mouth + " " + key).toArray(String[]::new)));
        }

        private GeoBone[] find(String... names) {
            return Arrays.stream(names).map(lookup::get).filter(Objects::nonNull).toArray(GeoBone[]::new);
        }
    }

    private record Rotation(float x, float y, float z) {

        Rotation lerpTo(Rotation target, float delta) {
            return new Rotation(
                Mth.rotLerpRad(delta, x, target.x),
                Mth.rotLerpRad(delta, y, target.y),
                Mth.rotLerpRad(delta, z, target.z));
        }
    }
}
