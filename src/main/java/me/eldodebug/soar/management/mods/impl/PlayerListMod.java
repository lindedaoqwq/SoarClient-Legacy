package me.eldodebug.soar.management.mods.impl;

import me.eldodebug.soar.Soar;
import me.eldodebug.soar.management.event.EventTarget;
import me.eldodebug.soar.management.event.impl.EventRender2D;
import me.eldodebug.soar.management.language.TranslateText;
import me.eldodebug.soar.management.mods.HUDMod;
import me.eldodebug.soar.management.mods.settings.impl.NumberSetting;
import me.eldodebug.soar.management.nanovg.NanoVGManager;
import me.eldodebug.soar.management.nanovg.font.Fonts;
import net.minecraft.client.network.NetworkPlayerInfo;

public class PlayerListMod extends HUDMod {

	private NumberSetting maxSetting = new NumberSetting(TranslateText.MAX, this, 16, 1, 100, true);

	private int index;
	private float maxName;

	// Tab list rows are rebuilt a few times per second, not every frame.
	private static final int SNAPSHOT_INTERVAL_MS = 250;
	private final java.util.List<NetworkPlayerInfo> snapshot = new java.util.ArrayList<NetworkPlayerInfo>();
	private long lastSnapshotMs;
	private int snapshotMaxRows;
	private float snapshotMaxName;
	
	public PlayerListMod() {
		super(TranslateText.PLAYER_LIST, TranslateText.PLAYER_LIST_DESCRIPTION);
	}

	@EventTarget
	public void onRender2D(EventRender2D event) {
		
		NanoVGManager nvg = Soar.getInstance().getNanoVGManager();
		
		nvg.setupAndDraw(() -> drawNanoVG());
	}
	
	private void drawNanoVG() {

		long now = System.currentTimeMillis();

		if (mc.getNetHandler() != null && now - lastSnapshotMs > SNAPSHOT_INTERVAL_MS) {

			lastSnapshotMs = now;
			snapshot.clear();
			snapshotMaxName = 0;
			int rows = 0;
			int limit = maxSetting.getValueInt();

			for (NetworkPlayerInfo playerInfo : mc.getNetHandler().getPlayerInfoMap()) {

				if (playerInfo == null || playerInfo.getGameProfile() == null) {
					continue;
				}

				String name = playerInfo.getGameProfile().getName();
				float nameWidth = this.getTextWidth(name, 9, Fonts.MEDIUM) + 26;

				if (nameWidth > snapshotMaxName) {
					snapshotMaxName = nameWidth;
				}

				if (rows <= limit) {
					snapshot.add(playerInfo);
				}

				rows++;
			}

			snapshotMaxRows = Math.min(rows, limit + 1);
			maxName = snapshotMaxName;
			index = snapshotMaxRows;
		}

		int offsetY = 23;

		this.drawBackground(maxName, (index * 15) + 24.5F);
		this.drawText("Player List", 5.5F, 6F, 10.5F, Fonts.REGULAR);
		this.drawRect(0, 18, maxName, 1);

		for (NetworkPlayerInfo playerInfo : snapshot) {

			String name = playerInfo.getGameProfile().getName();

			this.drawPlayerHead(playerInfo.getLocationSkin(), 5.5F, offsetY, 12, 12, 2.5F);
			this.drawText(name, 20, offsetY + 2.5F, 9, Fonts.REGULAR);

			offsetY += 15;
		}

		this.setWidth((int) maxName);
		this.setHeight((index * 15) + 26);
	}
}
