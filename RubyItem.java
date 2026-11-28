package com.example.rubymod;

import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.world.World;

/** Right-click the Ruby to consume it and get Speed II for 30 seconds. */
public class RubyItem extends Item {
	public RubyItem(Settings settings) {
		super(settings);
	}

	@Override
	public ActionResult use(World world, PlayerEntity user, Hand hand) {
		if (!world.isClient()) {
			user.addStatusEffect(new StatusEffectInstance(StatusEffects.SPEED, 20 * 30, 1));
			user.getStackInHand(hand).decrement(1);
		}
		return ActionResult.SUCCESS;
	}
}
