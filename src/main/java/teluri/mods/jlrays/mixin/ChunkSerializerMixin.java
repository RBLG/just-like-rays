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
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import teluri.mods.jlrays.config.JlrConfig;
import teluri.mods.jlrays.modes.base.AbsDataLayer;

/**
 * modifies the chunk serialization/deserialization logic to handle jlr data
 *
 * @author RBLG
 * @since
 */
@Mixin(SerializableChunkData.class)
public class ChunkSerializerMixin {

    /**
     * remove vanilla dataLayer initialization
     */
    @WrapOperation(method = "parse*", at = @At(value = "NEW", ordinal = 0, target = "([B)Lnet/minecraft/world/level/chunk/DataLayer;"))
    static private DataLayer removeVanilla(byte[] data, Operation<DataLayer> original) {
        return null;
    }

    /**
     * initialize dataLayer after the above mixin removed the vanilla init
     */
    @Inject(method = "parse", at = @At(value = "NEW", //
            target = "(ILnet/minecraft/world/level/chunk/LevelChunkSection;" +
                    "Lnet/minecraft/world/level/chunk/DataLayer;" +
                    "Lnet/minecraft/world/level/chunk/DataLayer;)" +
                    "Lnet/minecraft/world/level/chunk/storage/SerializableChunkData$SectionData;"//
    ))
    static private void parseDl(CallbackInfoReturnable<SerializableChunkData> ci, @Local(ordinal = 0) LocalRef<DataLayer> dataLayer, @Local(ordinal = 3) CompoundTag tag) {
        dataLayer.set(JlrConfig.get().lightingMode.createDataLayer(tag));
    }

    @WrapOperation(method = "write*", at = @At(value = "INVOKE", ordinal = 0,
            target = "Lnet/minecraft/nbt/CompoundTag;putByteArray(Ljava/lang/String;[B)V"
    ))
    static private void writeDl(CompoundTag tag, String key, byte[] data, Operation<Void> original, @Local SectionData sectionData) {
        var datalayer = sectionData.blockLight;
        if (datalayer == null) {
        } else if (datalayer instanceof AbsDataLayer) {
            ((AbsDataLayer) datalayer).write(tag);
        } else {
            original.call(tag, key, data);
        }
    }

}
