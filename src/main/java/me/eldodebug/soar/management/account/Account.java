package me.eldodebug.soar.management.account;

import java.io.File;

public class Account {

	private String name, uuid, refreshToken, accessToken;
	private long expiresAt;
	private File skinFile;
	private AccountType type;
	
	public Account(String name, String uuid, String refreshToken, AccountType type) {
		this.name = name;
		this.uuid = uuid;
		this.refreshToken = refreshToken;
		this.type = type;
	}

	public String getName() {
		return name;
	}

	public void setName(String name) {
		this.name = name;
	}

	public String getUuid() {
		return uuid;
	}

	public String getRefreshToken() {
		return refreshToken;
	}

	public void setRefreshToken(String refreshToken) {
		this.refreshToken = refreshToken;
	}

	public void setUuid(String uuid) {
		this.uuid = uuid;
	}

	public String getAccessToken() {
		return accessToken;
	}

	public void setAccessToken(String accessToken) {
		this.accessToken = accessToken;
	}

	/**
	 * Expiry of the Minecraft access token in epoch milliseconds. A stored
	 * token is reused while this is still in the future, so the launcher does
	 * not have to run the whole Microsoft/Xbox chain on every start.
	 */
	public long getExpiresAt() {
		return expiresAt;
	}

	public void setExpiresAt(long expiresAt) {
		this.expiresAt = expiresAt;
	}

	public AccountType getType() {
		return type;
	}

	public File getSkinFile() {
		return skinFile;
	}

	public void setSkinFile(File skinFile) {
		this.skinFile = skinFile;
	}
}
