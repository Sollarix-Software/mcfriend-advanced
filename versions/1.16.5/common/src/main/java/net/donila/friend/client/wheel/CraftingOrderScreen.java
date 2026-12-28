package net.donila.friend.client.wheel;
import net.donila.friend.platform.Platform;
import net.donila.friend.task.CraftingOrderRequest;
import net.donila.friend.task.CraftingOrderRequest.Action;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.util.registry.Registry;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.item.Items;

final class CraftingOrderScreen extends Screen {
    private OrderForm form;
    private TextFieldWidget item;
    private TextFieldWidget quantity;

    CraftingOrderScreen() {
        super(new net.minecraft.text.TranslatableText(OrderForm.TITLE));
    }

    @Override
    protected void init() {
        form = new OrderForm(width, height);

        item = new TextFieldWidget(textRenderer, form.left, form.inputY, OrderForm.ITEM_WIDTH, OrderForm.WIDGET_HEIGHT, new net.minecraft.text.TranslatableText(OrderForm.ITEM));
        item.setMaxLength(OrderForm.ITEM_LIMIT);
        item.setSuggestion(OrderForm.EXAMPLE);
        addButton(item);

        quantity = new TextFieldWidget(textRenderer, form.countX, form.inputY, OrderForm.COUNT_WIDTH, OrderForm.WIDGET_HEIGHT, new net.minecraft.text.TranslatableText(OrderForm.QUANTITY));
        quantity.setMaxLength(OrderForm.COUNT_LIMIT);
        quantity.setTextPredicate(OrderForm::digits);
        quantity.setText(OrderForm.DEFAULT_COUNT);
        addButton(quantity);

        ButtonWidget start = form.buttons(this::addAction);
        start.active = false;
        item.setChangedListener(text -> { item.setSuggestion(text.isEmpty() ? OrderForm.EXAMPLE : ""); start.active = valid(); });
        quantity.setChangedListener(text -> start.active = valid());

        setInitialFocus(item);
        item.setTextFieldFocused(true);
    }

    private ButtonWidget addAction(Action action, String label, int x, int y, int width) {
        return addButton(new ButtonWidget(x, y, width, OrderForm.WIDGET_HEIGHT,
            new net.minecraft.text.TranslatableText(label), button -> send(action)));
    }

    private static boolean knownItem(String itemId) {
        Identifier id = Identifier.tryParse(itemId);
        return id != null && Registry.ITEM.get(id) != Items.AIR;
    }

    private boolean valid() {
        return OrderForm.valid(item.getText(), quantity.getText(), CraftingOrderScreen::knownItem);
    }

    private void send(Action action) {
        CraftingOrderRequest request = OrderForm.request(action, item.getText(), quantity.getText(), CraftingOrderScreen::knownItem);
        if (request == null) return;
        if (client != null && client.player != null) {
            Platform.get().sendToServer(request);
        }
        onClose();
    }

    @Override
    public void render(MatrixStack graphics, int mouseX, int mouseY, float delta) {
        renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, delta);
        drawCenteredText(graphics, textRenderer, title, width / 2, form.titleY, 0xFFFFFF);
        drawTextWithShadow(graphics, textRenderer, new net.minecraft.text.TranslatableText(OrderForm.ITEM), form.left, form.labelY, 0xDDDDDD);
        drawTextWithShadow(graphics, textRenderer, new net.minecraft.text.TranslatableText(OrderForm.QUANTITY), form.countX, form.labelY, 0xDDDDDD);
        Identifier id = Identifier.tryParse(item.getText().trim());
        if (id != null && Registry.ITEM.get(id) != Items.AIR) {
            drawTextWithShadow(graphics, textRenderer, Registry.ITEM.get(id).getName(), form.left, form.previewY, 0xFFFFFF);
        }
    }

    @Override public boolean isPauseScreen() { return false; }
}
