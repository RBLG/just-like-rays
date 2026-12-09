package teluri.mods.jlrays.modes.sdf;

import net.minecraft.nbt.CompoundTag;
import teluri.mods.jlrays.modes.base.AbsDataLayer;
import teluri.mods.jlrays.modes.sdo.SdoDataLayer;
import teluri.mods.jlrays.util.ToneMapperHelper;

import java.util.Arrays;

import static teluri.mods.jlrays.modes.base.ILightingMode.BLOCK_LIGHT_JLR;
import static teluri.mods.jlrays.modes.base.ILightingMode.BLOCK_LIGHT_VANILLA;

public class SdfDataLayer extends SdoDataLayer {

    public static final int DATALAYER_SIZE = AbsDataLayer.HALF_SIZE + AbsDataLayer.SECTION_BLOCK_COUNT;
    public static final int CUTOFF = AbsDataLayer.SECTION_BLOCK_COUNT;

    public SdfDataLayer() {
        this(0);
    }

    public SdfDataLayer(int defaultvalue) {
        super(defaultvalue);
    }

    public SdfDataLayer(byte[] ndata) {
        super(ndata);
    }


    @Override
    public SdfDataLayer copy() {
        return this.data == null ? new SdfDataLayer(this.defaultValue) : new SdfDataLayer((byte[]) this.data.clone());
    }

    @Override
    public int getExpectedSize() {
        return DATALAYER_SIZE;
    }

    @Override
    public void write(CompoundTag tag) {
        byte[] data = this.getData();
        byte[] jlrdata = Arrays.copyOfRange(data, 0, CUTOFF);
        byte[] vandata = Arrays.copyOfRange(data, CUTOFF, DATALAYER_SIZE);
        tag.putByteArray(BLOCK_LIGHT_JLR, jlrdata);
        tag.putByteArray(BLOCK_LIGHT_VANILLA, vandata);
    }

    @Override
    public int get(int index) {
        if (isEmpty()) {
            return defaultValue;
        }
        int valuejlr = (int) ToneMapperHelper.clamp(Get(index) * (1 >> 0));
        int valuevan = 0; //TODO
        return Math.max(valuejlr, valuevan);
    }

    public int getSecondary(int index) {
        if (this.data == null) {
            return this.defaultValue;
        } else {
            int bindex = getByteIndex(index) + CUTOFF;
            int nindex = getNibbleIndex(index);
            return this.data[bindex] >> 4 * nindex & 15;
        }
    }

    protected void setSecondary(int index, int value) {
        byte[] data = this.getData();
        int bindex = getByteIndex(index) + CUTOFF;
        int nindex = getNibbleIndex(index);
        int k = ~(15 << 4 * nindex);
        int l = (value & 15) << 4 * nindex;
        data[bindex] = (byte) (data[bindex] & k | l);
    }
}
