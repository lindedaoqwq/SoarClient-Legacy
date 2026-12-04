package me.eldodebug.soar.management.mods;

import me.eldodebug.soar.Soar;
import me.eldodebug.soar.management.language.TranslateText;
import me.eldodebug.soar.management.nanovg.NanoVGManager;
import me.eldodebug.soar.management.nanovg.font.Fonts;

public class SimpleHUDMod extends HUDMod {

	public SimpleHUDMod(TranslateText nameTranslate, TranslateText descriptionText) {
		super(nameTranslate, descriptionText);
	}

	public void draw() {

		Soar instance = Soar.getInstance();
		NanoVGManager nvg = instance.getNanoVGManager();

		// Resolve these once per frame: some implementations build the string
		// from world/server data and it was queried two or three times.
		final String text = getText();

		if (text == null) {
			return;
		}

		final String icon = getIcon();
		boolean hasIcon = icon != null;
		float addX = hasIcon ? this.getTextWidth(icon, 9.5F, Fonts.ICON) + 4 : 0;
		final float iconOffset = addX;

		nvg.setupAndDraw(() -> {

			float bgWidth = (this.getTextWidth(text, 9, Fonts.REGULAR) + 10) + iconOffset;

			this.drawBackground(bgWidth, 18);
			this.drawText(text, 5.5F + iconOffset, 5.5F, 9, Fonts.REGULAR);

			if(hasIcon) {
				this.drawText(icon, 5.5F, 4F, 10.4F, Fonts.ICON);
			}

			this.setWidth((int) bgWidth);
			this.setHeight(18);
		});
	}
	
	public String getText() {
		return null;
	}
	
	public String getIcon() {
		return null;
	}
}
