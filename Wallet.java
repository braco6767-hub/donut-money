package com.example.rubymod;

import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/** A personal balance counter stored on your own computer. Purely local. */
public final class Wallet {
	private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("rubymod_wallet.txt");
	private static long balance = 0;

	private Wallet() {}

	public static long get() {
		return balance;
	}

	public static void set(long value) {
		balance = Math.max(0, value);
		save();
	}

	public static void add(long delta) {
		set(balance + delta);
	}

	public static void load() {
		try {
			if (Files.exists(FILE)) {
				balance = Long.parseLong(Files.readString(FILE).trim());
			}
		} catch (IOException | NumberFormatException e) {
			RubyMod.LOGGER.warn("Could not read wallet file, starting at 0", e);
			balance = 0;
		}
	}

	private static void save() {
		try {
			Files.writeString(FILE, Long.toString(balance));
		} catch (IOException e) {
			RubyMod.LOGGER.warn("Could not save wallet file", e);
		}
	}

	public static String format() {
		double b = balance;
		if (b >= 1e12) return String.format("%.2fT", b / 1e12);
		if (b >= 1e9) return String.format("%.2fB", b / 1e9);
		if (b >= 1e6) return String.format("%.2fM", b / 1e6);
		return String.format("%,d", balance);
	}

	public static String parseDisplay(long v) {
		double b = v;
		if (b >= 1e12) return String.format("%.2fT", b / 1e12);
		if (b >= 1e9) return String.format("%.2fB", b / 1e9);
		if (b >= 1e6) return String.format("%.2fM", b / 1e6);
		return String.format("%,d", v);
	}

	/** Parses amounts like 500, 12k, 100m, 1.5b. Returns -1 if invalid. */
	public static long parse(String text) {
		try {
			String s = text.trim().toLowerCase().replace(",", "");
			long mult = 1;
			if (s.endsWith("k")) mult = 1_000L;
			else if (s.endsWith("m")) mult = 1_000_000L;
			else if (s.endsWith("b")) mult = 1_000_000_000L;
			else if (s.endsWith("t")) mult = 1_000_000_000_000L;
			if (mult != 1) s = s.substring(0, s.length() - 1);
			double v = Double.parseDouble(s);
			if (Double.isNaN(v) || v < 0) return -1;
			return Math.round(v * mult);
		} catch (NumberFormatException e) {
			return -1;
		}
	}
}
