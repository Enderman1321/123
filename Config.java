package com.example.myvisuals;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Files;
import java.nio.file.Path;

public class Config {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static Config instance;

	// HUD
	public boolean hudEnabled = true;
	public boolean hudFps = true;
	public boolean hudCoords = true;
	public boolean hudKills = true;
	public boolean hudWatermark = true;
	public boolean hudArrayList = true;
	// Kill FX
	public boolean killEffectEnabled = true;
	public String killEffect = "TOTEM";
	// Cape
	public boolean capeEnabled = true;
	public int capeStyle = 0;
	// Wings
	public boolean wingsEnabled = true;
	public int wingStyle = 0;
	public boolean wingTrail = true;
	public int wingColor = 0;
	public float wingSize = 1.0f;
	public float wingSpeed = 1.0f;
	public boolean wingGlow = false;

	public static Config get() {
		if (instance == null) load();
		return instance;
	}

	private static Path path() {
		return FabricLoader.getInstance().getConfigDir().resolve("myvisuals.json");
	}

	public static void load() {
		try {
			Path p = path();
			if (Files.exists(p)) {
				instance = GSON.fromJson(Files.readString(p), Config.class);
			}
		} catch (Exception ignored) {
		}
		if (instance == null) instance = new Config();
	}

	public static void save() {
		try {
			Files.writeString(path(), GSON.toJson(get()));
		} catch (Exception ignored) {
		}
	}
}
