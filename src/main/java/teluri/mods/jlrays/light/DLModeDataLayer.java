package teluri.mods.jlrays.light;

import teluri.mods.jlrays.config.IDepthHandler;

/**
 * DataLayer implementation for the direct lighting only mode
 * 
 * @author RBLG
 * @since v0.3.0
 */
public class DLModeDataLayer extends DynDataLayer {

	/**
	 * instantiate empty
	 */
	public DLModeDataLayer() {
		super();
	}

	/**
	 * instantiate empty with a default value
	 * 
	 * @param defaultvalue
	 */
	public DLModeDataLayer(int defaultvalue) {
		super(defaultvalue);
	}

	/**
	 * instantiate with existing data
	 * 
	 * @param ndata
	 */
	public DLModeDataLayer(byte[] ndata) {
		super(ndata);
	}

	@Override
	public DLModeDataLayer copy() {
		return this.data == null ? new DLModeDataLayer(this.defaultValue) : new DLModeDataLayer((byte[]) this.data.clone());
	}

	@Override
	public int getDyn(int index) {
		return data[index] & 0xFF;
	}

	@Override
	public void setDyn(int index, int value) {
		data[index] = (byte) Math.clamp(value, 0, 0xFF);
	}

	public static class ByteDataLayerFactory implements IDepthHandler {

		@Override
		public DynDataLayer createDataLayer() {
			return new DLModeDataLayer();
		}

		@Override
		public DynDataLayer createDataLayer(byte[] data) {
			return new DLModeDataLayer(data);
		}

		@Override
		public DynDataLayer createDataLayer(int defaultval) {
			return new DLModeDataLayer(defaultval);
		}

		@Override
		public int getNibbleCount() {
			return 2;
		}
	}

	@Override
	protected int getNibbleCount() {
		return 2;
	}
}
