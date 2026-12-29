package net.donila.friend.skills;

import net.donila.friend.RegistrationProbe;
import net.donila.friend.client.PreviewProbe;
import net.donila.friend.client.skills.SkillPlatformProbe;
import net.donila.friend.debug.CommandAccessProbe;
import net.donila.friend.entity.ArrivalProbe;
import net.donila.friend.move.ModernMiningAcceptance;

/** Run after the shared suite initializes vanilla's registries. */
public final class PortAcceptance {
    public static void main(String[] args) throws Exception {
        CompanionAcceptance.main(args);
        ArrivalProbe.verify();
        CommandAccessProbe.verify();
        PacketProbe.verify();
        RegistrationProbe.verify();
        PreviewProbe.verify();
        SkillPlatformProbe.verify();
        ModernMiningAcceptance.verify();
        System.out.println("CI_PORT_BINDINGS_OK " + args[0]);
    }
}
