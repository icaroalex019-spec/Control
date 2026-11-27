package com.entitycontrol.client.screen;

import com.entitycontrol.client.ClientData;
import com.entitycontrol.client.ClientEntity;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Tela geral aberta por /loot: busca, filtros e lista de todas as entidades vivas. */
public class EntityListScreen extends Screen {

    private enum StateFilter {
        ALL("all"), SPAWN_OFF("spawn_off"), LOOT_CHANGED("loot_changed");
        private final String key;
        StateFilter(String key) { this.key = key; }
        Component label() { return Component.translatable("entitycontrol.filter.state." + key); }
        boolean test(ClientEntity e) {
            return switch (this) {
                case ALL -> true;
                case SPAWN_OFF -> !e.spawnEnabled;
                case LOOT_CHANGED -> !e.disabled.isEmpty();
            };
        }
    }

    private enum OriginFilter {
        ALL("all"), VANILLA("vanilla"), MODS("mods");
        private final String key;
        OriginFilter(String key) { this.key = key; }
        Component label() { return Component.translatable("entitycontrol.filter.origin." + key); }
        boolean test(ClientEntity e) {
            return switch (this) {
                case ALL -> true;
                case VANILLA -> !e.isModded();
                case MODS -> e.isModded();
            };
        }
    }

    private EditBox search;
    private EntityListWidget list;
    private StateFilter stateFilter = StateFilter.ALL;
    private OriginFilter originFilter = OriginFilter.ALL;
    private double lastScroll;
    private int shown;

    public EntityListScreen() {
        super(Component.translatable("entitycontrol.screen.list.title"));
    }

    @Override
    protected void init() {
        String previous = this.search == null ? "" : this.search.getValue();
        int rowW = Math.min(320, this.width - 20);
        int left = (this.width - rowW) / 2;

        // Barra de pesquisa em tempo real
        this.search = new EditBox(this.font, left, 22, rowW - 24, 20, Component.translatable("entitycontrol.search.hint"));
        this.search.setHint(Component.translatable("entitycontrol.search.hint"));
        this.search.setMaxLength(64);
        this.search.setValue(previous);
        this.search.setResponder(text -> refreshList(true));
        this.addRenderableWidget(this.search);
        this.setInitialFocus(this.search);

        // Botão limpar busca
        this.addRenderableWidget(Button.builder(Component.literal("X"), b -> {
                    this.search.setValue("");
                    this.setFocused(this.search);
                })
                .bounds(left + rowW - 20, 22, 20, 20)
                .tooltip(Tooltip.create(Component.translatable("entitycontrol.search.clear")))
                .build());

        // Filtros rápidos
        int half = (rowW - 4) / 2;
        this.addRenderableWidget(CycleButton.builder(StateFilter::label)
                .withValues(StateFilter.values())
                .withInitialValue(this.stateFilter)
                .displayOnlyValue()
                .create(left, 46, half, 20, Component.empty(), (btn, value) -> {
                    this.stateFilter = value;
                    refreshList(true);
                }));
        this.addRenderableWidget(CycleButton.builder(OriginFilter::label)
                .withValues(OriginFilter.values())
                .withInitialValue(this.originFilter)
                .displayOnlyValue()
                .create(left + half + 4, 46, half, 20, Component.empty(), (btn, value) -> {
                    this.originFilter = value;
                    refreshList(true);
                }));

        // Lista
        this.list = new EntityListWidget(this.minecraft, this.width, this.height, 72, this.height - 40, this::openEntity);
        this.addWidget(this.list);

        // Concluído: envia tudo que está pendente e fecha
        this.addRenderableWidget(Button.builder(Component.translatable("entitycontrol.button.done"), b -> {
                    ClientData.save(ClientData.all());
                    this.onClose();
                })
                .bounds(this.width / 2 - 100, this.height - 24, 200, 20)
                .build());

        refreshList(false);
        this.list.setScrollAmount(this.lastScroll);
    }

    private void refreshList(boolean resetScroll) {
        String q = this.search.getValue().trim().toLowerCase(Locale.ROOT);
        List<ClientEntity> filtered = new ArrayList<>();
        for (ClientEntity e : ClientData.all()) {
            if (!stateFilter.test(e) || !originFilter.test(e)) continue;
            if (!q.isEmpty() && !e.searchText.contains(q)) continue;
            filtered.add(e);
        }
        this.shown = filtered.size();
        this.list.setEntities(filtered);
        if (resetScroll) this.lastScroll = 0;
    }

    private void openEntity(ClientEntity entity) {
        this.lastScroll = this.list.getScrollAmount();
        this.minecraft.setScreen(new EntityDetailScreen(this, entity));
    }

    @Override
    public void tick() {
        this.search.tick();
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(g);
        this.list.render(g, mouseX, mouseY, partialTick);
        g.drawCenteredString(this.font, this.title, this.width / 2, 8, 0xFFFFFF);

        Component status = Component.translatable("entitycontrol.status", this.shown, ClientData.all().size());
        int pending = ClientData.dirtyCount();
        if (pending > 0) status = status.copy().append(Component.translatable("entitycontrol.status.pending", pending));
        g.drawCenteredString(this.font, status, this.width / 2, this.height - 36, pending > 0 ? 0xFFFF55 : 0xAAAAAA);

        super.render(g, mouseX, mouseY, partialTick);

        EntityListWidget.Row row = this.list.rowAt(mouseX, mouseY);
        if (row != null) g.renderComponentTooltip(this.font, row.tooltip(), mouseX, mouseY);
    }

    @Override
    public boolean isPauseScreen() {
        return false; // em singleplayer o servidor integrado precisa continuar processando os pacotes
    }
}
