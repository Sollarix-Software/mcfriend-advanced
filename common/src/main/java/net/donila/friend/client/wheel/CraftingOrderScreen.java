package net.donila.friend.client.wheel;

import net.donila.friend.platform.Platform;
import net.donila.friend.task.CraftingOrder;
import net.donila.friend.task.CraftingOrderRequest;
import net.donila.friend.task.CraftingOrderRequest.Action;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Items;

final class CraftingOrderScreen extends Screen {
    private static final int PANEL_WIDTH = 230;
    private EditBox item;
    private EditBox quantity;

    CraftingOrderScreen() {
        super(Component.translatable("mcfriend.order.title"));
    }

    @Override
    protected void init() {
        int left = (width - PANEL_WIDTH) / 2;
        int top = (height - 135) / 2;

        item = new EditBox(font, left, top + 28, 176, 20, Component.translatable("mcfriend.order.item"));
        item.setMaxLength(128);
        item.setHint(Component.literal("minecraft:piston"));
        addRenderableWidget(item);

        quantity = new EditBox(font, left + 182, top + 28, 48, 20, Component.translatable("mcfriend.order.quantity"));
        quantity.setMaxLength(2);
        quantity.setFilter(text -> text.chars().allMatch(ch -> ch >= '0' && ch <= '9'));
        quantity.setValue("1");
        addRenderableWidget(quantity);

        Button start = addRenderableWidget(Button.builder(Component.translatable("mcfriend.order.start"),
            button -> send(Action.START)).bounds(left, top + 70, PANEL_WIDTH, 20).build());
        start.active = false;
        item.setResponder(text -> start.active = valid());
        quantity.setResponder(text -> start.active = valid());

        addRenderableWidget(Button.builder(Component.translatable("mcfriend.order.status"),
            button -> send(Action.STATUS)).bounds(left, top + 96, 74, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("mcfriend.order.cancel"),
            button -> send(Action.CANCEL)).bounds(left + 78, top + 96, 74, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("mcfriend.order.collect"),
            button -> send(Action.COLLECT)).bounds(left + 156, top + 96, 74, 20).build());
        setInitialFocus(item);
    }

    private boolean valid() {
        ResourceLocation id = ResourceLocation.tryParse(item.getValue().trim());
        if (id == null || BuiltInRegistries.ITEM.get(id) == Items.AIR || quantity.getValue().isEmpty()) return false;
        int count = Integer.parseInt(quantity.getValue());
        return count >= 1 && count <= CraftingOrder.MAX_QUANTITY;
    }

    private void send(Action action) {
        if (action == Action.START && !valid()) return;
        if (Platform.get().canSendToServer(CraftingOrderRequest.TYPE)) {
            Platform.get().sendToServer(new CraftingOrderRequest(action,
                action == Action.START ? item.getValue().trim() : "",
                action == Action.START ? Integer.parseInt(quantity.getValue()) : 0));
        }
        onClose();
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        super.render(graphics, mouseX, mouseY, delta);
        int left = (width - PANEL_WIDTH) / 2;
        int top = (height - 135) / 2;
        graphics.drawCenteredString(font, title, width / 2, top - 8, 0xFFFFFF);
        graphics.drawString(font, Component.translatable("mcfriend.order.item"), left, top + 16, 0xDDDDDD);
        graphics.drawString(font, Component.translatable("mcfriend.order.quantity"), left + 182, top + 16, 0xDDDDDD);
        ResourceLocation id = ResourceLocation.tryParse(item.getValue().trim());
        if (id != null && BuiltInRegistries.ITEM.get(id) != Items.AIR) {
            graphics.drawString(font, BuiltInRegistries.ITEM.get(id).getDescription(), left, top + 53, 0xFFFFFF);
        }
    }

    @Override public boolean isPauseScreen() { return false; }
}
