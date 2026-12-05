package dev.lumareth.moremissiles.compat.warium.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.lumareth.moremissiles.WariumBetterMissiles;
import dev.lumareth.moremissiles.compat.warium.entity.HunterSpearMissileEntity;
import dev.lumareth.moremissiles.compat.warium.item.WariumModItems;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

/**
 * Renders the Hunter Spear pointing along its flight path. Uses the GeckoLib model
 * {@code geo/entity/hunter_spear_missile.geo.json} (nose towards north / -Z) once it exists, and the Hunter missile
 * item as a placeholder until then.
 */
public class HunterSpearMissileRenderer extends EntityRenderer<HunterSpearMissileEntity> {
    private static final ResourceLocation MODEL_NAME = ResourceLocation.fromNamespaceAndPath(WariumBetterMissiles.MOD_ID, "hunter_spear_missile");
    private static final ResourceLocation GEO_FILE = ResourceLocation.fromNamespaceAndPath(WariumBetterMissiles.MOD_ID, "geo/entity/hunter_spear_missile.geo.json");
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(WariumBetterMissiles.MOD_ID, "textures/entity/hunter_spear_missile.png");
    // Height of the missile's centre line in the model, in blocks
    private static final float MODEL_AXIS_HEIGHT = 6.0F / 16.0F;

    private final GeoModelRenderer geoRenderer;
    private final ItemRenderer itemRenderer;

    public HunterSpearMissileRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.geoRenderer = new GeoModelRenderer(context);
        this.itemRenderer = context.getItemRenderer();
    }

    @Override
    public void render(HunterSpearMissileEntity entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        poseStack.pushPose();
        // Rotate around the middle of the hitbox, not its bottom
        poseStack.translate(0.0F, entity.getBbHeight() / 2.0F, 0.0F);
        // Arrow rotations: yaw 0 = south, positive pitch = nose up. Turn the north-facing model onto the flight path
        float yaw = Mth.lerp(partialTick, entity.yRotO, entity.getYRot());
        float pitch = Mth.lerp(partialTick, entity.xRotO, entity.getXRot());
        poseStack.mulPose(Axis.YP.rotationDegrees(yaw + 180.0F));
        poseStack.mulPose(Axis.XP.rotationDegrees(pitch));
        // The model's centre line sits 6 px above its origin; put it on the rotation point
        poseStack.translate(0.0F, -MODEL_AXIS_HEIGHT, 0.0F);

        if (hasGeoModel()) {
            geoRenderer.render(entity, entityYaw, partialTick, poseStack, buffer, packedLight);
        } else {
            itemRenderer.renderStatic(new ItemStack(WariumModItems.HUNTER_MISSILE.get()), ItemDisplayContext.FIXED, packedLight,
                    OverlayTexture.NO_OVERLAY, poseStack, buffer, entity.level(), entity.getId());
        }
        poseStack.popPose();
        super.render(entity, entityYaw, partialTick, poseStack, buffer, packedLight);
    }

    private static boolean hasGeoModel() {
        return Minecraft.getInstance().getResourceManager().getResource(GEO_FILE).isPresent();
    }

    @Override
    public ResourceLocation getTextureLocation(HunterSpearMissileEntity entity) {
        return TEXTURE;
    }

    /**
     * GeckoLib renderer with its own rotation disabled; the outer renderer already orients the model.
     */
    private static class GeoModelRenderer extends GeoEntityRenderer<HunterSpearMissileEntity> {
        GeoModelRenderer(EntityRendererProvider.Context context) {
            super(context, new DefaultedEntityGeoModel<>(MODEL_NAME));
        }

        @Override
        protected void applyRotations(HunterSpearMissileEntity animatable, PoseStack poseStack, float ageInTicks, float rotationYaw, float partialTick, float nativeScale) {
        }
    }
}
