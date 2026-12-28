/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.wheel;

import java.util.ArrayList;
import java.util.List;
import net.donila.friend.McFriend;
import net.minecraft.network.PacketByteBuf;
import net.donila.friend.net.PacketCodec;
import net.donila.friend.net.CustomPayload;

public record WheelShow(String question, List<Answer> answer, long bed) implements CustomPayload
{
    public static final String FOLDER = "папка:";
    public static final CustomPayload.Id<WheelShow> TYPE = new CustomPayload.Id(McFriend.id("wheel_show"));
    public static final PacketCodec<PacketByteBuf, WheelShow> CODEC = CustomPayload.codecOf(WheelShow::write, WheelShow::read);

    public static List<Answer> inFolder(List<Answer> all, String folder) {
        return WheelFolders.inFolder(all, folder);
    }

    public static String nameFolder(String folder) {
        return WheelFolders.nameFolder(folder);
    }

    public static String higher(String folder) {
        return WheelFolders.higher(folder);
    }

    public CustomPayload.Id<? extends CustomPayload> getId() {
        return TYPE;
    }

    private void write(PacketByteBuf buf) {
        buf.writeString(this.question);
        buf.writeVarInt(this.answer.size());
        for (Answer o : this.answer) {
            buf.writeString(o.id());
            buf.writeString(o.text());
            buf.writeBoolean(o.may());
            buf.writeString(o.whySo());
            buf.writeString(o.folder());
        }
        buf.writeLong(this.bed);
    }

    private static WheelShow read(PacketByteBuf buf) {
        String question = buf.readString(32767);
        int n = buf.readVarInt();
        ArrayList<Answer> answer = new ArrayList<Answer>(n);
        for (int i = 0; i < n; ++i) {
            answer.add(new Answer(buf.readString(32767), buf.readString(32767), buf.readBoolean(), buf.readString(32767), buf.readString(32767)));
        }
        return new WheelShow(question, answer, buf.readLong());
    }

    public record Answer(String id, String text, boolean may, String whySo, String folder) {
        public Answer(String id, String text, boolean may, String whySo) {
            this(id, text, may, whySo, "");
        }

        public boolean folderWhether() {
            return this.id.startsWith(WheelShow.FOLDER);
        }

        public String opens() {
            return this.id.substring(WheelShow.FOLDER.length());
        }
    }
}
