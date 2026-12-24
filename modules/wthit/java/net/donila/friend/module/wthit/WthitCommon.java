package net.donila.friend.module.wthit;

import mcp.mobius.waila.api.ICommonRegistrar;
import mcp.mobius.waila.api.IDataProvider;
import mcp.mobius.waila.api.IDataWriter;
import mcp.mobius.waila.api.IPluginConfig;
import mcp.mobius.waila.api.IServerAccessor;
import mcp.mobius.waila.api.IWailaCommonPlugin;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.tooltip.CompanionTooltip;
import net.minecraft.resources.ResourceLocation;

/** Loaded only by WTHIT through {@code waila_plugins.json}. */
public final class WthitCommon implements IWailaCommonPlugin {
    public static final ResourceLocation ID = McFriend.id("companion");

    @Override
    public void register(ICommonRegistrar registrar) {
        registrar.syncedConfig(ID, true, false);
        registrar.entityData((IDataProvider<BoryaEntity>) WthitCommon::append, BoryaEntity.class);
    }

    private static void append(IDataWriter data, IServerAccessor<BoryaEntity> accessor, IPluginConfig config) {
        CompanionTooltip.write(data.raw(), accessor.getTarget(), accessor.getPlayer(), CompanionTooltip.WTHIT);
    }
}
