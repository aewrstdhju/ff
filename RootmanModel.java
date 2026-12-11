package ru.lesforest.client;

import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartNames;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.util.Mth;

/** Высокая фигура из корней: длинные руки и ветви-рога. */
public class RootmanModel extends EntityModel<LivingEntityRenderState> {
	private final ModelPart head;
	private final ModelPart leftArm;
	private final ModelPart rightArm;
	private final ModelPart leftLeg;
	private final ModelPart rightLeg;

	public RootmanModel(ModelPart root) {
		super(root);
		head = root.getChild(PartNames.HEAD);
		leftArm = root.getChild(PartNames.LEFT_ARM);
		rightArm = root.getChild(PartNames.RIGHT_ARM);
		leftLeg = root.getChild(PartNames.LEFT_LEG);
		rightLeg = root.getChild(PartNames.RIGHT_LEG);
	}

	public static LayerDefinition createLayer() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();

		// Земля находится на y = 24, ось Y направлена вниз.
		PartDefinition head = root.addOrReplaceChild(PartNames.HEAD,
				CubeListBuilder.create().texOffs(0, 0).addBox(-4, -8, -4, 8, 8, 8), PartPose.offset(0, -10, 0));
		head.addOrReplaceChild("left_branch",
				CubeListBuilder.create().texOffs(32, 0).addBox(3, -16, -1, 2, 10, 2).addBox(5, -14, -1, 4, 2, 2),
				PartPose.ZERO);
		head.addOrReplaceChild("right_branch",
				CubeListBuilder.create().texOffs(32, 0).addBox(-5, -16, -1, 2, 10, 2).addBox(-9, -12, -1, 4, 2, 2),
				PartPose.ZERO);

		root.addOrReplaceChild(PartNames.BODY,
				CubeListBuilder.create().texOffs(0, 16).addBox(-5, 0, -3, 10, 16, 6), PartPose.offset(0, -10, 0));
		root.addOrReplaceChild(PartNames.RIGHT_ARM,
				CubeListBuilder.create().texOffs(44, 16).addBox(-3, -2, -1.5F, 3, 24, 3), PartPose.offset(-5, -8, 0));
		root.addOrReplaceChild(PartNames.LEFT_ARM,
				CubeListBuilder.create().texOffs(44, 16).addBox(0, -2, -1.5F, 3, 24, 3), PartPose.offset(5, -8, 0));
		root.addOrReplaceChild(PartNames.RIGHT_LEG,
				CubeListBuilder.create().texOffs(0, 38).addBox(-2, 0, -2, 4, 18, 4), PartPose.offset(-2.5F, 6, 0));
		root.addOrReplaceChild(PartNames.LEFT_LEG,
				CubeListBuilder.create().texOffs(0, 38).addBox(-2, 0, -2, 4, 18, 4), PartPose.offset(2.5F, 6, 0));

		return LayerDefinition.create(mesh, 64, 64);
	}

	@Override
	public void setupAnim(LivingEntityRenderState state) {
		super.setupAnim(state);
		head.xRot = state.xRot * Mth.DEG_TO_RAD;
		head.yRot = state.yRot * Mth.DEG_TO_RAD;

		float swing = state.walkAnimationSpeed;
		float pos = state.walkAnimationPos * 0.5F;
		leftLeg.xRot = Mth.cos(pos + Mth.PI) * 1.1F * swing;
		rightLeg.xRot = Mth.cos(pos) * 1.1F * swing;
		leftArm.xRot = Mth.cos(pos) * 0.8F * swing;
		rightArm.xRot = Mth.cos(pos + Mth.PI) * 0.8F * swing;
		leftArm.zRot = -0.08F + Mth.sin(state.ageInTicks * 0.05F) * 0.04F;
		rightArm.zRot = -leftArm.zRot;
	}
}
