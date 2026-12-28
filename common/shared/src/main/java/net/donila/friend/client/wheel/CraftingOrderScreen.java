package net.donila.friend.client.wheel;

import net.donila.friend.platform.Platform;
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
    private OrderForm form;
    private EditBox item;
    private EditBox quantity;

    CraftingOrderScreen() {
        super(Component.translatable(OrderForm.TITLE));
    }

    @Override
    protected void init() {
        form = new OrderForm(width, height);

        item = new EditBox(font, form.left, form.inputY, OrderForm.ITEM_WIDTH, OrderForm.WIDGET_HEIGHT, Component.translatable(OrderForm.ITEM));
        item.setMaxLength(OrderForm.ITEM_LIMIT);
        item.setHint(Component.literal(OrderForm.EXAMPLE));
        addRenderableWidget(item);

        quantity = new EditBox(font, form.countX, form.inputY, OrderForm.COUNT_WIDTH, OrderForm.WIDGET_HEIGHT, Component.translatable(OrderForm.QUANTITY));
        quantity.setMaxLength(OrderForm.COUNT_LIMIT);
        quantity.setFilter(OrderForm::digits);
        quantity.setValue(OrderForm.DEFAULT_COUNT);
        addRenderableWidget(quantity);

        Button start = form.buttons(this::addAction);
        start.active = false;
        item.setResponder(text -> start.active = valid());
        quantity.setResponder(text -> start.active = valid());

        setInitialFocus(item);
    }

    private Button addAction(Action action, String label, int x, int y, int width) {
        return addRenderableWidget(Button.builder(Component.translatable(label), button -> send(action))
            .bounds(x, y, width, OrderForm.WIDGET_HEIGHT).build());
    }

    private static boolean knownItem(String itemId) {
        ResourceLocation id = ResourceLocation.tryParse(itemId);
        return id != null && BuiltInRegistries.ITEM.get(id) != Items.AIR;
    }

    private boolean valid() {
        return OrderForm.valid(item.getValue(), quantity.getValue(), CraftingOrderScreen::knownItem);
    }

    private void send(Action action) {
        CraftingOrderRequest request = OrderForm.request(action, item.getValue(), quantity.getValue(), CraftingOrderScreen::knownItem);
        if (request == null) return;
        if (Platform.get().canSendToServer(CraftingOrderRequest.channel())) {
            Platform.get().sendToServer(request);
        }
        onClose();
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        super.render(graphics, mouseX, mouseY, delta);
        graphics.drawCenteredString(font, title, width / 2, form.titleY, 0xFFFFFF);
        graphics.drawString(font, Component.translatable(OrderForm.ITEM), form.left, form.labelY, 0xDDDDDD);
        graphics.drawString(font, Component.translatable(OrderForm.QUANTITY), form.countX, form.labelY, 0xDDDDDD);
        ResourceLocation id = ResourceLocation.tryParse(item.getValue().trim());
        if (id != null && BuiltInRegistries.ITEM.get(id) != Items.AIR) {
            graphics.drawString(font, BuiltInRegistries.ITEM.get(id).getDescription(), form.left, form.previewY, 0xFFFFFF);
        }
    }

    @Override public boolean isPauseScreen() { return false; }
}
