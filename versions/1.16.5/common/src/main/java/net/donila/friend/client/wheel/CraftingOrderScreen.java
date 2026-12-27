package net.donila.friend.client.wheel;
import net.donila.friend.platform.Platform;
import net.donila.friend.task.CraftingOrder;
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
    private static final int PANEL_WIDTH = 230;
    private TextFieldWidget item;
    private TextFieldWidget quantity;

    CraftingOrderScreen() {
        super(new net.minecraft.text.TranslatableText("mcfriend.order.title"));
    }

    @Override
    protected void init() {
        int left = (width - PANEL_WIDTH) / 2;
        int top = (height - 135) / 2;

        item = new TextFieldWidget(textRenderer, left, top + 28, 176, 20, new net.minecraft.text.TranslatableText("mcfriend.order.item"));
        item.setMaxLength(128);
        item.setSuggestion("minecraft:piston");
        addButton(item);

        quantity = new TextFieldWidget(textRenderer, left + 182, top + 28, 48, 20, new net.minecraft.text.TranslatableText("mcfriend.order.quantity"));
        quantity.setMaxLength(2);
        quantity.setTextPredicate(text -> text.chars().allMatch(ch -> ch >= '0' && ch <= '9'));
        quantity.setText("1");
        addButton(quantity);

        ButtonWidget start = addButton(new ButtonWidget(left, top + 70, PANEL_WIDTH, 20,
            new net.minecraft.text.TranslatableText("mcfriend.order.start"), button -> send(Action.START)));
        start.active = false;
        item.setChangedListener(text -> { item.setSuggestion(text.isEmpty() ? "minecraft:piston" : ""); start.active = valid(); });
        quantity.setChangedListener(text -> start.active = valid());

        addButton(new ButtonWidget(left, top + 96, 74, 20,
            new net.minecraft.text.TranslatableText("mcfriend.order.status"), button -> send(Action.STATUS)));
        addButton(new ButtonWidget(left + 78, top + 96, 74, 20,
            new net.minecraft.text.TranslatableText("mcfriend.order.cancel"), button -> send(Action.CANCEL)));
        addButton(new ButtonWidget(left + 156, top + 96, 74, 20,
            new net.minecraft.text.TranslatableText("mcfriend.order.collect"), button -> send(Action.COLLECT)));
        setInitialFocus(item);
        item.setTextFieldFocused(true);
    }

    private boolean valid() {
        Identifier id = Identifier.tryParse(item.getText().trim());
        if (id == null || Registry.ITEM.get(id) == Items.AIR || quantity.getText().isEmpty()) return false;
        int count = Integer.parseInt(quantity.getText());
        return count >= 1 && count <= CraftingOrder.MAX_QUANTITY;
    }

    private void send(Action action) {
        if (action == Action.START && !valid()) return;
        if (client != null && client.player != null) {
            Platform.get().sendToServer(new CraftingOrderRequest(action,
                action == Action.START ? item.getText().trim() : "",
                action == Action.START ? Integer.parseInt(quantity.getText()) : 0));
        }
        onClose();
    }

    @Override
    public void render(MatrixStack graphics, int mouseX, int mouseY, float delta) {
        renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, delta);
        int left = (width - PANEL_WIDTH) / 2;
        int top = (height - 135) / 2;
        drawCenteredText(graphics, textRenderer, title, width / 2, top - 8, 0xFFFFFF);
        drawTextWithShadow(graphics, textRenderer, new net.minecraft.text.TranslatableText("mcfriend.order.item"), left, top + 16, 0xDDDDDD);
        drawTextWithShadow(graphics, textRenderer, new net.minecraft.text.TranslatableText("mcfriend.order.quantity"), left + 182, top + 16, 0xDDDDDD);
        Identifier id = Identifier.tryParse(item.getText().trim());
        if (id != null && Registry.ITEM.get(id) != Items.AIR) {
            drawTextWithShadow(graphics, textRenderer, Registry.ITEM.get(id).getName(), left, top + 53, 0xFFFFFF);
        }
    }

    @Override public boolean isPauseScreen() { return false; }
}
