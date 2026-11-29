package teluri.mods.jlrays.util;

import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.chunk.DataLayer;

import java.util.function.Consumer;

public class MiscHelper {

    public static <T> T using(T obj, Consumer<T> cons) {
        cons.accept(obj);
        return obj;
    }

    public static byte[] tryGetBytes(CompoundTag tag, String key) {
        return (tag.contains(key)) ? tag.getByteArray(key) : null;
    }

    public static int packedBlockToSectionIndex(long blockpos) {
        int x = SectionPos.sectionRelative(BlockPos.getX(blockpos));
        int y = SectionPos.sectionRelative(BlockPos.getY(blockpos));
        int z = SectionPos.sectionRelative(BlockPos.getZ(blockpos));
        return DataLayer.getIndex(x, y, z);
    }

}
