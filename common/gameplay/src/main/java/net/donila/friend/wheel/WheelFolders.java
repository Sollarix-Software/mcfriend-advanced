package net.donila.friend.wheel;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

final class WheelFolders {
    private WheelFolders() {}

    static List<WheelShow.Answer> inFolder(List<WheelShow.Answer> all, String folder) {
        List<WheelShow.Answer> circle = new ArrayList<>();
        Set<String> already = new HashSet<>();
        String began = folder.isEmpty() ? "" : folder + "/";

        for (WheelShow.Answer o : all) {
            if (o.folder().equals(folder)) {
                circle.add(o);
            } else if (o.folder().startsWith(began) && o.folder().length() > began.length()) {
                int end = o.folder().indexOf('/', began.length());
                String path = end < 0 ? o.folder() : o.folder().substring(0, end);
                if (already.add(path)) {
                    circle.add(new WheelShow.Answer(WheelShow.FOLDER + path, path.substring(began.length()), true, "", folder));
                }
            }
        }

        return circle;
    }

    static String nameFolder(String folder) {
        return folder.substring(folder.lastIndexOf('/') + 1);
    }

    static String higher(String folder) {
        int i = folder.lastIndexOf('/');
        return i < 0 ? "" : folder.substring(0, i);
    }

}
