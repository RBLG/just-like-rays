package teluri.mods.jlrays.config;

import teluri.mods.jlrays.light.DlDataLayer;
import teluri.mods.jlrays.light.DynDataLayer;
import teluri.mods.jlrays.light.IntDataLayer;
import teluri.mods.jlrays.light.ShortDataLayer;

public interface IDepthHandler {
	int getNibbleCount();

	DynDataLayer createDataLayer();

	DynDataLayer createDataLayer(int defaultval);

	DynDataLayer createDataLayer(byte[] data);

	default int getDataLayerSize() {
		return getNibbleCount() * 2048;
	}

	public static final IDepthHandler BYTE = new DlDataLayer.ByteDataLayerFactory();
	public static final IDepthHandler SHORT = new ShortDataLayer.ShortDataLayerFactory();
	public static final IDepthHandler INT = new IntDataLayer.IntDataLayerFactory();
	
}
