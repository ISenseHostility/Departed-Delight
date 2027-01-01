package com.isensehostility.departeddelight.item;

import com.isensehostility.departeddelight.guest.GuestNotes;
import com.isensehostility.departeddelight.guest.Guests;
import com.isensehostility.departeddelight.guest.Keepsake;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;
import java.util.function.Consumer;

/** Something a guest left behind. Put it on a memorial table to invite them back. */
public class KeepsakeItem extends Item {
    public KeepsakeItem(Properties properties) {
        super(properties);
    }

    @Override
    public Component getName(ItemStack stack) {
        Keepsake keepsake = Keepsake.read(stack);
        return keepsake == null ? super.getName(stack)
                : Component.translatable("departeddelight.keepsake.name", keepsake.name(), super.getName(stack));
    }

    //? if >=1.21.5 {
    /*@Override
    public void appendHoverText(ItemStack stack, TooltipContext context, net.minecraft.world.item.component.TooltipDisplay display,
                                Consumer<Component> lines, TooltipFlag flag) {
        describe(stack, lines);
    }
    *///?} elif >=1.21 {
    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        describe(stack, lines::add);
    }
    //?} else {
    /*@Override
    public void appendHoverText(ItemStack stack, net.minecraft.world.level.Level level, List<Component> lines, TooltipFlag flag) {
        describe(stack, lines::add);
    }
    *///?}

    private static void describe(ItemStack stack, Consumer<Component> lines) {
        Keepsake keepsake = Keepsake.read(stack);
        if (keepsake == null) {
            lines.accept(Component.translatable("departeddelight.keepsake.empty").withStyle(ChatFormatting.DARK_GRAY));
            return;
        }
        GuestNotes notes = keepsake.notes();
        lines.accept(Guests.summary(notes, List.of()).withStyle(ChatFormatting.GRAY));
        if (keepsake.isPlayer()) {
            lines.accept(Component.translatable("departeddelight.keepsake.experience", keepsake.lostExperience()).withStyle(ChatFormatting.DARK_AQUA));
        }
        lines.accept(Component.translatable("departeddelight.keepsake.hint").withStyle(ChatFormatting.DARK_GRAY));
    }
}
