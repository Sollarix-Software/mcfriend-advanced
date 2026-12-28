package net.donila.friend.client.wheel;

import java.util.List;
import java.util.ArrayList;
import java.util.function.Predicate;
import net.donila.friend.wheel.WheelShow;
import net.donila.friend.wheel.WheelShow.Answer;

public final class WheelAcceptance {
    private static void orderAndWheel() {
        Predicate<String> valid = "minecraft:stick"::equals;
        String stick = " minecraft:stick ";
        if (!OrderForm.valid(stick,"1",valid) || !OrderForm.valid(stick,"64",valid)
                || OrderForm.valid(stick,"65",valid) || OrderForm.valid(stick,"-1",valid)
                || OrderForm.valid(stick,"a3",valid) || OrderForm.valid(stick,"",valid)
                || OrderForm.valid(stick,"0",valid) || OrderForm.valid("minecraft:air","1",valid))
            throw new AssertionError("Invalid quantity or item");
        List<String> buttons = new ArrayList<>();
        String first = new OrderForm(320,180).buttons((action,label,x,y,width)->{
            buttons.add(action.name());
            if (x < 0 || y < 0 || x + width > 320 || y + 20 > 180) throw new AssertionError();
            return label;
        });
        if (!first.equals("mcfriend.order.start") || !buttons.equals(List.of("START","STATUS","CANCEL","COLLECT")))
            throw new AssertionError("button layout");
        WheelSession wheel = new WheelSession(null, false, true);
        wheel.pressKey(100);
        if (!WheelSession.mayOpen(()->true)) throw new AssertionError("held");
        wheel.releaseKey();
        wheel.pressKey(200);
        if (WheelSession.mayOpen(()->true) || !WheelSession.mayOpen(()->false)) throw new AssertionError("release");
        int[] vertices = {0};
        wheel.question.m = wheel.question.o = 1;
        wheel.radius = 45;
        WheelLines.draw(wheel, (x,y,color) -> {
            if (!Float.isFinite(x) || !Float.isFinite(y)) throw new AssertionError();
            vertices[0]++;
        });
        if (vertices[0] == 0 || vertices[0]%4 != 0) throw new AssertionError("quads");
    }

    public static void verify() {
        orderAndWheel();
        Answer first = new Answer("1", "First", false, "busy", "A/B");
        Answer second = new Answer("2", "Second", true, "", "A/C");
        Answer third = new Answer("3", "Third", true, "", "AB");
        List<Answer> menu = List.of(first, second, third);
        List<Answer> root = WheelShow.inFolder(menu, "");
        if (root.size() != 2 || !root.get(0).opens().equals("A") || !root.get(1).opens().equals("AB"))
            throw new AssertionError("folder order or duplicate folder");
        if (WheelShow.inFolder(menu, "A").size() != 2 || !WheelShow.higher("A/B").equals("A")
                || !WheelShow.inFolder(menu, "A/B").equals(List.of(first)))
            throw new AssertionError("nested navigation or disabled action lost");
        WheelLayout.Button button = new WheelLayout.Button(first);
        float scale = WheelLayout.arrange(List.of(button), 160, 90, 40, 320, 180, answer -> 250);
        if (scale < 0.35F || scale > 1 || button.w != 200 || button.placeY >= 90)
            throw new AssertionError("wheel bounds");
        button.body.alongLead(button.placeX, button.placeY, 1, 1, 260, 32, 0, 100);
        button.body.step2(110);
        if (WheelLayout.under(scale, button, 0, 0)) throw new AssertionError("hidden button clickable");
        if (button.body.step2(392) || !WheelLayout.under(scale, button, button.placeX, button.placeY))
            throw new AssertionError("animated hit test");
        System.out.println("CI_WHEEL_LAYOUT_OK");
    }
}
