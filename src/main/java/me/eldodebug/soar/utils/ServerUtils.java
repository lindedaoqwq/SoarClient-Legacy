package me.eldodebug.soar.utils;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.network.NetHandlerPlayClient;
import net.minecraft.client.network.NetworkPlayerInfo;
import net.minecraft.entity.Entity;

public class ServerUtils {

	private static Minecraft mc = Minecraft.getMinecraft();

	// getPlayerInfoMap() is a live network list. Mods such as FPSBoost used
	// to walk it once per entity per tick (entities * players). Snapshot the
	// names a few times per second instead.
	private static volatile List<String> tabNames = Collections.emptyList();
	private static volatile NetHandlerPlayClient tabHandler;
	private static long lastTabSnapshot;
	private static int tabSize;

	private static void refreshTabSnapshot() {

		NetHandlerPlayClient handler = mc.getNetHandler();
		long now = System.currentTimeMillis();

		if (handler == null) {
			tabHandler = null;
			tabNames = Collections.emptyList();
			tabSize = 0;
			lastTabSnapshot = now;
			return;
		}

		if (handler == tabHandler && now - lastTabSnapshot < 250L) {
			return;
		}

		tabHandler = handler;
		lastTabSnapshot = now;

		List<String> names = new ArrayList<String>();

		try {
			for (NetworkPlayerInfo info : handler.getPlayerInfoMap()) {
				if (info != null && info.getGameProfile() != null && info.getGameProfile().getName() != null) {
					names.add(info.getGameProfile().getName());
				}
			}
		} catch (Throwable ignored) {
			// Concurrent modification during tab updates: keep the old snapshot.
			return;
		}

		tabNames = names;
		tabSize = names.size();
	}

	public static int getTablistSize() {
		refreshTabSnapshot();
		return tabSize;
	}

	public static boolean isInTablist(Entity entity) {
		if(entity == null || !isJoinServer()) {
			return false;
		}

		refreshTabSnapshot();

		for (String name : tabNames) {
			if (name.contains(entity.getName())) {
				return true;
			}
		}

		return false;
	}
	
	public static boolean isJoinServer() {
		return !mc.isSingleplayer() && mc.getCurrentServerData() != null;
	}
	
	public static String getServerIP() {
		
		String ip;
		
		if(isJoinServer()) {
			ip = mc.getCurrentServerData().serverIP;
		}else {
			ip = "Single Player";
		}
		
		return ip;
	}
	
	public static int getPing() {
		if(mc.isSingleplayer() || !isJoinServer()) {
			return 0;
		}else {
			return (int) mc.getCurrentServerData().pingToServer;
		}
	}
	
	public static boolean isHypixel() {
		return getServerIP().contains("hypixel");
	}
	
	public static boolean isMinemen() {
		return getServerIP().contains("minemen");
	}
}
