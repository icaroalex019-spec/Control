package com.entitycontrol.client.screen;

import com.entitycontrol.client.ClientEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.ObjectSelectionList;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SpawnEggItem;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/** Lista rolável de entidades (tela geral). */
public class EntityListWidget extends ObjectSelectionList<EntityListWidget.Row> {
    private final Consumer<ClientEntity> onSelect;

    public EntityListWidget(Minecraft mc, int width, int height, int top, int bottom, Consumer<ClientEntity> onSelect) {
        super(mc, width, height, top, bottom, 26);
        this.onSelect = onSelect;
    }

    public void setEntities(List<ClientEntity> entities) {
        this.clearEntries();
        for (ClientEntity e : entities) this.addEntry(new Row(e, onSelect));
        this.setScrollAmount(0);
    }

    @Override
    public int getRowWidth() {
        return Math.min(320, this.width - 30);
    }

    @Override
    protected int getScrollbarPosition() {
        return this.getRowRight() + 6;
    }

    /** Linha sob o mouse (para tooltips), ignorando a área fora da lista. */
    @Nullable
    public Row rowAt(double mx, double my) {
        if (my < this.y0 || my > this.y1) return null;
        return this.getEntryAtPosition(mx, my);
    }

    public static class Row extends ObjectSelectionList.Entry<Row> {
        private final ClientEntity entity;
        private final Consumer<ClientEntity> onSelect;
        private final ItemStack icon;

        public Row(ClientEntity entity, Consumer<ClientEntity> onSelect) {
            this.entity = entity;
            this.onSelect = onSelect;
            SpawnEggItem egg = SpawnEggItem.byId(entity.type);
            this.icon = new ItemStack(egg != null ? egg : Items.PAPER);
        }

        @Override
        public void render(GuiGraphics g, int index, int top, int left, int width, int height,
                           int mx, int my, boolean hover, float pt) {
            Font font = Minecraft.getInstance().font;
            if (hover) g.fill(left - 2, top - 2, left + width + 2, top + height + 2, 0x30FFFFFF);
            g.renderFakeItem(icon, left + 3, top + 3);

            // Coluna direita: status de spawn e contagem de drops
            Component spawn = Component.translatable(entity.spawnEnabled ? "entitycontrol.list.spawn_on" : "entitycontrol.list.spawn_off");
            Component drops = Component.translatable("entitycontrol.list.drops", entity.activeDrops(), entity.totalDrops());
            int rightW = Math.max(font.width(spawn), font.width(drops));
            int right = left + width - 4;
            g.drawString(font, spawn, right - font.width(spawn), top + 2, entity.spawnEnabled ? 0x55FF55 : 0xFF5555, false);
            g.drawString(font, drops, right - font.width(drops), top + 12,
                    entity.activeDrops() != entity.totalDrops() ? 0xFFAA00 : 0xAAAAAA, false);

            // Coluna esquerda: nome (com * se houver alteração pendente) e ID, truncados para não sobrepor
            int maxW = width - 26 - rightW - 10;
            String name = (entity.isDirty() ? "* " : "") + entity.displayName.getString();
            g.drawString(font, font.plainSubstrByWidth(name, maxW), left + 26, top + 2, entity.isDirty() ? 0xFFFF55 : 0xFFFFFF, false);
            g.drawString(font, font.plainSubstrByWidth(entity.id, maxW), left + 26, top + 12, 0x808080, false);
        }

        public List<Component> tooltip() {
            List<Component> lines = new ArrayList<>();
            lines.add(entity.displayName);
            lines.add(Component.translatable("entitycontrol.tooltip.id", entity.id).withStyle(ChatFormatting.GRAY));
            lines.add(Component.translatable(entity.spawnEnabled ? "entitycontrol.tooltip.spawn_on" : "entitycontrol.tooltip.spawn_off")
                    .withStyle(entity.spawnEnabled ? ChatFormatting.GREEN : ChatFormatting.RED));
            lines.add(Component.translatable("entitycontrol.tooltip.drops", entity.activeDrops(), entity.totalDrops()));
            if (entity.isDirty()) lines.add(Component.translatable("entitycontrol.tooltip.pending").withStyle(ChatFormatting.YELLOW));
            lines.add(Component.translatable("entitycontrol.tooltip.click_edit").withStyle(ChatFormatting.DARK_GRAY));
            return lines;
        }

        @Override
        public boolean mouseClicked(double mx, double my, int button) {
            if (button != 0) return false;
            onSelect.accept(entity);
            return true;
        }

        @Override
        public Component getNarration() {
            return entity.displayName;
        }
    }
}
