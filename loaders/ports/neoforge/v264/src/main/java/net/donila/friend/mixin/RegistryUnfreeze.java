package net.donila.friend.mixin;

import net.minecraft.core.MappedRegistry;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** NeoForge 26.4 made its registry opening hook protected. Retain the loaded tags. */
@Mixin(MappedRegistry.class)
public interface RegistryUnfreeze {
    @Invoker(value = "unfreeze", remap = false)
    void mcfriend$unfreeze(boolean clearTags);
}
