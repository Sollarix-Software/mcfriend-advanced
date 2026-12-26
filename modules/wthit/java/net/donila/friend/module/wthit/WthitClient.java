package net.donila.friend.module.wthit;

import mcp.mobius.waila.api.IClientRegistrar;
import mcp.mobius.waila.api.IEntityAccessor;
import mcp.mobius.waila.api.IEntityComponentProvider;
import mcp.mobius.waila.api.IPluginConfig;
import mcp.mobius.waila.api.ITooltip;
import mcp.mobius.waila.api.IWailaClientPlugin;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.tooltip.CompanionTooltip;

public final class WthitClient implements IWailaClientPlugin {
    @Override
    public void register(IClientRegistrar registrar) {
        registrar.body(new IEntityComponentProvider() {
            @Override
            public void appendBody(ITooltip tooltip, IEntityAccessor accessor, IPluginConfig config) {
                if (config.getBoolean(WthitCommon.ID) && accessor.getEntity() instanceof BoryaEntity who) {
                    CompanionTooltip.lines(accessor.getData().raw(), who, accessor.getPlayer()).forEach(tooltip::addLine);
                }
            }
        }, BoryaEntity.class);
    }
}
