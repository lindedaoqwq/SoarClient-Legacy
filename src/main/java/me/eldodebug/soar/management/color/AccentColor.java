package me.eldodebug.soar.management.color;

import java.awt.Color;
import java.util.HashMap;
import java.util.Map;

import me.eldodebug.soar.utils.ColorUtils;
import me.eldodebug.soar.utils.animation.simple.SimpleAnimation;

public class AccentColor {

	// Interpolated accent colors are time based with a 15ms step, so every
	// HUD element asking for the same index within one tick got a separately
	// HSB-converted Color. Cache per index for the current tick.
	private static final long COLOR_CACHE_TICK_MS = 15L;
	private final Map<Integer, Color> interpolatedCache = new HashMap<Integer, Color>();
	private long lastInterpolateTick = -1L;

	private SimpleAnimation animation = new SimpleAnimation();

	private String name;
	private Color color1, color2;
	
	public AccentColor(String name, Color color1, Color color2) {
		this.name = name;
		this.color1 = color1;
		this.color2 = color2;
	}

	public String getName() {
		return name;
	}

	public Color getColor1() {
		return color1;
	}

	public Color getColor2() {
		return color2;
	}
	
	public Color getInterpolateColor() {
		return getInterpolateColor(0);
	}
	
	public Color getInterpolateColor(int index) {

		long tick = System.currentTimeMillis() / COLOR_CACHE_TICK_MS;

		if (tick != lastInterpolateTick) {
			lastInterpolateTick = tick;
			interpolatedCache.clear();
		}

		Integer key = Integer.valueOf(index);
		Color cached = interpolatedCache.get(key);

		if (cached == null) {
			cached = ColorUtils.interpolateColors(15, index, color1, color2);
			interpolatedCache.put(key, cached);
		}

		return cached;
	}

	public SimpleAnimation getAnimation() {
		return animation;
	}
}
