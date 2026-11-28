package com.example.rubymod;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

/**
 * Client-only: press N to show/hide a private wallet panel on your screen.
 * Nothing here is ever sent to the server or to other players.
 */
public class RubyModClient implements ClientModInitializer {
	private static final KeyBinding.Category CATEGORY =
			KeyBinding.Category.create(Identifier.of(RubyMod.MOD_ID, "wallet"));

	private static KeyBinding toggleKey;
	private static boolean visible = false;

	@Override
	public void onInitializeClient() {
		Wallet.load();

		toggleKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
				"key.rubymod.toggle_wallet", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_N, CATEGORY));

		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			while (toggleKey.wasPressed()) {
				visible = !visible;
			}
		});

		HudElementRegistry.addLast(Identifier.of(RubyMod.MOD_ID, "wallet"), RubyModClient::renderHud);

		ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) ->
				dispatcher.register(ClientCommandManager.literal("mywallet")
						.executes(RubyModClient::show)
						.then(ClientCommandManager.literal("set")
								.then(ClientCommandManager.argument("amount", StringArgumentType.word())
										.executes(ctx -> {
											long v = amount(ctx);
											if (v < 0) return invalid(ctx);
											Wallet.set(v);
											return show(ctx);
										})))
						.then(ClientCommandManager.literal("add")
								.then(ClientCommandManager.argument("amount", StringArgumentType.word())
										.executes(ctx -> {
											long v = amount(ctx);
											if (v < 0) return invalid(ctx);
											Wallet.add(v);
											return show(ctx);
										})))
						.then(ClientCommandManager.literal("remove")
								.then(ClientCommandManager.argument("amount", StringArgumentType.word())
										.executes(ctx -> {
											long v = amount(ctx);
											if (v < 0) return invalid(ctx);
											Wallet.add(-v);
											return show(ctx);
										})))
						.then(ClientCommandManager.literal("pay")
								.then(ClientCommandManager.argument("name", StringArgumentType.word())
										.then(ClientCommandManager.argument("amount", StringArgumentType.word())
												.executes(RubyModClient::pay))))));
	}

	private static long amount(CommandContext<FabricClientCommandSource> ctx) {
		return Wallet.parse(StringArgumentType.getString(ctx, "amount"));
	}

	private static int invalid(CommandContext<FabricClientCommandSource> ctx) {
		ctx.getSource().sendFeedback(Text.literal("Invalid amount. Try 500, 12k, 100m or 1.5b.").formatted(Formatting.RED));
		return 0;
	}

	private static int show(CommandContext<FabricClientCommandSource> ctx) {
		ctx.getSource().sendFeedback(Text.literal("[Private wallet] Balance: $" + Wallet.format()).formatted(Formatting.GRAY));
		return 1;
	}

	/** Private bookkeeping only: lowers your panel balance. Nothing is sent to the server or the other player. */
	private static int pay(CommandContext<FabricClientCommandSource> ctx) {
		long v = amount(ctx);
		if (v < 0) return invalid(ctx);
		if (v > Wallet.get()) {
			ctx.getSource().sendFeedback(Text.literal("[Private wallet] Not enough in your private wallet.").formatted(Formatting.RED));
			return 0;
		}
		String name = StringArgumentType.getString(ctx, "name");
		Wallet.add(-v);
		ctx.getSource().sendFeedback(Text.literal("[Private wallet] Logged -$" + Wallet.parseDisplay(v) + " for " + name
				+ ". Private note only: nothing was sent to the server or to " + name + ".").formatted(Formatting.GRAY));
		return 1;
	}

	private static void renderHud(DrawContext context, RenderTickCounter tickCounter) {
		if (!visible) {
			return;
		}
		TextRenderer font = MinecraftClient.getInstance().textRenderer;
		String text = "Wallet: $" + Wallet.format();
		int width = font.getWidth(text);
		context.fill(4, 4, 4 + width + 8, 4 + 16, 0x90000000);
		context.drawTextWithShadow(font, text, 8, 8, 0xFFFFD700);
	}
}
