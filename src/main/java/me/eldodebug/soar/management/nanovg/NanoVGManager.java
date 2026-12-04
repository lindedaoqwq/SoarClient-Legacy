package me.eldodebug.soar.management.nanovg;

import java.awt.Color;
import java.io.File;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

import org.lwjgl.nanovg.NVGColor;
import org.lwjgl.nanovg.NVGLUFramebuffer;
import org.lwjgl.nanovg.NVGPaint;
import org.lwjgl.nanovg.NanoVG;
import org.lwjgl.nanovg.NanoVGGL2;
import org.lwjgl.nanovg.NanoVGGL3;
import org.lwjgl.nanovg.NanoVGGLES3;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;

import me.eldodebug.soar.utils.GlUtils;
import me.eldodebug.soar.logger.SoarLogger;
import me.eldodebug.soar.management.nanovg.asset.AssetManager;
import me.eldodebug.soar.management.nanovg.font.Font;
import me.eldodebug.soar.management.nanovg.font.FontManager;
import me.eldodebug.soar.utils.ColorUtils;
import me.eldodebug.soar.utils.MathUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.util.ResourceLocation;

public class NanoVGManager {

	private Minecraft mc = Minecraft.getMinecraft();
	
	private HashMap<Integer, NVGColor> colorCache = new HashMap<Integer, NVGColor>();
	private HashMap<Long, NVGColor> alphaColorCache = new HashMap<Long, NVGColor>();

	// Shadow steps use a fixed black alpha ramp; no need to allocate a Color
	// for every step of every HUD panel every frame.
	private static final Color[] SHADOW_COLORS = new Color[16];

	static {
		for (int i = 0; i < SHADOW_COLORS.length; i++) {
			SHADOW_COLORS[i] = new Color(0, 0, 0, Math.min(255, i * 2 + 1));
		}
	}

	// NanoVG structs are native memory. Allocating/filling/freeing a fresh
	// NVGPaint for every rounded background and image each frame produces a
	// constant stream of native allocations (and leaks on paths that forget
	// free()). These are reusable scratch instances instead.
	private final NVGPaint scratchPaint = NVGPaint.create();
	private final float[] textBounds = new float[4];
	private final int[] imageSizeW = new int[1];
	private final int[] imageSizeH = new int[1];

	// Gradient angle is time based but identical for every shape in a frame.
	private float gradientCos;
	private float gradientSin;

	private static final Color TRANSPARENT = new Color(0, 0, 0, 0);
	private static final int TEXT_WIDTH_CACHE_SIZE = 2048;

	// Most callers measure the exact same String instance several times in a
	// row; avoid even building a cache key for that case.
	private String lastWidthText;
	private Font lastWidthFont;
	private float lastWidthSize;
	private float lastWidthValue;
	private final LinkedHashMap<String, Float> textWidthCache = new LinkedHashMap<String, Float>(256, 0.75F, true) {
		@Override
		protected boolean removeEldestEntry(Map.Entry<String, Float> eldest) {
			return size() > TEXT_WIDTH_CACHE_SIZE;
		}
	};

	private long nvg;
	private static int backend = 0;

	private static final int BACKEND_GL2 = 0;
	private static final int BACKEND_GL3 = 1;
	private static final int BACKEND_GLES3 = 2;

	private static long createContext(int flags) {
		if (GlUtils.isMobileGl()) {
			// GL2 backend uses fixed function client arrays, which corrupts
			// Minecraft's own client array draws under ANGLE/gl4es (SIGSEGV in
			// rx::CopyNativeVertexData). GL3 uses VBOs/vertex attributes and goes
			// through configGL, which is already patched to our function provider.
			// (GLES3 cannot be used here: org.lwjgl.opengles.GLES is missing.)
			try {
				long context = NanoVGGL3.nvgCreate(flags);
				if (context != 0) {
					backend = BACKEND_GL3;
					return context;
				}
			} catch (Throwable ignored) {
			}
		}
		backend = BACKEND_GL2;
		return NanoVGGL2.nvgCreate(flags);
	}

	public static NVGLUFramebuffer createFramebuffer(long context, int width, int height, int flags) {
		switch (backend) {
			case BACKEND_GLES3:
				return NanoVGGLES3.nvgluCreateFramebuffer(context, width, height, flags);
			case BACKEND_GL3:
				return NanoVGGL3.nvgluCreateFramebuffer(context, width, height, flags);
			default:
				return NanoVGGL2.nvgluCreateFramebuffer(context, width, height, flags);
		}
	}

	public static void bindFramebuffer(long context, NVGLUFramebuffer framebuffer) {
		switch (backend) {
			case BACKEND_GLES3:
				NanoVGGLES3.nvgluBindFramebuffer(context, framebuffer);
				break;
			case BACKEND_GL3:
				NanoVGGL3.nvgluBindFramebuffer(context, framebuffer);
				break;
			default:
				NanoVGGL2.nvgluBindFramebuffer(context, framebuffer);
				break;
		}
	}

	public static void deleteFramebuffer(long context, NVGLUFramebuffer framebuffer) {
		switch (backend) {
			case BACKEND_GLES3:
				NanoVGGLES3.nvgluDeleteFramebuffer(context, framebuffer);
				break;
			case BACKEND_GL3:
				NanoVGGL3.nvgluDeleteFramebuffer(context, framebuffer);
				break;
			default:
				NanoVGGL2.nvgluDeleteFramebuffer(context, framebuffer);
				break;
		}
	}

	public static int createImageFromHandle(long context, int texture, int width, int height, int flags) {
		switch (backend) {
			case BACKEND_GLES3:
				return NanoVGGLES3.nvglCreateImageFromHandle(context, texture, width, height, flags);
			case BACKEND_GL3:
				return NanoVGGL3.nvglCreateImageFromHandle(context, texture, width, height, flags);
			default:
				return NanoVGGL2.nvglCreateImageFromHandle(context, texture, width, height, flags);
		}
	}

	
	private FontManager fontManager;
	private AssetManager assetManager;
	
	public NanoVGManager() {
		
		nvg = createContext(NanoVGGL2.NVG_ANTIALIAS);
		
		if(nvg == 0) {
			SoarLogger.error("Failed to create NanoVG context");
			mc.shutdown();
		}
		
		fontManager = new FontManager();
		fontManager.init(nvg);
		
		assetManager = new AssetManager();
	}
	
    public void setupAndDraw(Runnable task, boolean scale) {

    	ScaledResolution sr = new ScaledResolution(mc);
    	
        GL11.glPushAttrib(GL11.GL_ALL_ATTRIB_BITS);
        float tick = (System.currentTimeMillis() % 3600L) / 570F;
        gradientCos = (float) gradientCos;
        gradientSin = (float) gradientSin;
        NanoVG.nvgBeginFrame(nvg, mc.displayWidth, mc.displayHeight, 1);
        
        if(scale) {
        	NanoVG.nvgScale(nvg, sr.getScaleFactor(), sr.getScaleFactor());
        }
        
        task.run();

        GL11.glDisable(GL11.GL_ALPHA_TEST);
        NanoVG.nvgEndFrame(nvg);
        GL11.glPopAttrib();

        // NanoVG's fixed function backend leaves shader/attribute state behind.
        // On iOS (ANGLE/gl4es) that corrupts Minecraft's own client array draws
        // (SIGSEGV inside rx::CopyNativeVertexData), so reset it explicitly.
        GL20.glUseProgram(0);
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, 0);
        GL15.glBindBuffer(GL15.GL_ELEMENT_ARRAY_BUFFER, 0);
        GL11.glDisableClientState(GL11.GL_VERTEX_ARRAY);
        GL11.glDisableClientState(GL11.GL_COLOR_ARRAY);
        GL11.glDisableClientState(GL11.GL_TEXTURE_COORD_ARRAY);
        GL11.glDisableClientState(GL11.GL_NORMAL_ARRAY);
    }
    
    public void setupAndDraw(Runnable task) {
    	setupAndDraw(task, true);
    }
    
    public void drawAlphaBar(float x, float y, float width, float height, float radius, Color color) {
    	
        NVGPaint bg = scratchPaint;

        NanoVG.nvgBeginPath(nvg);
        NanoVG.nvgRoundedRect(nvg, x, y, width, height, radius);
        NVGColor nvgColor = getColor(color);
        NVGColor nvgColor2 = getColor(TRANSPARENT);
        NanoVG.nvgFillPaint(nvg, NanoVG.nvgLinearGradient(nvg, x, y, x + width, y, nvgColor2, nvgColor, bg));
        NanoVG.nvgFill(nvg);
    }
    
    public void drawHSBBox(float x, float y, float width, float height, float radius, Color color) {
    	
        drawRoundedRect(x, y, width, height, radius, color);

        NVGPaint bg = scratchPaint;
        NanoVG.nvgBeginPath(nvg);
        NanoVG.nvgRoundedRect(nvg, x, y, width, height, radius);
        NVGColor nvgColor = getColor(Color.WHITE);
        NVGColor nvgColor2 = getColor(TRANSPARENT);
        NanoVG.nvgFillPaint(nvg, NanoVG.nvgLinearGradient(nvg, x + 8, y + 8, x + width, y, nvgColor, nvgColor2, bg));
        NanoVG.nvgFill(nvg);

        NVGPaint bg2 = scratchPaint;
        NanoVG.nvgBeginPath(nvg);
        NanoVG.nvgRoundedRect(nvg, x, y, width, height, radius);
        NVGColor nvgColor3 = getColor(TRANSPARENT);
        NVGColor nvgColor4 = getColor(Color.BLACK);
        
        NanoVG.nvgFillPaint(nvg, NanoVG.nvgLinearGradient(nvg, x + 8, y + 8, x, y + height, nvgColor3, nvgColor4, bg2));
        NanoVG.nvgFill(nvg);
    }
    
	public void drawRect(float x, float y, float width, float height, Color color) {
		
		NanoVG.nvgBeginPath(nvg);
		NanoVG.nvgRect(nvg, x, y, width, height);
		
		NVGColor nvgColor = getColor(color);
		
		NanoVG.nvgFillColor(nvg, nvgColor);
		NanoVG.nvgFill(nvg);
	}
	
	public void drawRoundedRect(float x, float y, float width, float height, float radius, Color color) {
		
		NanoVG.nvgBeginPath(nvg);
		NanoVG.nvgRoundedRect(nvg, x, y, width, height, radius);
		
		NVGColor nvgColor = getColor(color);
		
		NanoVG.nvgFillColor(nvg, nvgColor);
		NanoVG.nvgFill(nvg);
	}
	
	public void drawRoundedRectVarying(float x, float y, float width, float height, float topLeftRadius, float topRightRadius, float bottomLeftRadius, float bottomRightRadius, Color color) {
		
		NanoVG.nvgBeginPath(nvg);
		NanoVG.nvgRoundedRectVarying(nvg, x, y, width, height, topLeftRadius, topRightRadius, bottomRightRadius, bottomLeftRadius);
		
		NVGColor nvgColor = getColor(color);
		
		NanoVG.nvgFillColor(nvg, nvgColor);
		NanoVG.nvgFill(nvg);
	}
	
	public void drawGradientRect(float x, float y, float width, float height, Color color1, Color color2) {
		
		NVGPaint bg = scratchPaint;
		
		float max = Math.max(width, height);
		
		NanoVG.nvgBeginPath(nvg);
		NanoVG.nvgRect(nvg, x, y, width, height);
		
		NVGColor nvgColor1 = getColor(color1);
		NVGColor nvgColor2 = getColor(color2);
		
		NanoVG.nvgFillColor(nvg, nvgColor1);
		NanoVG.nvgFillColor(nvg, nvgColor2);
		
		NanoVG.nvgFillPaint(nvg, NanoVG.nvgLinearGradient(nvg, x + width / 2 - (max / 2) * gradientCos, y + height / 2 - (max / 2) * gradientSin, x + width / 2 + (max / 2) * gradientCos, y + height / 2 + (max + 2f) * gradientSin, nvgColor1, nvgColor2, bg));
		NanoVG.nvgFill(nvg);
	}
	
	public void drawGradientRoundedRect(float x, float y, float width, float height, float radius, Color color1, Color color2) {
		
		NVGPaint bg = scratchPaint;
		
		float max = Math.max(width, height);
		
		NanoVG.nvgBeginPath(nvg);
		NanoVG.nvgRoundedRect(nvg, x, y, width, height, radius);
		
		NVGColor nvgColor1 = getColor(color1);
		NVGColor nvgColor2 = getColor(color2);
		
		NanoVG.nvgFillColor(nvg, nvgColor1);
		NanoVG.nvgFillColor(nvg, nvgColor2);
		
		NanoVG.nvgFillPaint(nvg, NanoVG.nvgLinearGradient(nvg, x + width / 2 - (max / 2) * gradientCos, y + height / 2 - (max / 2) * gradientSin, x + width / 2 + (max / 2) * gradientCos, y + height / 2 + (max + 2f) * gradientSin, nvgColor1, nvgColor2, bg));
		NanoVG.nvgFill(nvg);
	}
	
	public void drawOutlineRoundedRect(float x, float y, float width, float height, float radius, float strokeWidth, Color color) {
		
		NVGColor nvgColor = getColor(color);
		
		NanoVG.nvgBeginPath(nvg);
		NanoVG.nvgRoundedRect(nvg, x, y, width, height, radius);
		NanoVG.nvgStrokeWidth(nvg, strokeWidth);
		NanoVG.nvgStrokeColor(nvg, nvgColor);
		NanoVG.nvgStroke(nvg);
	}
	
	public void drawGradientOutlineRoundedRect(float x, float y, float width, float height, float radius, float strokeWidth, Color color1, Color color2) {
		drawGradientOutlineRoundedRect(x, y, width, height, radius, strokeWidth, color1, color2, -1);
	}

	public void drawGradientOutlineRoundedRect(float x, float y, float width, float height, float radius, float strokeWidth, Color color1, Color color2, int alpha) {

		NVGPaint bg = scratchPaint;

		float max = Math.max(width, height);

		NanoVG.nvgBeginPath(nvg);
		NanoVG.nvgRoundedRect(nvg, x, y, width, height, radius);

		NVGColor nvgColor1 = alpha < 0 ? getColor(color1) : getColor(color1, alpha);
		NVGColor nvgColor2 = alpha < 0 ? getColor(color2) : getColor(color2, alpha);

		NanoVG.nvgStrokeWidth(nvg, strokeWidth);
		NanoVG.nvgStrokePaint(nvg, NanoVG.nvgLinearGradient(nvg, x + width / 2 - (max / 2) * gradientCos, y + height / 2 - (max / 2) * gradientSin, x + width / 2 + (max / 2) * gradientCos, y + height / 2 + (max + 2f) * gradientSin, nvgColor1, nvgColor2, bg));
		NanoVG.nvgStroke(nvg);
	}
	
	public void drawArrow(float x, float y, float size, float angle, Color color) {

	    save();
	    
	    NanoVG.nvgBeginPath(nvg);
	    
	    float offsetX = (float) (size * Math.cos(Math.toRadians(angle)));
	    float offsetY = (float) (size * Math.sin(Math.toRadians(angle)));
	    
	    float diffX = x + (offsetX / 2);
	    float diffY = y + (offsetY / 2);
	    
	    NanoVG.nvgTranslate(nvg, diffX, diffY);
	    NanoVG.nvgRotate(nvg, (float) Math.toRadians(angle));
	    
	    NanoVG.nvgMoveTo(nvg, -size, -size / 2);
	    NanoVG.nvgLineTo(nvg, 0, 0);
	    NanoVG.nvgLineTo(nvg, -size, size / 2);
	    
	    NanoVG.nvgStrokeWidth(nvg, 0.8F);
	    NanoVG.nvgStrokeColor(nvg, getColor(color));
	    NanoVG.nvgStroke(nvg);
	    
	    restore();
	}

	
	public void drawShadow(float x, float y, float width, float height, float radius, int strength) {

		int index = 0;

		for(float f = strength; f > 0; f--) {
			Color color = SHADOW_COLORS[Math.min(index, SHADOW_COLORS.length - 1)];
			drawOutlineRoundedRect(x - (f / 2), y - (f / 2), width + f, height + f, radius + 2, f, color);

			index++;
		}
	}

	public void drawShadow(float x, float y, float width, float height, float radius) {
		drawShadow(x, y, width, height, radius, 7);
	}

	public void drawGradientShadow(float x, float y, float width, float height, float radius, Color color1, Color color2) {

		int alpha = 1;

		for(float f = 10; f > 0; f--) {
			drawGradientOutlineRoundedRect(x - (f / 2), y - (f / 2), width + f, height + f, radius + 2, f, color1, color2, alpha);

			alpha += 3;
		}
	}
	
	public void drawCircle(float x, float y, float radius, Color color) {
		
		NanoVG.nvgBeginPath(nvg);
		NanoVG.nvgCircle(nvg, x, y, radius);
		
		NVGColor nvgColor = getColor(color);
		
		NanoVG.nvgFillColor(nvg, nvgColor);
		NanoVG.nvgFill(nvg);
	}
	
	public void drawArc(float x, float y, float radius, float startAngle, float endAngle, float strokeWidth, Color color) {
		
		NVGColor nvgColor = getColor(color);
		
		NanoVG.nvgBeginPath(nvg);
		NanoVG.nvgArc(nvg, x, y, radius, (float) Math.toRadians(startAngle), (float) Math.toRadians(endAngle), NanoVG.NVG_CW);
		NanoVG.nvgStrokeWidth(nvg, strokeWidth);
		NanoVG.nvgStrokeColor(nvg, nvgColor);
		NanoVG.nvgStroke(nvg);
	}
	
	public void drawGradientCircle(float x, float y, float radius, Color color1, Color color2) {
		
		NVGPaint bg = scratchPaint;
		
		NanoVG.nvgBeginPath(nvg);
		NanoVG.nvgCircle(nvg, x, y, radius);
		
		NVGColor nvgColor1 = getColor(color1);
		NVGColor nvgColor2 = getColor(color2);
		
		NanoVG.nvgFillColor(nvg, nvgColor1);
		NanoVG.nvgFillColor(nvg, nvgColor2);
		
		NanoVG.nvgFillPaint(nvg, NanoVG.nvgLinearGradient(nvg, x, y, radius, radius, nvgColor1, nvgColor2, bg));
		NanoVG.nvgFill(nvg);
	}
	
	public void drawText(String text, float x, float y, Color color, float size, Font font) {

		y+=size / 2;
		
		NanoVG.nvgBeginPath(nvg);
		NanoVG.nvgFontSize(nvg, size);
		NanoVG.nvgFontFace(nvg, font.getName());
		NanoVG.nvgTextAlign(nvg, NanoVG.NVG_ALIGN_LEFT | NanoVG.NVG_ALIGN_MIDDLE);
		
		NVGColor nvgColor = getColor(color);
		
		NanoVG.nvgFillColor(nvg, nvgColor);
		NanoVG.nvgText(nvg, x, y, text);
	}
	
	public void drawCenteredText(String text, float x, float y, Color color, float size, Font font) {
		
		int textWidth = (int) getTextWidth(text, size, font);
		
		drawText(text, x - (textWidth >> 1), y, color, size, font);
	}
	
	public float getTextWidth(String text, float size, Font font) {

		if (text == null) {
			return 0;
		}

		if (text == lastWidthText && font == lastWidthFont && size == lastWidthSize) {
			return lastWidthValue;
		}

		// The same HUD strings are measured several times per frame (layout,
		// centering, clipping). Cache the measured width; size and font are
		// part of the key. Very long strings (chat/tooltips) are not cached.
		String key = null;

		if (text.length() <= 256) {
			key = font.getName() + '\0' + size + '\0' + text;
			Float cached = textWidthCache.get(key);

			if (cached != null) {
				lastWidthText = text;
				lastWidthFont = font;
				lastWidthSize = size;
				lastWidthValue = cached.floatValue();
				return lastWidthValue;
			}
		}

		NanoVG.nvgFontSize(nvg, size);
		NanoVG.nvgFontFace(nvg, font.getName());
		NanoVG.nvgTextBounds(nvg, 0, 0, text, textBounds);
		NanoVG.nvgTextAlign(nvg, NanoVG.NVG_ALIGN_LEFT | NanoVG.NVG_ALIGN_MIDDLE);

		float width = textBounds[2] - textBounds[0];

		if (key != null) {
			textWidthCache.put(key, Float.valueOf(width));
		}

		lastWidthText = text;
		lastWidthFont = font;
		lastWidthSize = size;
		lastWidthValue = width;

		return width;
	}
	
	public float getTextHeight(String text, float size, Font font) {

	    NanoVG.nvgFontSize(nvg, size);
	    NanoVG.nvgFontFace(nvg, font.getName());
	    NanoVG.nvgTextBounds(nvg, 0, 0, text, textBounds);

	    return textBounds[3] - textBounds[1];
	}
	
	public void scale(float x, float y, float scale) {
		NanoVG.nvgTranslate(nvg, x, y);
		NanoVG.nvgScale(nvg, scale, scale);
		NanoVG.nvgTranslate(nvg, -x, -y);
	}
	
	public void scale(float x, float y, float width, float height, float scale) {
		NanoVG.nvgTranslate(nvg, (x + (x + width)) / 2, (y + (y + height)) / 2);
		NanoVG.nvgScale(nvg, scale, scale);
		NanoVG.nvgTranslate(nvg, -(x + (x + width)) / 2, -(y + (y + height)) / 2);
	}
	
	public void rotate(float x, float y, float width, float height, float angle) {
		NanoVG.nvgTranslate(nvg, (x + (x + width)) / 2, (y + (y + height)) / 2);
		NanoVG.nvgRotate(nvg, angle);
		NanoVG.nvgTranslate(nvg, -(x + (x + width)) / 2, -(y + (y + height)) / 2);
	}
	
	public void translate(float x, float y) {
		NanoVG.nvgTranslate(nvg, x, y);
	}
	
	public void setAlpha(float alpha) {
		NanoVG.nvgGlobalAlpha(nvg, alpha);
	}
	
	public void scissor(float x, float y, float width, float height) {
		NanoVG.nvgScissor(nvg, x, y, width, height);
	}
	
	public void drawSvg(ResourceLocation location, float x, float y, float width, float height, Color color) {
		
        if (assetManager.loadSvg(nvg, location, width, height)) {
        	
            NVGPaint imagePaint = scratchPaint;
            
            int image = assetManager.getSvg(location, width, height);
            
            NanoVG.nvgBeginPath(nvg);
            NanoVG.nvgImagePattern(nvg, x, y, width, height, 0, image, 1, imagePaint);
            
            imagePaint.innerColor(getColor(color));
            imagePaint.outerColor(getColor(color));
            
            NanoVG.nvgRect(nvg, x, y, width, height);
            NanoVG.nvgFillPaint(nvg, imagePaint);
            NanoVG.nvgFill(nvg);            


        }
	}
	
	public void drawImage(ResourceLocation location, float x, float y, float width, float height) {
		
		if(assetManager.loadImage(nvg, location)) {
			
			NVGPaint imagePaint = scratchPaint;
			
			int image = assetManager.getImage(location);
			
			NanoVG.nvgBeginPath(nvg);
			NanoVG.nvgImagePattern(nvg, x, y, width, height, 0, image, 1, imagePaint);
			
			NanoVG.nvgRect(nvg, x, y, width, height);
			NanoVG.nvgFillPaint(nvg, imagePaint);
			NanoVG.nvgFill(nvg);
			
			imagePaint.free();
		}
	}
	
	public void drawImage(File file, float x, float y, float width, float height) {
		
		if(assetManager.loadImage(nvg, file)) {
			
			NVGPaint imagePaint = scratchPaint;
			
			int image = assetManager.getImage(file);
			
			NanoVG.nvgBeginPath(nvg);
			NanoVG.nvgImagePattern(nvg, x, y, width, height, 0, image, 1, imagePaint);
			
			NanoVG.nvgRect(nvg, x, y, width, height);
			NanoVG.nvgFillPaint(nvg, imagePaint);
			NanoVG.nvgFill(nvg);
			
			imagePaint.free();
		}
	}

	public void drawImage(int texture, float x, float y, float width, float height, float alpha) {
		
		if(assetManager.loadImage(nvg, texture, width, height)) {
			
			int image = assetManager.getImage(texture);
			
			NanoVG.nvgImageSize(nvg, image, imageSizeW, imageSizeH);
	        NVGPaint p = scratchPaint;
	        
	        NanoVG.nvgImagePattern(nvg, x, y, width, height, 0, image, alpha, p);
	        NanoVG.nvgBeginPath(nvg);
	        NanoVG.nvgRect(nvg, x, y, width, height);
	        NanoVG.nvgFillPaint(nvg, p);
	        NanoVG.nvgFill(nvg);
	        NanoVG.nvgClosePath(nvg);
	        

		}
	}
	
	public void drawImage(int texture, float x, float y, float width, float height) {
		drawImage(texture, x, y, width, height, 1.0F);
	}
	
	public void drawRoundedImage(int texture, float x, float y, float width, float height, float radius, float alpha) {
		
		if(assetManager.loadImage(nvg, texture, width, height)) {
			
			int image = assetManager.getImage(texture);
			
			NanoVG.nvgImageSize(nvg, image, imageSizeW, imageSizeH);
	        NVGPaint p = scratchPaint;
	        
	        NanoVG.nvgImagePattern(nvg, x, y, width, height, 0, image, alpha, p);
	        NanoVG.nvgBeginPath(nvg);
	        NanoVG.nvgRoundedRect(nvg, x, y, width, height, radius);
	        NanoVG.nvgFillPaint(nvg, p);
	        NanoVG.nvgFill(nvg);
	        NanoVG.nvgClosePath(nvg);
	        

		}
	}
	
	public void drawRoundedImage(int texture, float x, float y, float width, float height, float radius) {
		drawRoundedImage(texture, x, y, width, height, radius, 1.0F);
	}
	
	public void drawPlayerHead(ResourceLocation location, float x, float y, float width, float height, float radius, float alpha) {
		
		if(location == null || mc.getTextureManager().getTexture(location) == null) {
			return;
		}
		
		int texture = mc.getTextureManager().getTexture(location).getGlTextureId();
		
		if(assetManager.loadImage(nvg, texture, width, height)) {
			
			int image = assetManager.getImage(texture);
			
			NanoVG.nvgImageSize(nvg, image, imageSizeW, imageSizeH);
	        NVGPaint p = scratchPaint;
	        
	        float sizeMultiplier = 8;
	        
	        NanoVG.nvgImagePattern(nvg, x - width / 4 * sizeMultiplier / 2, y - height / 4 * sizeMultiplier / 2, width * sizeMultiplier, height * sizeMultiplier, 0, image, alpha, p);
	        NanoVG.nvgBeginPath(nvg);
	        NanoVG.nvgRoundedRect(nvg, x, y, width, height, radius);
	        NanoVG.nvgFillPaint(nvg, p);
	        NanoVG.nvgFill(nvg);
	        NanoVG.nvgClosePath(nvg);
	        
	        NanoVG.nvgImagePattern(nvg, x - width * 3.25F * sizeMultiplier / 2, y - height / 4 * sizeMultiplier / 2, width * sizeMultiplier, height * sizeMultiplier, 0, image, alpha, p);
	        NanoVG.nvgBeginPath(nvg);
	        NanoVG.nvgRoundedRect(nvg, x, y, width, height, radius);
	        NanoVG.nvgFillPaint(nvg, p);
	        NanoVG.nvgFill(nvg);
	        NanoVG.nvgClosePath(nvg);
	        

		}
	}
	
	public void drawPlayerHead(ResourceLocation location, float x, float y, float width, float height, float radius) {
		drawPlayerHead(location, x, y, width, height, radius, 1.0F);
	}
	
	public void drawRoundedImage(ResourceLocation location, float x, float y, float width, float height, float radius, float alpha) {
		
		if(assetManager.loadImage(nvg, location)) {
			
			NVGPaint imagePaint = scratchPaint;
			
			int image = assetManager.getImage(location);
			
			NanoVG.nvgBeginPath(nvg);
			NanoVG.nvgImagePattern(nvg, x, y, width, height, 0, image, alpha, imagePaint);
			
			NanoVG.nvgRoundedRect(nvg, x, y, width, height, radius);
			NanoVG.nvgFillPaint(nvg, imagePaint);
			NanoVG.nvgFill(nvg);
			
			imagePaint.free();
		}
	}
	
	public void drawRoundedImage(ResourceLocation location, float x, float y, float width, float height, float radius) {
		drawRoundedImage(location, x, y, width, height, radius, 1.0F);
	}
	
	public void drawRoundedImage(File file, float x, float y, float width, float height, float radius, float alpha) {
		
		if(assetManager.loadImage(nvg, file)) {
			
			NVGPaint imagePaint = scratchPaint;
			
			int image = assetManager.getImage(file);
			
			NanoVG.nvgBeginPath(nvg);
			NanoVG.nvgImagePattern(nvg, x, y, width, height, 0, image, alpha, imagePaint);
			
			NanoVG.nvgRoundedRect(nvg, x, y, width, height, radius);
			NanoVG.nvgFillPaint(nvg, imagePaint);
			NanoVG.nvgFill(nvg);
			
			imagePaint.free();
		}
	}
	
	public void drawRoundedImage(File file, float x, float y, float width, float height, float radius) {
		drawRoundedImage(file, x, y, width, height, radius, 1.0F);
	}
	
	public void loadImage(File file) {
		assetManager.loadImage(nvg, file);
	}
	
	public void loadImage(ResourceLocation location) {
		assetManager.loadImage(nvg, location);
	}
	
	public AssetManager getAssetManager() {
		return assetManager;
	}

	public void save() {
		NanoVG.nvgSave(nvg);
	}
	
	public void restore() {
		NanoVG.nvgRestore(nvg);
	}
	
	public NVGColor getColor(Color color) {

		if(color == null) {
			color = Color.RED;
		}

		int rgb = color.getRGB();
		NVGColor nvgColor = colorCache.get(rgb);

		if (nvgColor == null) {
			nvgColor = NVGColor.create();
			NanoVG.nvgRGBA((byte) color.getRed(), (byte) color.getGreen(), (byte) color.getBlue(), (byte) color.getAlpha(), nvgColor);
			colorCache.put(rgb, nvgColor);
		}

		return nvgColor;
	}

	private NVGColor getColor(Color color, int alpha) {

		if(color == null) {
			color = Color.RED;
		}

		long key = ((long) (color.getRGB() & 0xFFFFFF) << 8) | (alpha & 0xFF);
		NVGColor nvgColor = alphaColorCache.get(key);

		if (nvgColor == null) {
			nvgColor = NVGColor.create();
			NanoVG.nvgRGBA((byte) color.getRed(), (byte) color.getGreen(), (byte) color.getBlue(), (byte) alpha, nvgColor);
			alphaColorCache.put(key, nvgColor);
		}

		return nvgColor;
	}
	
	public String getLimitText(String inputText, float fontSize, Font font, float width) {
		
		String text = inputText;
		boolean isInRange = false;
		boolean isRemoved = false;
		
		while(!isInRange) {
			
			if(getTextWidth(text, fontSize, font) > width) {
				text = text.substring(0, text.length() - 1);
				isRemoved = true;
			} else {
				isInRange = true;
			}
		}
		
		return text + (isRemoved ? "..." : "");
	}
	
	public void clearTextWidthCache() {
		textWidthCache.clear();
	}

	public long getContext() {
		return nvg;
	}
}
