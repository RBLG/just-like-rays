package teluri.mods.jlrays.light;

import net.minecraft.world.level.chunk.LightChunkGetter;
import org.joml.Vector3i;
import teluri.mods.jlrays.config.JlrConfig;
import teluri.mods.jlrays.config.blocks.BlockConfig;
import teluri.mods.jlrays.modes.sdo.SdoLightSectionStorage;

public class LightLevelCalculator {

    public final float distanceRatio;
    public final float correctedMinimumValue;
    public final float rangeEdgeNumber;
    public final int maxRange;
    public final float minValCorrector2;


    public LightLevelCalculator() {
        JlrConfig config = JlrConfig.get();

        distanceRatio = config.distanceRatio;
        correctedMinimumValue = config.minimumValue;
        minValCorrector2 = 15.001f / (15 - correctedMinimumValue); // so that the top value actually equals 15
        rangeEdgeNumber = 1 / (correctedMinimumValue * distanceRatio);
        maxRange = getRange(BlockConfig.LazyGet().maxEmission);
    }

    /**
     * get the light update change value without actually applying it
     */
    public int getLightLevelChange(Vector3i source, Vector3i xyz, float ovisi, float nvisi, int oldemit, int newemit) {
        float distinv = 1 / Math.max(1, 1 - distanceRatio + source.distanceSquared(xyz) * distanceRatio);

        int oldlevel = calculateLightLevel(ovisi, distinv, oldemit);
        int newlevel = calculateLightLevel(nvisi, distinv, newemit);

        return -oldlevel + newlevel;
    }

    public int calculateLightLevel(float visi, float distinv, int emit) {
        return emit == 0 || visi == 0 ? 0 : Math.clamp((int) ((visi * distinv * emit - correctedMinimumValue) * minValCorrector2), 0, emit);
    }

    /**
     * get the max range impacted by a source of given emission intensity
     */
    public int getRange(float emit) {
        return (int) Math.ceil(Math.sqrt(getRangeSquared(emit)));
    }

    /**
     * get the square of the max range impacted by a source of given emission intensity
     */
    public float getRangeSquared(float emit) {
        return (emit - correctedMinimumValue) * rangeEdgeNumber;
    }
}
