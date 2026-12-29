package net.donila.friend.skills;

import net.donila.friend.RegistrationProbe;
import net.donila.friend.client.ClientRenderingProbe;
import net.donila.friend.client.PreviewProbe;
import net.donila.friend.client.skills.SkillPlatformProbe;
import net.donila.friend.debug.CommandAccessProbe;
import net.donila.friend.entity.ArmorProbe;
import net.donila.friend.entity.ArrivalProbe;
import net.donila.friend.okno.WindowFieldsProbe;
import net.donila.friend.task.RecipeEntriesProbe;
import net.donila.friend.task.WorldRulesProbe;
import net.donila.friend.task.TaskBindingsProbe;
import net.donila.friend.move.ModernMiningAcceptance;
import net.donila.friend.move.MiningToolProbe;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;

/** The command proxy can resolve Entity before CommandProbe.register on Java 17. */
public final class PortAcceptance {
    public static void main(String[] args) throws Exception {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        CompanionAcceptance.main(args);
        ArrivalProbe.verify();
        ArmorProbe.verify();
        WorldRulesProbe.verify();
        TaskBindingsProbe.verify();
        RecipeEntriesProbe.verify();
        StoredItemsProbe.verify();
        WindowFieldsProbe.verify();
        ProtocolProbe.verify();
        net.donila.friend.perception.HearingProbe.verify();
        ClientRenderingProbe.verify();
        CommandAccessProbe.verify();
        PacketProbe.verify();
        RegistrationProbe.verify();
        PreviewProbe.verify();
        SkillPlatformProbe.verify();
        ModernMiningAcceptance.verify();
        MiningToolProbe.verify();
        System.out.println("CI_SHARED_RULES_OK " + args[0]);
        System.out.println("CI_PORT_BINDINGS_OK " + args[0]);
    }
}
