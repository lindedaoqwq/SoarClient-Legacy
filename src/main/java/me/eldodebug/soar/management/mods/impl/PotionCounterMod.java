package me.eldodebug.soar.management.mods.impl;

import me.eldodebug.soar.management.event.EventTarget;
import me.eldodebug.soar.management.event.impl.EventRender2D;
import me.eldodebug.soar.management.language.TranslateText;
import me.eldodebug.soar.management.mods.SimpleHUDMod;
import me.eldodebug.soar.management.mods.settings.impl.BooleanSetting;
import me.eldodebug.soar.management.nanovg.font.Icon;
import me.eldodebug.soar.utils.PlayerUtils;
import net.minecraft.potion.Potion;

public class PotionCounterMod extends SimpleHUDMod {

	private BooleanSetting iconSetting = new BooleanSetting(TranslateText.ICON, this, true);

	private int cachedAmount;
	private long lastScanMs;
	
	public PotionCounterMod() {
		super(TranslateText.POTION_COUNTER, TranslateText.POTION_COUNTER_DESCRIPTION);
	}

	@EventTarget
	public void onRender2D(EventRender2D event) {
		this.draw();
	}
	
	@Override
	public String getText() {

		long now = System.currentTimeMillis();

		// 44 inventory slots plus potion effect lists do not need to be
		// scanned every frame.
		if (now - lastScanMs > 500L || mc.thePlayer == null) {
			lastScanMs = now;
			cachedAmount = mc.thePlayer == null ? 0 : PlayerUtils.getPotionsFromInventory(Potion.heal);
		}

		return cachedAmount + " " + (cachedAmount <= 1 ? "pot" : "pots");
	}
	
	@Override
	public String getIcon() {
		return iconSetting.isToggled() ? Icon.ARCHIVE : null;
	}
}
