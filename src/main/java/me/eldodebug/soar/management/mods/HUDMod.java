package me.eldodebug.soar.management.mods;

import java.awt.Color;
import java.io.File;

import me.eldodebug.soar.Soar;
import me.eldodebug.soar.gui.GuiEditHUD;
import me.eldodebug.soar.management.color.AccentColor;
import me.eldodebug.soar.management.color.ColorManager;
import me.eldodebug.soar.management.language.TranslateText;
import me.eldodebug.soar.management.mods.impl.GlobalSettingsMod;
import me.eldodebug.soar.management.mods.settings.impl.ComboSetting;
import me.eldodebug.soar.management.mods.settings.impl.combo.Option;
import me.eldodebug.soar.management.nanovg.NanoVGManager;
import me.eldodebug.soar.management.nanovg.font.Font;
import me.eldodebug.soar.utils.ColorUtils;
import net.minecraft.util.ResourceLocation;

public class HUDMod extends Mod {

	private int x, y, draggingX, draggingY, width, height;
	private float scale;
	private boolean dragging, draggable;

	// Theme lookup used to run 11 TranslateText comparisons for every HUD
	// background, every frame. The option only changes in the GUI, so cache
	// the resolved flags until the selected option instance changes.
	private Option cachedThemeOption;
	private int themeFlags;
	private int lastWhiteAlpha = -1;
	private Color lastWhiteColor;

	private static final int THEME_NORMAL = 1;
	private static final int THEME_VANILLA = 1 << 1;
	private static final int THEME_GLOW = 1 << 2;
	private static final int THEME_VANILLA_GLOW = 1 << 3;
	private static final int THEME_OUTLINE = 1 << 4;
	private static final int THEME_OUTLINE_GLOW = 1 << 5;
	private static final int THEME_SHADOW = 1 << 6;
	private static final int THEME_DARK = 1 << 7;
	private static final int THEME_LIGHT = 1 << 8;

	private int getThemeFlags() {

		Option option = GlobalSettingsMod.getInstance().getModThemeSetting().getOption();

		if (option == cachedThemeOption) {
			return themeFlags;
		}

		cachedThemeOption = option;
		TranslateText theme = option.getTranslate();
		int flags = 0;

		if (theme == TranslateText.NORMAL) flags |= THEME_NORMAL;
		if (theme == TranslateText.VANILLA) flags |= THEME_VANILLA;
		if (theme == TranslateText.GLOW) flags |= THEME_GLOW;
		if (theme == TranslateText.VANILLA_GLOW) flags |= THEME_VANILLA_GLOW;
		if (theme == TranslateText.OUTLINE) flags |= THEME_OUTLINE;
		if (theme == TranslateText.OUTLINE_GLOW) flags |= THEME_OUTLINE_GLOW;
		if (theme == TranslateText.SHADOW) flags |= THEME_SHADOW;
		if (theme == TranslateText.DARK) flags |= THEME_DARK;
		if (theme == TranslateText.LIGHT) flags |= THEME_LIGHT;

		themeFlags = flags;
		return flags;
	}
	
	public HUDMod(TranslateText nameTranslate, TranslateText descriptionText) {
		super(nameTranslate, descriptionText, ModCategory.HUD);
		
		this.x = 100;
		this.y = 100;
		this.width = 100;
		this.height = 100;
		this.scale = 1.0F;
		this.draggable = true;
	}
	
	public void save() {
		
		Soar instance = Soar.getInstance();
		NanoVGManager nvg = instance.getNanoVGManager();
		
		nvg.save();
	}
	
	public void restore() {
		
		Soar instance = Soar.getInstance();
		NanoVGManager nvg = instance.getNanoVGManager();
		
		nvg.restore();
	}
	
	public void scissor(float addX, float addY, float width, float height) {
		
		Soar instance = Soar.getInstance();
		NanoVGManager nvg = instance.getNanoVGManager();
		
		nvg.scissor(x + (addX * scale), y + (addY * scale), width * scale, height * scale);
	}
	
	public void drawPlayerHead(ResourceLocation location, float addX, float addY, float width, float height, float radius) {
		
		Soar instance = Soar.getInstance();
		NanoVGManager nvg = instance.getNanoVGManager();
		
		nvg.drawPlayerHead(location, x + (addX * scale), y + (addY * scale), width * scale, height * scale, radius * scale);
	}
	
	public void drawRoundedImage(int texture, float addX, float addY, float width, float height, float radius) {
		
		Soar instance = Soar.getInstance();
		NanoVGManager nvg = instance.getNanoVGManager();
		
		nvg.drawRoundedImage(texture, x + (addX * scale), y + (addY * scale), width * scale, height * scale, radius * scale);
	}
	
	public void drawRoundedImage(File file, float addX, float addY, float width, float height, float radius, float alpha) {
		
		Soar instance = Soar.getInstance();
		NanoVGManager nvg = instance.getNanoVGManager();
		
		nvg.drawRoundedImage(file, x + (addX * scale), y + (addY * scale), width * scale, height * scale, radius * scale, alpha);
	}
	
	public void drawRoundedImage(File file, float addX, float addY, float width, float height, float radius) {
		drawRoundedImage(file, addX, addY, width, height, radius, 1.0F);
	}
	
	public void drawRoundedImage(ResourceLocation location, float addX, float addY, float width, float height, float radius) {
		
		Soar instance = Soar.getInstance();
		NanoVGManager nvg = instance.getNanoVGManager();
		
		nvg.drawRoundedImage(location, x + (addX * scale), y + (addY * scale), width * scale, height * scale, radius * scale);
	}
	
	public void drawArc(float addX, float addY, float radius, float startAngle, float endAngle, float strokeWidth, Color color) {
		
		Soar instance = Soar.getInstance();
		NanoVGManager nvg = instance.getNanoVGManager();
		
		nvg.drawArc(x + (addX * scale), y + (addY * scale), radius * scale, startAngle, endAngle, strokeWidth * scale, color);
	}
	
	public void drawArc(float addX, float addY, float radius, float startAngle, float endAngle, float strokeWidth) {
		drawArc(addX, addY, radius, startAngle, endAngle, strokeWidth, this.getFontColor());
	}
	
	public void drawShadow(float addX, float addY, float width, float height, float radius) {
		
		Soar instance = Soar.getInstance();
		NanoVGManager nvg = instance.getNanoVGManager();
		
		nvg.drawShadow(x + (addX * scale), y + (addY * scale), width * scale, height * scale, radius * scale);
	}
	
	public void drawRect(float addX, float addY, float width, float height, Color color) {
		
		Soar instance = Soar.getInstance();
		NanoVGManager nvg = instance.getNanoVGManager();
		
		nvg.drawRect(x + (addX * scale), y + (addY * scale), width * scale, height * scale, color);
	}
	
	public void drawRect(float addX, float addY, float width, float height) {
		drawRect(addX, addY, width, height, this.getFontColor());
	}
	
	public void drawRoundedRect(float addX, float addY, float width, float height, float radius, Color color) {
		
		Soar instance = Soar.getInstance();
		NanoVGManager nvg = instance.getNanoVGManager();
		
		if(width < 0) {
			return;
		}
		
		if(height < 0) {
			return;
		}
		
		nvg.drawRoundedRect(x + (addX * scale), y + (addY * scale), width * scale, height * scale, radius * scale, color);
	}
	
	public void drawRoundedRect(float addX, float addY, float width, float height, float radius) {
		drawRoundedRect(addX, addY, width, height, radius, this.getFontColor());
	}
	
	public void drawBackground(float addX, float addY, float width, float height, float radius) {
		
		Soar instance = Soar.getInstance();
		NanoVGManager nvg = instance.getNanoVGManager();
		ColorManager colorManager = instance.getColorManager();
		AccentColor currentColor = colorManager.getCurrentColor();
		int themeFlags = getThemeFlags();

		boolean isNormal = (themeFlags & THEME_NORMAL) != 0;
		boolean isVanilla = (themeFlags & THEME_VANILLA) != 0;
		boolean isGlow = (themeFlags & THEME_GLOW) != 0;
		boolean isVanillaGlow = (themeFlags & THEME_VANILLA_GLOW) != 0;
		boolean isOutline = (themeFlags & THEME_OUTLINE) != 0;
		boolean isOutlineGlow = (themeFlags & THEME_OUTLINE_GLOW) != 0;
		boolean isShadow = (themeFlags & THEME_SHADOW) != 0;
		boolean isDark = (themeFlags & THEME_DARK) != 0;
		boolean isLight = (themeFlags & THEME_LIGHT) != 0;
		
		float lastWidth = width * scale;
		float lastHeight = height * scale;
		float x = this.x + (addX * scale);
		float y = this.y + (addY * scale);
		
		if(isNormal || isVanilla || isShadow || isDark || isLight) {
			nvg.drawShadow(x, y, lastWidth, lastHeight, radius);
		}else if(isGlow || isVanillaGlow) {
			nvg.drawGradientShadow(x, y, lastWidth, lastHeight, radius, currentColor.getColor1(), currentColor.getColor2());
		}else if(isOutline || isOutlineGlow) {
			if(isOutline) {
				nvg.drawShadow(x - 2, y - 2, lastWidth + 4, lastHeight + 4, radius + 2);
			}else if(isOutlineGlow) {
				nvg.drawGradientShadow(x - 2, y - 2, lastWidth + 4, lastHeight + 4, radius + 2, currentColor.getColor1(), currentColor.getColor2());
			}
		}

		if(isOutline || isOutlineGlow) {
			nvg.drawGradientOutlineRoundedRect(x - 1, y - 1, lastWidth + 2, lastHeight + 2, radius + 1, 1.5F, currentColor.getColor1(), currentColor.getColor2());
		}
		
		if(isVanilla || isVanillaGlow || isOutline || isOutlineGlow) {
			nvg.drawRoundedRect(x, y, lastWidth, lastHeight, radius, new Color(0, 0, 0, 100));
		}else if(isNormal || isGlow) {
			nvg.drawGradientRoundedRect(x, y, lastWidth, lastHeight, radius, ColorUtils.applyAlpha(currentColor.getColor1(), 220), ColorUtils.applyAlpha(currentColor.getColor2(), 220));
		} else if(isLight) {
			nvg.drawRoundedRect(x, y, lastWidth, lastHeight, radius, new Color(240, 240, 240, 220));
		} else if(isDark) {
			nvg.drawRoundedRect(x, y, lastWidth, lastHeight, radius, new Color(20, 20, 20, 220));
		}
	}
	
	public void drawBackground(float width, float height) {
		drawBackground(0, 0, width, height, 6 * scale);
	}
	
	public void drawBackground(float addX, float addY, float width, float height) {
		drawBackground(addX, addY, width, height, 6 * scale);
	}
	
	public void drawBackground(float width, float height, float radius) {
		drawBackground(0, 0, width, height, radius);
	}
	
	public void drawText(String text, float addX, float addY, float size, Font font, Color color) {
		
		NanoVGManager nvg = Soar.getInstance().getNanoVGManager();
		float lastSize = size * scale;
		
		nvg.drawText(text, x + (addX * scale), y + (addY * scale), color, lastSize, font);
	}
	
	public void scale(float addX, float addY, float width, float height, float nvgScale) {
		
		NanoVGManager nvg = Soar.getInstance().getNanoVGManager();
		
		nvg.scale(x + (addX * scale), y + (addY * scale), width * scale, height * scale, nvgScale);
	}
	
	public void drawText(String text, float addX, float addY, float size, Font font) {
		drawText(text, addX, addY, size, font, getFontColor());
	}
	
	public void drawCenteredText(String text, float addX, float addY, float size, Font font, Color color) {
		
		NanoVGManager nvg = Soar.getInstance().getNanoVGManager();
		float lastSize = size * scale;
		
		nvg.drawCenteredText(text, x + (addX * scale), y + (addY * scale), color, lastSize, font);
	}
	
	public void drawCenteredText(String text, float addX, float addY, float size, Font font) {
		drawCenteredText(text, addX, addY, size, font, getFontColor());
	}
	
	public float getTextWidth(String text, float size, Font font) {
		
		NanoVGManager nvg = Soar.getInstance().getNanoVGManager();
		
		return nvg.getTextWidth(text, size, font);
	}
	
	public Color getFontColor(int alpha) {

		int themeFlags = getThemeFlags();

		if ((themeFlags & (THEME_DARK | THEME_LIGHT)) != 0) {
			Color color = Soar.getInstance().getColorManager().getCurrentColor().getInterpolateColor();
			return new Color(color.getRed(), color.getGreen(), color.getBlue(), alpha);
		}

		// Plain white is by far the most common HUD text color; avoid creating
		// a new Color object for every text label every frame.
		if (lastWhiteAlpha != alpha) {
			lastWhiteAlpha = alpha;
			lastWhiteColor = new Color(255, 255, 255, alpha);
		}

		return lastWhiteColor;
	}
	
	public Color getFontColor() {
		return getFontColor(255);
	}
	
	public boolean isEditing() {
		return mc.currentScreen instanceof GuiEditHUD;
	}
	
	public int getX() {
		return x;
	}
	
	public void setX(int x) {
		this.x = x;
	}

	public int getY() {
		return y;
	}

	public void setY(int y) {
		this.y = y;
	}

	public int getDraggingX() {
		return draggingX;
	}

	public void setDraggingX(int draggingX) {
		this.draggingX = draggingX;
	}

	public int getDraggingY() {
		return draggingY;
	}

	public void setDraggingY(int draggingY) {
		this.draggingY = draggingY;
	}

	public int getWidth() {
		return (int) (width * scale);
	}

	public void setWidth(int width) {
		this.width = width;
	}

	public int getHeight() {
		return (int) (height * scale);
	}

	public void setHeight(int height) {
		this.height = height;
	}

	public boolean isDragging() {
		return dragging;
	}

	public void setDragging(boolean dragging) {
		this.dragging = dragging;
	}

	public float getScale() {
		return scale;
	}

	public void setScale(float scale) {
		
		if(scale > 5.0 || scale < 0.2) {
			
			if(scale > 5.0) {
				this.scale = 5.0F;
			}
			
			if(scale < 0.2) {
				this.scale = 0.2F;
			}
			
			return;
		}
		
		this.scale = scale;
	}

	public boolean isDraggable() {
		return draggable;
	}

	public void setDraggable(boolean draggable) {
		this.draggable = draggable;
	}
}
