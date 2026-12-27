package net.donila.friend.task;

import net.donila.friend.entity.ModEntities;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.bus.api.SubscribeEvent;

@EventBusSubscriber(modid = "mcfriend")
public final class ConservationServer {
    @SubscribeEvent
    public static void verify(ServerStartedEvent event) {
        var server = event.getServer();
        try {
            if ("1".equals(System.getenv("MCFRIEND_TEST_CORPSE"))) {
                ServerLevel level = server.overworld();
                var player = new net.minecraft.server.level.ServerPlayer(server, level,
                        new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "CorpseProbe"),
                        net.minecraft.server.level.ClientInformation.createDefault());
                net.donila.friend.check.CorpseCheck.verify(level, player);
            }
            if ("1".equals(System.getenv("MCFRIEND_TEST_BORN"))) {
                meal(server.overworld(), "corpse_maggot");
                meal(server.overworld(), "fried_maggot");
            }
            ConservationAcceptance.furnace(server.overworld());
            ConservationAcceptance.beforeRestart(server.overworld());
        } finally {
            server.halt(false);
        }
    }

    private static void meal(ServerLevel level, String name) {
        var food = BuiltInRegistries.ITEM.getOptional(ResourceLocation.fromNamespaceAndPath("born_in_chaos_v1", name)).orElseThrow();
        var who = java.util.Objects.requireNonNull(ModEntities.BORYA.create(level));
        var pos = level.getSharedSpawnPos().above(8);
        who.moveTo(pos.getX(), pos.getY(), pos.getZ(), 0, 0);
        who.setNoAi(true);
        who.setNoGravity(true);
        var hunger = who.meters().get("сытость");
        hunger.set(6.75);
        who.bag().setItem(0, new ItemStack(food, 2));
        var meal = new Eat();
        meal.begin(who);
        boolean using = false;
        int ticks = 0;
        for (; ticks < 240 && !meal.done(who); ticks++) {
            who.tick();
            meal.tick(who);
            using |= who.isUsingItem();
        }
        ConservationAcceptance.require(using && meal.done(who), "meal stuck: " + name);
        ConservationAcceptance.require(!who.isUsingItem() && who.getMainHandItem().isEmpty(), "visual food remained");
        ConservationAcceptance.require(hunger.value() >= 7 && who.bag().countItem(food) == 1, "wrong food debit: " + name);
        meal.end(who);
        System.out.println("CI_BORN_MEAL_OK " + name + " ticks=" + ticks + " satiety=" + hunger.value());
    }
}
