package com.entitycontrol.client.screen;

import com.entitycontrol.EntityControlMod;
import com.entitycontrol.client.ClientData;
import com.entitycontrol.client.ClientEntity;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.level.Level;

import java.util.List;

/** Tela de uma entidade: preview, toggle de spawn natural e lista de drops individuais. */
public class EntityDetailScreen extends Screen {
    private static final int LEFT = 10;
    private static final int PANEL_W = 112;

    private final EntityListScreen parent;
    private final ClientEntity entity;
    private DropListWidget list;

    private LivingEntity preview;
    private boolean previewTried;
    private boolean previewFailed;

    public EntityDetailScreen(EntityListScreen parent, ClientEntity entity) {
        super(entity.displayName);
        this.parent = parent;
        this.entity = entity;
    }

    @Override
    protected void init() {
        int listLeft = LEFT + PANEL_W + 10;
        int listW = Math.max(150, this.width - listLeft - 10);

        this.list = new DropListWidget(this.minecraft, listW, this.height, 36, this.height - 32, entity);
        this.list.setLeftPos(listLeft);
        this.addWidget(this.list);

        // Toggle de spawn natural (ON verde / OFF vermelho)
        this.addRenderableWidget(CycleButton.onOffBuilder(entity.spawnEnabled)
                .create(LEFT, this.height - 54, PANEL_W, 20, Component.translatable("entitycontrol.detail.spawn"),
                        (btn, value) -> entity.spawnEnabled = value));

        // Rodapé
        int bw = 100;
        int bx = (this.width - (bw * 3 + 8)) / 2;
        int by = this.height - 26;
        this.addRenderableWidget(Button.builder(Component.translatable("entitycontrol.detail.enable_all"),
                b -> entity.disabled.clear()).bounds(bx, by, bw, 20).build());
        this.addRenderableWidget(Button.builder(Component.translatable("entitycontrol.detail.disable_all"),
                b -> entity.drops.forEach(d -> entity.disabled.add(d.id()))).bounds(bx + bw + 4, by, bw, 20).build());
        this.addRenderableWidget(Button.builder(Component.translatable("entitycontrol.button.done"), b -> {
            ClientData.save(List.of(entity)); // salva só esta entidade e volta à tela geral
            this.minecraft.setScreen(parent);
        }).bounds(bx + (bw + 4) * 2, by, bw, 20).build());
    }

    @Override
    public void onClose() {
        this.minecraft.setScreen(parent); // Esc: volta mantendo as alterações pendentes (marcadas com *)
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    // ---------------------------------------------------------------- preview

    private LivingEntity getPreview() {
        if (!previewTried) {
            previewTried = true;
            try {
                Level level = this.minecraft.level;
                if (level != null) {
                    Entity e = entity.type.create(level);
                    if (e instanceof LivingEntity living) preview = living;
                }
            } catch (Throwable t) {
                EntityControlMod.LOGGER.debug("[EntityControl] Preview indisponível para {}", entity.id, t);
            }
        }
        return preview;
    }

    private void renderPreview(GuiGraphics g, int mouseX, int mouseY) {
        int x0 = LEFT, y0 = 36, x1 = LEFT + PANEL_W, y1 = this.height - 60;
        g.fill(x0, y0, x1, y1, 0xAA000000);
        g.fill(x0, y0, x1, y0 + 1, 0xFF555555);
        g.fill(x0, y1 - 1, x1, y1, 0xFF555555);
        g.fill(x0, y0, x0 + 1, y1, 0xFF555555);
        g.fill(x1 - 1, y0, x1, y1, 0xFF555555);

        LivingEntity living = previewFailed ? null : getPreview();
        if (living != null) {
            try {
                float w = Math.max(living.getBbWidth(), 0.2F);
                float h = Math.max(living.getBbHeight(), 0.2F);
                float boxW = x1 - x0 - 8;
                float boxH = y1 - y0 - 16;
                int scale = (int) Mth.clamp(Math.min(boxH / h, boxW / (w * 1.3F)), 2.0F, 90.0F);
                InventoryScreen.renderEntityInInventoryFollowsMouse(g, (x0 + x1) / 2, y1 - 10, scale,
                        (float) mouseX, (float) mouseY, living);
                return;
            } catch (Throwable t) {
                // Mob de outro mod com renderer problemático: desiste do preview e restaura a pilha de matrizes
                previewFailed = true;
                EntityControlMod.LOGGER.warn("[EntityControl] Falha ao renderizar preview de {}", entity.id, t);
                while (!g.pose().clear()) g.pose().popPose();
            }
        }

        // Fallback seguro: ovo de spawn (ou papel) ampliado
        SpawnEggItem egg = SpawnEggItem.byId(entity.type);
        ItemStack stack = new ItemStack(egg != null ? egg : Items.PAPER);
        g.pose().pushPose();
        g.pose().translate((x0 + x1) / 2.0F - 32, (y0 + y1) / 2.0F - 40, 0);
        g.pose().scale(4.0F, 4.0F, 1.0F);
        g.renderFakeItem(stack, 0, 0);
        g.pose().popPose();
        g.drawWordWrap(this.font, Component.translatable("entitycontrol.detail.no_preview"), x0 + 4, y1 - 24, PANEL_W - 8, 0xAAAAAA);
    }

    // ----------------------------------------------------------------- render

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(g);
        this.list.render(g, mouseX, mouseY, partialTick);

        g.drawString(this.font, this.font.plainSubstrByWidth(entity.displayName.getString(), PANEL_W), LEFT, 8, 0xFFFFFF, false);
        g.drawString(this.font, this.font.plainSubstrByWidth(entity.id, PANEL_W), LEFT, 20, 0x808080, false);
        int listLeft = LEFT + PANEL_W + 10;
        g.drawString(this.font, Component.translatable("entitycontrol.detail.drops", entity.activeDrops(), entity.totalDrops()),
                listLeft, 22, 0xFFFFFF, false);

        if (entity.drops.isEmpty()) {
            g.drawWordWrap(this.font, Component.translatable("entitycontrol.detail.no_drops"),
                    listLeft + 8, 36 + 20, this.width - listLeft - 26, 0xAAAAAA);
        }

        renderPreview(g, mouseX, mouseY);
        super.render(g, mouseX, mouseY, partialTick);

        DropListWidget.Row row = this.list.rowAt(mouseX, mouseY);
        if (row != null) g.renderComponentTooltip(this.font, row.tooltip(), mouseX, mouseY);
    }
}
