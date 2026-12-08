package teluri.mods.jlrays.util;

import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.chunk.DataLayer;
import org.joml.Vector3i;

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
        return blockToSectionIndex(BlockPos.getX(blockpos), BlockPos.getY(blockpos), BlockPos.getZ(blockpos));
    }

    public static int blockToSectionIndex(Vector3i xyz) {
        return blockToSectionIndex(xyz.x, xyz.y, xyz.z);
    }

    public static int blockToSectionIndex(int x, int y, int z) {
        x = SectionPos.sectionRelative(x);
        y = SectionPos.sectionRelative(y);
        z = SectionPos.sectionRelative(z);
        return DataLayer.getIndex(x, y, z);
    }

}
