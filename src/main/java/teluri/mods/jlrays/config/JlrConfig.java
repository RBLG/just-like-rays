package teluri.mods.jlrays.config;

import teluri.mods.jlrays.modes.base.ILightingMode;
import teluri.mods.jlrays.modes.sdo.SdoMode;

/**
 * general config for the light engine
 *
 * @author RBLG
 * @since v0.2.0
 */
public class JlrConfig {
    /**
     * Config singleton
     */
    private static JlrConfig config = new JlrConfig();

    /**
     * @return the config singleton
     */
    public static JlrConfig get() {
        return config;
    }

    /**
     * light simulation mode
     * <br/>  SdoMode : Simple Direct Only, simulate a single light bounce
     * <br/> SdffMode : Simple Direct + Floodfill Fallback TODO
     * <br/> SdfbMode : Simple Direct + Floodfill for fallback and Bounce TODO
     * <br/>  FdoMode : Face Direct Only, SDO but with FBGBV output, x6 the memory need TODO?
     * <br/> + TODO FDFF?,FDFB,Fo?
     */
    public ILightingMode lightingMode = new SdoMode();

    /***
     * distance multiplier for light falloff
     */
    public float distanceRatio = 0.15f;

    /**
     * flat malus on light level value (pre rounding). allow values to hit 0 and so have a finite range
     */
    public final float minimumValue = 0.5f;
}
