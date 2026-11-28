package teluri.mods.jlrays.mixin;

import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import net.minecraft.world.level.chunk.storage.SerializableChunkData.SectionData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.chunk.DataLayer;
import net.minecraft.world.level.chunk.storage.SerializableChunkData;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import teluri.mods.jlrays.config.JlrConfig;
import teluri.mods.jlrays.data.AbsDataLayer;

/**
 * modifies the chunk serialization/deserialization logic to handle jlr data
 * @author RBLG
 * @since
 */
@Mixin(SerializableChunkData.class)
public class ChunkSerializerMixin {

    /**
     * remove vanilla dataLayer initialization
     */
    @WrapOperation(method = "parse*", at = @At(value = "NEW", ordinal = 0, target = "([B)Lnet/minecraft/world/level/chunk/DataLayer;"))
    static private DataLayer removeVanilla(byte[] jlrdata, Operation<DataLayer> original, @Local(ordinal = 2) CompoundTag compoundTag3) {
        return null;
    }

    /**
     * initialize datalayer after the above mixin removed the vanilla init
     */
    @Inject(method = "parse", at = @At(value = "NEW", //
            target = "(ILnet/minecraft/world/level/chunk/LevelChunkSection;" +
                    "Lnet/minecraft/world/level/chunk/DataLayer;" +
                    "Lnet/minecraft/world/level/chunk/DataLayer;)" +
                    "Lnet/minecraft/world/level/chunk/storage/SerializableChunkData$SectionData;"//
    ))
    static private void parseDl(CallbackInfo ci, @Local(ordinal = 0) LocalRef<DataLayer> datalayer, @Local(ordinal = 2) CompoundTag compoundTag3) {
        datalayer.set(JlrConfig.get().lightingMode.createDataLayer(compoundTag3));
    }

    @WrapOperation(method = "write*", at = @At(value = "INVOKE", ordinal = 0,
            target = "Lnet/minecraft/nbt/CompoundTag;putByteArray(Ljava/lang/String;[B)V"
    ))
    static private void writeDl(DataLayer datalayer, Operation<byte[]> original, @Local(ordinal = 1) CompoundTag compoundTag2, @Local SectionData sectionData) {
        if (datalayer instanceof AbsDataLayer) {
            ((AbsDataLayer) datalayer).write(compoundTag2);
        } else {
            original.call(datalayer);
        }
    }

}
