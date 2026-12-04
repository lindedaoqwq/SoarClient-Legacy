package me.eldodebug.soar.management.mods.impl;

import java.awt.Color;

import org.lwjgl.opengl.GL11;

import me.eldodebug.soar.Soar;
import me.eldodebug.soar.management.color.AccentColor;
import me.eldodebug.soar.management.event.EventTarget;
import me.eldodebug.soar.management.event.impl.EventRender3D;
import me.eldodebug.soar.management.language.TranslateText;
import me.eldodebug.soar.management.mods.Mod;
import me.eldodebug.soar.management.mods.ModCategory;
import me.eldodebug.soar.management.mods.settings.impl.NumberSetting;
import me.eldodebug.soar.utils.ColorUtils;
import net.minecraft.entity.player.EntityPlayer;

public class ReachCirclesMod extends Mod {

	private static final int CIRCLE_SEGMENTS = 64;
	private static final double[] COS_TABLE = new double[CIRCLE_SEGMENTS + 1];
	private static final double[] SIN_TABLE = new double[CIRCLE_SEGMENTS + 1];

	static {
		for (int i = 0; i <= CIRCLE_SEGMENTS; i++) {
			double angle = Math.PI * 2.0D * i / CIRCLE_SEGMENTS;
			COS_TABLE[i] = Math.cos(angle);
			SIN_TABLE[i] = Math.sin(angle);
		}
	}

	private NumberSetting lineWidthSetting = new NumberSetting(TranslateText.LINE_WIDTH, this, 2, 1, 5, true);
	
	public ReachCirclesMod() {
		super(TranslateText.REACH_CIRCLES, TranslateText.REACH_CIRCLES_DESCRIPTION, ModCategory.PLAYER);
	}
	
	@EventTarget
	public void onRender3D(EventRender3D event) {

		// The old loop scanned every loaded entity and ran a ray-cast
		// visibility test for each player every frame. Use the world's player
		// list directly and skip players outside the reach area.
		if (mc.theWorld == null || mc.thePlayer == null) {
			return;
		}

        GL11.glPushMatrix();
        GL11.glDisable(3553);
        GL11.glEnable(3042);
        GL11.glBlendFunc(770, 771);
        GL11.glDisable(2929);
        GL11.glEnable(2848);
        GL11.glDepthMask(false);
        for (EntityPlayer entity : mc.theWorld.playerEntities) {

            if (entity == mc.thePlayer || entity.isInvisible() || entity.isSneaking()) {
                continue;
            }

            // Reach circles only make sense for nearby players; this also
            // avoids the expensive canEntityBeSeen ray trace for far ones.
            if (entity.getDistanceSqToEntity(mc.thePlayer) > 64.0D) {
                continue;
            }

            if (!entity.canEntityBeSeen(mc.thePlayer)) {
                continue;
            }

            double posX = entity.lastTickPosX + (entity.posX - entity.lastTickPosX) * (double) event.getPartialTicks() - mc.getRenderManager().viewerPosX;
            double posY = entity.lastTickPosY + (entity.posY - entity.lastTickPosY) * (double) event.getPartialTicks() - mc.getRenderManager().viewerPosY;
            double posZ = entity.lastTickPosZ + (entity.posZ - entity.lastTickPosZ) * (double) event.getPartialTicks() - mc.getRenderManager().viewerPosZ;

            this.circle(posX, posY, posZ, mc.playerController.isInCreativeMode() ? 4.7D : 3.4D);
        }

        GL11.glDepthMask(true);
        GL11.glDisable(2848);
        GL11.glEnable(2929);
        GL11.glDisable(3042);
        GL11.glEnable(3553);
        GL11.glPopMatrix();
	}
	
    private void circle(double x, double y, double z, double rad) {
    	
    	AccentColor currentColor = Soar.getInstance().getColorManager().getCurrentColor();
    	
        GL11.glPushMatrix();
        Color color = ColorUtils.applyAlpha(currentColor.getInterpolateColor(), 120);
        
        GL11.glLineWidth(lineWidthSetting.getValueFloat());
        ColorUtils.setColor(color.getRGB());
        GL11.glBegin(1);

        for (int i = 0; i <= CIRCLE_SEGMENTS; ++i) {
            GL11.glVertex3d(x + rad * COS_TABLE[i], y, z + rad * SIN_TABLE[i]);
        }

        GL11.glEnd();
        GL11.glPopMatrix();
    }
}
