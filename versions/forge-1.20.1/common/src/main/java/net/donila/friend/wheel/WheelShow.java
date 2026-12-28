package net.donila.friend.wheel;


import net.donila.friend.platform.Network;
import java.util.ArrayList;
import java.util.List;
import net.donila.friend.McFriend;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
public record WheelShow(String question, List<WheelShow.Answer> answer, long bed) implements Network.Payload {
    public static final String FOLDER = "папка:";
    public static final ResourceLocation ID = McFriend.id("wheel_show");
    public static List<WheelShow.Answer> inFolder(List<WheelShow.Answer> all, String folder) {
        return WheelFolders.inFolder(all, folder);
    }

    public static String nameFolder(String folder) {
        return WheelFolders.nameFolder(folder);
    }

    public static String higher(String folder) {
        return WheelFolders.higher(folder);
    }

    public ResourceLocation id() {
        return ID;
    }

    public void write(FriendlyByteBuf buf) {
        buf.writeUtf(this.question);
        buf.writeVarInt(this.answer.size());

        for (WheelShow.Answer o : this.answer) {
            buf.writeUtf(o.id());
            buf.writeUtf(o.text());
            buf.writeBoolean(o.may());
            buf.writeUtf(o.whySo());
            buf.writeUtf(o.folder());
        }

        buf.writeLong(this.bed);
    }

    public static WheelShow read(FriendlyByteBuf buf) {
        String question = buf.readUtf();
        int n = buf.readVarInt();
        List<WheelShow.Answer> answer = new ArrayList<>(n);

        for (int i = 0; i < n; i++) {
            answer.add(new WheelShow.Answer(buf.readUtf(), buf.readUtf(), buf.readBoolean(), buf.readUtf(), buf.readUtf()));
        }

        return new WheelShow(question, answer, buf.readLong());
    }

    public record Answer(String id, String text, boolean may, String whySo, String folder) {
        public Answer(String id, String text, boolean may, String whySo) {
            this(id, text, may, whySo, "");
        }

        public boolean folderWhether() {
            return this.id.startsWith("папка:");
        }

        public String opens() {
            return this.id.substring("папка:".length());
        }
    }
}
