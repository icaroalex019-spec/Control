package com.entitycontrol.client.screen;

import com.entitycontrol.client.ClientEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.ObjectSelectionList;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/** Lista rolável dos drops de uma entidade, com toggle por linha. */
public class DropListWidget extends ObjectSelectionList<DropListWidget.Row> {
    private static final Component STATE_ON = Component.translatable("entitycontrol.drop.on");
    private static final Component STATE_OFF = Component.translatable("entitycontrol.drop.off");

    public DropListWidget(Minecraft mc, int width, int height, int top, int bottom, ClientEntity entity) {
        super(mc, width, height, top, bottom, 26);
        for (ClientEntity.DropInfo d : entity.drops) this.addEntry(new Row(entity, d));
    }

    @Override
    public int getRowWidth() {
        return Math.max(120, this.width - 26);
    }

    @Override
    protected int getScrollbarPosition() {
        return this.getRowRight() + 6;
    }

    @Nullable
    public Row rowAt(double mx, double my) {
        if (my < this.y0 || my > this.y1) return null;
        return this.getEntryAtPosition(mx, my);
    }

    public static class Row extends ObjectSelectionList.Entry<Row> {
        private final ClientEntity entity;
        private final ClientEntity.DropInfo drop;
        private final ItemStack icon;

        public Row(ClientEntity entity, ClientEntity.DropInfo drop) {
            this.entity = entity;
            this.drop = drop;
            this.icon = new ItemStack(drop.item());
        }

        private boolean isOff() {
            return entity.disabled.contains(drop.id());
        }

        @Override
        public void render(GuiGraphics g, int index, int top, int left, int width, int height,
                           int mx, int my, boolean hover, float pt) {
            Font font = Minecraft.getInstance().font;
            boolean off = isOff();
            if (hover) g.fill(left - 2, top - 2, left + width + 2, top + height + 2, 0x30FFFFFF);
            g.renderFakeItem(icon, left + 3, top + 3);

            Component state = off ? STATE_OFF : STATE_ON;
            int stateW = font.width(state);
            g.drawString(font, state, left + width - 4 - stateW, top + 7, off ? 0xFF5555 : 0x55FF55, false);

            int maxW = width - 26 - stateW - 12;
            g.drawString(font, font.plainSubstrByWidth(drop.name().getString(), maxW), left + 26, top + 2, off ? 0x808080 : 0xFFFFFF, false);
            g.drawString(font, font.plainSubstrByWidth(drop.id(), maxW), left + 26, top + 12, 0x707070, false);
        }

        public List<Component> tooltip() {
            List<Component> lines = new ArrayList<>();
            lines.add(drop.name());
            lines.add(Component.literal(drop.id()).withStyle(ChatFormatting.GRAY));
            lines.add((isOff() ? STATE_OFF : STATE_ON).copy().withStyle(isOff() ? ChatFormatting.RED : ChatFormatting.GREEN));
            lines.add(Component.translatable("entitycontrol.tooltip.drop_click").withStyle(ChatFormatting.DARK_GRAY));
            return lines;
        }

        @Override
        public boolean mouseClicked(double mx, double my, int button) {
            if (button != 0) return false;
            if (!entity.disabled.remove(drop.id())) entity.disabled.add(drop.id());
            Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
            return true;
        }

        @Override
        public Component getNarration() {
            return drop.name();
        }
    }
}
