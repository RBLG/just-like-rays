package teluri.mods.jlrays.util;

import net.minecraft.nbt.CompoundTag;

import java.util.function.Consumer;

public class MiscHelper {

	public static <T> T using(T obj, Consumer<T> cons) {
		cons.accept(obj);
		return obj;
	}

	public static byte[] tryGetBytes(CompoundTag tag, String key){
		return (tag.contains(key)) ? tag.getByteArray(key) : null;
	}

}
