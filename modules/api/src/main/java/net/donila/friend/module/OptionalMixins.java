package net.donila.friend.module;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;
import org.spongepowered.asm.service.MixinService;

/** Select optional targets before Mixin attempts to resolve their classes. */
public final class OptionalMixins implements IMixinConfigPlugin {
    @Override
    public List<String> getMixins() {
        for (String handler : Arrays.asList("carry", "handler")) {
            String type = "tschipp.carryon.common." + handler + ".PickupHandler";
            try {
                MixinService.getService().getBytecodeProvider().getClassNode(type);
                return Arrays.asList("CarryOnPickup", "CarryOnCapture");
            } catch (ClassNotFoundException absent) {
                // Carry On uses different packages on the legacy and modern ports.
            } catch (java.io.IOException failure) {
                throw new IllegalStateException("Cannot read " + type, failure);
            }
        }
        return Collections.emptyList();
    }

    @Override public void onLoad(String mixinPackage) {}
    @Override public String getRefMapperConfig() { return null; }
    @Override public boolean shouldApplyMixin(String target, String mixin) { return true; }
    @Override public void acceptTargets(Set<String> mine, Set<String> others) {}
    @Override public void preApply(String target, ClassNode node, String name, IMixinInfo info) {}
    @Override public void postApply(String target, ClassNode node, String name, IMixinInfo info) {}
}
