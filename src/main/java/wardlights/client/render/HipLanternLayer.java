package wardlights.client.render;

import java.nio.FloatBuffer;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.AbstractClientPlayer;
import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.renderer.ActiveRenderInfo;
import net.minecraft.client.renderer.GLAllocation;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.entity.RenderPlayer;
import net.minecraft.client.renderer.entity.layers.LayerRenderer;
import net.minecraft.client.renderer.tileentity.TileEntityItemStackRenderer;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.MathHelper;
import net.minecraftforge.fml.common.ObfuscationReflectionHelper;
import org.lwjgl.opengl.GL11;
import wardlights.config.WardlightsConfig;
import wardlights.lantern.LanternType;
import wardlights.lantern.LanternUtil;
import wardlights.lantern.item.ItemLanternBase;

/** Draws the lantern worn in a Baubles slot, hanging from the right side of the belt. */
public final class HipLanternLayer implements LayerRenderer<AbstractClientPlayer> {
	private static final float PIXEL = 0.0625F;
	private static final float BELT = 10.75F;          // belt height below the neck, in pixels
	private static final float HIP = 4.25F;            // half the hips, with the skin's outer layer
	private static final float FORWARD = 1.0F;
	private static final float HANDLE = 1.1F;          // from the waist to the middle of the handle
	private static final float TOP = 9.5F;             // top of the handle in the lantern models

	private static final Map<EntityPlayer, HipLanternSwing> SWINGS = new WeakHashMap<>();
	private static final FloatBuffer BUFFER = GLAllocation.createDirectFloatBuffer(16);
	private static final double[] ANCHOR = new double[3], AXES = new double[9];
	private static FloatBuffer cameraMatrix;

	private final RenderPlayer renderer;

	public HipLanternLayer(RenderPlayer renderer) {
		this.renderer = renderer;
	}

	@Override
	public void doRenderLayer(AbstractClientPlayer player, float limbSwing, float limbAmount, float partialTicks,
							  float age, float headYaw, float headPitch, float scale) {
		if (player.isInvisible()) return;
		ItemStack lantern = LanternUtil.getWornLantern(player);
		if (lantern.isEmpty()) return;
		TileEntityItemStackRenderer model = lantern.getItem().getTileEntityItemStackRenderer();

		float size = (float) WardlightsConfig.client.hipLanternSize;
		float hip = HIP + armor(player);
		float out = hip + HANDLE * size + (float) WardlightsConfig.client.hipLanternOffsetOut;

		GlStateManager.pushMatrix();
		if (player.isSneaking()) GlStateManager.translate(0.0F, 0.2F, 0.0F);
		((ModelBiped) renderer.getMainModel()).bipedBody.postRender(PIXEL);
		GlStateManager.translate(-out * PIXEL, (BELT - (float) WardlightsConfig.client.hipLanternOffsetUp) * PIXEL,
								 -(FORWARD + (float) WardlightsConfig.client.hipLanternOffsetForward) * PIXEL);

		HipLanternSwing swing = SWINGS.computeIfAbsent(player, p -> new HipLanternSwing());
		if (readWorld(player, partialTicks)) {
			addSteps(limbSwing, limbAmount);
			swing.update(player.ticksExisted + (double) partialTicks, ANCHOR, AXES);
		}

		GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
		// turn "straight down" to where the weight hangs
		float angle = (float) Math.toDegrees(Math.acos(MathHelper.clamp(swing.dirY, -1.0F, 1.0F)));
		if (angle > 0.01F && swing.dirX * swing.dirX + swing.dirZ * swing.dirZ > 1.0E-8F) {
			GlStateManager.rotate(angle, swing.dirZ, 0.0F, -swing.dirX);
		}
		GlStateManager.rotate(180.0F, 0.0F, 0.0F, 1.0F);      // the model stands upright, y up
		GlStateManager.scale(size, size, size);
		float middle = ((ItemLanternBase) lantern.getItem()).getLanternType() == LanternType.PALE ? -0.5F : 0.5F;
		GlStateManager.translate(middle * PIXEL - 0.5F, -TOP * PIXEL - 0.51F, 0.5F * PIXEL - 0.5F);
		model.renderByItem(lantern, partialTicks);
		GlStateManager.popMatrix();
		GlStateManager.enableRescaleNormal();                 // as the player renderer expects them
		GlStateManager.disableCull();
	}

	private static float armor(EntityPlayer player) {
		if (!player.getItemStackFromSlot(EntityEquipmentSlot.CHEST).isEmpty()) return 1.0F;
		return player.getItemStackFromSlot(EntityEquipmentSlot.LEGS).isEmpty() ? 0.0F : 0.5F;
	}

	/**
	 * Finds the belt and the body's axes in the world from the current matrix, so whatever moves the
	 * body (animations, turning, riding) moves the lantern. False where there is no world to swing in:
	 * the inventory's player preview, shadow maps.
	 */
	private static boolean readWorld(AbstractClientPlayer player, float partialTicks) {
		if (cameraMatrix == null) {
			cameraMatrix = ObfuscationReflectionHelper.getPrivateValue(ActiveRenderInfo.class, null, "field_178812_b");
		}
		GlStateManager.getFloat(GL11.GL_MODELVIEW_MATRIX, BUFFER);
		FloatBuffer m = BUFFER, v = cameraMatrix;
		double tx = m.get(12) - v.get(12), ty = m.get(13) - v.get(13), tz = m.get(14) - v.get(14);
		RenderManager manager = Minecraft.getMinecraft().getRenderManager();
		double x = v.get(0) * tx + v.get(1) * ty + v.get(2) * tz + manager.viewerPosX;
		double y = v.get(4) * tx + v.get(5) * ty + v.get(6) * tz + manager.viewerPosY;
		double z = v.get(8) * tx + v.get(9) * ty + v.get(10) * tz + manager.viewerPosZ;
		double ex = player.lastTickPosX + (player.posX - player.lastTickPosX) * partialTicks;
		double ey = player.lastTickPosY + (player.posY - player.lastTickPosY) * partialTicks;
		double ez = player.lastTickPosZ + (player.posZ - player.lastTickPosZ) * partialTicks;
		double off = (x - ex) * (x - ex) + (y - ey) * (y - ey) + (z - ez) * (z - ez);
		if (!(off < 9.0D)) return false;
		ANCHOR[0] = x;
		ANCHOR[1] = y;
		ANCHOR[2] = z;
		for (int i = 0; i < 3; i++) {
			double cx = m.get(i * 4), cy = m.get(i * 4 + 1), cz = m.get(i * 4 + 2);
			double len = Math.sqrt(cx * cx + cy * cy + cz * cz);
			if (len < 0.05D || len > 8.0D) return false;
			AXES[i * 3] = (v.get(0) * cx + v.get(1) * cy + v.get(2) * cz) / len;
			AXES[i * 3 + 1] = (v.get(4) * cx + v.get(5) * cy + v.get(6) * cz) / len;
			AXES[i * 3 + 2] = (v.get(8) * cx + v.get(9) * cy + v.get(10) * cz) / len;
		}
		return true;
	}

	/** Minecraft's hips stay rigid while the legs walk, so each step shakes the belt a little. */
	private static void addSteps(float limbSwing, float limbAmount) {
		double k = WardlightsConfig.client.hipLanternStepSwing * Math.min(1.0F, limbAmount);
		if (k <= 0.0D) return;
		double phase = limbSwing * 0.6662D;
		double side = 0.07D * k * Math.cos(phase), back = 0.022D * k * Math.sin(phase), down = 0.015D * k * Math.cos(2.0D * phase);
		for (int i = 0; i < 3; i++) ANCHOR[i] += side * AXES[i] + down * AXES[3 + i] + back * AXES[6 + i];
	}

	@Override
	public boolean shouldCombineTextures() {
		return false;
	}
}
