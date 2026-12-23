package net.donila.friend.module.jade;

import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.tooltip.CompanionTooltip;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import snownee.jade.api.EntityAccessor;
import snownee.jade.api.IEntityComponentProvider;
import snownee.jade.api.IServerDataProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.IWailaClientRegistration;
import snownee.jade.api.IWailaCommonRegistration;
import snownee.jade.api.IWailaPlugin;
import snownee.jade.api.config.IPluginConfig;

/** Loaded only by Jade. McFriend's main entrypoint never references this class. */
public class JadePlugin implements IWailaPlugin {
    static final ResourceLocation ID = McFriend.id("companion");

    @Override
    public void register(IWailaCommonRegistration registration) {
        registration.registerEntityDataProvider(Server.INSTANCE, BoryaEntity.class);
    }

    @Override
    public void registerClient(IWailaClientRegistration registration) {
        registration.registerEntityComponent(Client.INSTANCE, BoryaEntity.class);
    }

    private enum Server implements IServerDataProvider<EntityAccessor> {
        INSTANCE;

        @Override
        public ResourceLocation getUid() {
            return ID;
        }

        @Override
        public void appendServerData(CompoundTag data, EntityAccessor accessor) {
            if (accessor.getEntity() instanceof BoryaEntity who) {
                CompanionTooltip.write(data, who, accessor.getPlayer(), CompanionTooltip.JADE);
            }
        }
    }

    private enum Client implements IEntityComponentProvider {
        INSTANCE;

        @Override
        public ResourceLocation getUid() {
            return ID;
        }

        @Override
        public void appendTooltip(ITooltip tooltip, EntityAccessor accessor, IPluginConfig config) {
            if (accessor.getEntity() instanceof BoryaEntity who) {
                CompanionTooltip.lines(accessor.getServerData(), who, accessor.getPlayer()).forEach(tooltip::add);
            }
        }
    }
}
