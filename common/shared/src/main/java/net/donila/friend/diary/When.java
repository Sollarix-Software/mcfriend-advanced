package net.donila.friend.diary;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biome.Precipitation;

public final class When extends DiaryClock {
    private When() {
    }

    public static String word(Level world3, BlockPos where) {
        String timeTo = timeTo(world3.getDayTime());
        String weather = weather(world3, where);
        return weather.isEmpty() ? timeTo : timeTo + ", " + weather;
    }

    static String weather(Level world3, BlockPos where) {
        if (!world3.getLevelData().isRaining()) {
            return "";
        } else {
            Precipitation precipitation = ((Biome)world3.getBiome(where).value()).getPrecipitationAt(where);
            if (precipitation == Precipitation.NONE) {
                return "";
            } else if (precipitation == Precipitation.SNOW) {
                return "снег";
            } else {
                return world3.getLevelData().isThundering() ? "гроза" : "дождь";
            }
        }
    }
}
