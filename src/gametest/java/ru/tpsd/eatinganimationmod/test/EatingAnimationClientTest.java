package ru.tpsd.eatinganimationmod.test;

import java.util.LinkedHashMap;
import java.util.Map;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.CameraType;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/**
 * Eats or drinks several items and checks, every tick, which texture the held item resolves to.
 * First person must step through base -> frame 0 -> frame 1 -> frame 2 at 35%, 70% and 90% of 30 ticks,
 * and the GUI (hotbar) must always show the unbitten base texture.
 */
public class EatingAnimationClientTest implements FabricClientGameTest {

	private record Case(String command, String baseSprite, String framePrefix) {}

	private static final Case[] CASES = {
			new Case("apple", "minecraft:item/apple", "eatinganimationid:item/apple_eating_"),
			new Case("cooked_beef", "minecraft:item/cooked_beef", "eatinganimationid:item/cooked_beef_eating_"),
			new Case("potion[potion_contents={potion:\"minecraft:healing\"}]", "minecraft:item/potion_overlay", "eatinganimationid:item/potion_overlay_drinking_"),
			new Case("honey_bottle", "minecraft:item/honey_bottle", "eatinganimationid:item/honey_bottle_drinking_"),
			new Case("milk_bucket", "minecraft:item/milk_bucket", "eatinganimationid:item/milk_bucket_drinking_"),
			new Case("farmersdelight:tomato", "farmersdelight:item/tomato", "farmersdelight:item/tomato_eating_"),
	};

	@Override
	public void runTest(ClientGameTestContext context) {
		try (TestSingleplayerContext sp = context.worldBuilder().create()) {
			sp.getConnection().waitForChunksRender();
			sp.getServer().runCommand("gamemode survival @a");
			sp.getServer().runCommand("time set noon");
			sp.getServer().runCommand("gamerule advance_time false");

			for (Case c : CASES) {
				runCase(context, sp, c, c.command().equals("apple"));
			}
		}
	}

	private void runCase(ClientGameTestContext context, TestSingleplayerContext sp, Case c, boolean thirdPersonShot) {
		String name = (c.command().contains("[") ? c.command().substring(0, c.command().indexOf('[')) : c.command()).replace(':', '_');
		sp.getServer().runCommand("item replace entity @a weapon.mainhand with " + c.command());
		sp.getServer().runOnServer(server -> server.getPlayerList().getPlayers().forEach(p -> p.getFoodData().setFoodLevel(2)));
		context.waitTicks(5);

		// Before using: first person shows base texture.
		assertEquals(c.baseSprite(), sprite(context, ItemDisplayContext.FIRST_PERSON_RIGHT_HAND), name + " idle first person");

		Map<String, Integer> seen = new LinkedHashMap<>();
		context.getInput().holdKey(options -> options.keyUse);
		for (int i = 0; i < 40; i++) {
			context.waitTick();
			int ticks = context.computeOnClient(mc -> mc.player.isUsingItem() ? mc.player.getTicksUsingItem() : -1);
			if (ticks < 0) {
				break;
			}
			String first = sprite(context, ItemDisplayContext.FIRST_PERSON_RIGHT_HAND);
			String gui = sprite(context, ItemDisplayContext.GUI);
			assertEquals(c.baseSprite(), gui, name + " GUI at tick " + ticks);
			// The render state is resolved with the same tick count, so the frame must match exactly.
			assertEquals(expected(c, ticks), first, name + " first person at tick " + ticks);
			if (!seen.containsKey(first)) {
				seen.put(first, ticks);
				context.takeScreenshot("eating-" + name + "-" + seen.size() + "-tick" + ticks);
			}
			if (thirdPersonShot && ticks == 24) {
				context.runOnClient(mc -> mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
				context.waitTick();
				context.takeScreenshot("eating-" + name + "-third-person");
				context.runOnClient(mc -> mc.options.setCameraType(CameraType.FIRST_PERSON));
			}
		}
		context.getInput().releaseKey(options -> options.keyUse);
		context.waitTicks(10);

		for (int frame = 0; frame < 3; frame++) {
			if (!seen.containsKey(c.framePrefix() + frame)) {
				throw new AssertionError(name + ": frame " + frame + " never shown; saw " + seen);
			}
		}
	}

	private static String expected(Case c, int ticks) {
		float progress = ticks / 30.0F;
		if (progress >= 0.90F) return c.framePrefix() + 2;
		if (progress >= 0.70F) return c.framePrefix() + 1;
		if (progress >= 0.35F) return c.framePrefix() + 0;
		return c.baseSprite();
	}

	private static String sprite(ClientGameTestContext context, ItemDisplayContext display) {
		return context.computeOnClient(mc -> {
			ItemStack stack = mc.player.getMainHandItem();
			ItemStackRenderState state = new ItemStackRenderState();
			mc.getItemModelResolver().updateForLiving(state, stack, display, mc.player);
			Material.Baked material = state.pickParticleMaterial(RandomSource.create(0));
			return material == null ? "<none>" : material.sprite().contents().name().toString();
		});
	}

	private static void assertEquals(String expected, String actual, String what) {
		if (!expected.equals(actual)) {
			throw new AssertionError(what + ": expected " + expected + " but was " + actual);
		}
	}
}
