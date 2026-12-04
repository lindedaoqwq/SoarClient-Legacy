package me.eldodebug.soar.management.mods.impl;

import java.awt.Color;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;

import me.eldodebug.soar.Soar;
import me.eldodebug.soar.management.color.AccentColor;
import me.eldodebug.soar.management.event.EventTarget;
import me.eldodebug.soar.management.event.impl.EventRender2D;
import me.eldodebug.soar.management.language.TranslateText;
import me.eldodebug.soar.management.mods.HUDMod;
import me.eldodebug.soar.management.mods.Mod;
import me.eldodebug.soar.management.mods.ModCategory;
import me.eldodebug.soar.management.mods.settings.impl.BooleanSetting;
import me.eldodebug.soar.management.mods.settings.impl.ComboSetting;
import me.eldodebug.soar.management.mods.settings.impl.combo.Option;
import me.eldodebug.soar.management.nanovg.NanoVGManager;
import me.eldodebug.soar.management.nanovg.font.Fonts;

public class ArrayListMod extends HUDMod {

	private BooleanSetting backgroundSetting = new BooleanSetting(TranslateText.BACKGROUND, this, true);
	
	private BooleanSetting hudSetting = new BooleanSetting(TranslateText.HUD, this, false);
	private BooleanSetting renderSetting = new BooleanSetting(TranslateText.RENDER, this, false);
	private BooleanSetting playerSetting = new BooleanSetting(TranslateText.PLAYER, this, false);
	private BooleanSetting otherSetting = new BooleanSetting(TranslateText.OTHER, this, false);
	
	private ComboSetting modeSetting = new ComboSetting(TranslateText.MODE, this, TranslateText.RIGHT, new ArrayList<Option>(Arrays.asList(
			new Option(TranslateText.RIGHT), new Option(TranslateText.LEFT))));

	// Names rarely change (language switch only); measuring and sorting them
	// every frame was pure overhead. The cached name text is kept alongside
	// the width so a language change invalidates the entry automatically.
	private final HashMap<Mod, String> cachedNames = new HashMap<Mod, String>();
	private final HashMap<Mod, Float> nameWidths = new HashMap<Mod, Float>();
	
	
	public ArrayListMod() {
		super(TranslateText.ARRAY_LIST, TranslateText.ARRAY_LIST_DESCRIPTION);
	}

	@EventTarget
	public void onRender2D(EventRender2D event) {
		
		NanoVGManager nvg = Soar.getInstance().getNanoVGManager();
		
		nvg.setupAndDraw(() -> drawNanoVG());
	}
	
	private void drawNanoVG() {
		
		Soar instance = Soar.getInstance();
		AccentColor currentColor = instance.getColorManager().getCurrentColor();
		
		ArrayList<Mod> enabledMods = new ArrayList<Mod>();
		int maxWidth = 0;

		for(Mod m : instance.getModManager().getMods()) {

			if(!hudSetting.isToggled() && m.getCategory().equals(ModCategory.HUD)) {
				continue;
			}

			if(!renderSetting.isToggled() && m.getCategory().equals(ModCategory.RENDER)) {
				continue;
			}

			if(!playerSetting.isToggled() && m.getCategory().equals(ModCategory.PLAYER)) {
				continue;
			}

			if(!otherSetting.isToggled() && m.getCategory().equals(ModCategory.OTHER)) {
				continue;
			}

			if(m.isToggled() && !m.isHide()) {

				float nameWidth = widthOf(m);

				enabledMods.add(m);

				if(maxWidth < nameWidth) {
					maxWidth = (int) nameWidth;
				}
			}
		}

		enabledMods.sort((m1, m2) -> (int) widthOf(m2) - (int) widthOf(m1));

		int y = 0;
		int colorIndex = 0;
		boolean isRight = modeSetting.getOption().getTranslate() == TranslateText.RIGHT;
		Color background = new Color(0, 0, 0, 100);

		for(Mod m : enabledMods) {

			float nameWidth = widthOf(m);

			if(backgroundSetting.isToggled()) {
				this.drawRect((isRight ? (maxWidth - nameWidth) : 0), y, nameWidth + 5, 12, background);
			}

			this.drawText(m.getName(), 3 + (isRight ? (maxWidth - nameWidth) : 0),
					y + 2.5F, 8.5F, Fonts.REGULAR, currentColor.getInterpolateColor(colorIndex));

			y += 12;
			colorIndex-=10;
		}
		
		this.setWidth(maxWidth + 4);
		this.setHeight(y);
	}

	private float widthOf(Mod mod) {

		String name = mod.getName();
		Float cachedWidth = nameWidths.get(mod);

		if (cachedWidth == null || !name.equals(cachedNames.get(mod))) {
			float width = this.getTextWidth(name, 8.5F, Fonts.REGULAR);
			cachedNames.put(mod, name);
			nameWidths.put(mod, Float.valueOf(width));
			return width;
		}

		return cachedWidth.floatValue();
	}
}
