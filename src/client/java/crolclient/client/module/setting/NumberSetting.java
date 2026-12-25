package crolclient.client.module.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

public class NumberSetting extends Setting<Double> {
	public final double min;
	public final double max;
	public final double step;
	public final String suffix;

	public NumberSetting(String name, double defaultValue, double min, double max, double step) {
		this(name, defaultValue, min, max, step, "");
	}

	public NumberSetting(String name, double defaultValue, double min, double max, double step, String suffix) {
		super(name, defaultValue);
		this.min = min;
		this.max = max;
		this.step = step;
		this.suffix = suffix == null ? "" : suffix;
	}

	public float getFloat() { return value.floatValue(); }
	public int getInt() { return (int) Math.round(value); }

	public void setDouble(double v) {
		double clamped = Math.max(min, Math.min(max, v));
		if (step > 0) {
			clamped = Math.round(clamped / step) * step;
		}
		value = Math.max(min, Math.min(max, clamped));
	}

	public float normalized() {
		return max <= min ? 0f : (float) ((value - min) / (max - min));
	}

	public String formatted() {
		if (step >= 1.0) return getInt() + suffix;
		if (step >= 0.1) return String.format(java.util.Locale.ROOT, "%.1f%s", value, suffix);
		return String.format(java.util.Locale.ROOT, "%.2f%s", value, suffix);
	}

	@Override
	public JsonElement toJson() { return new JsonPrimitive(value); }

	@Override
	public void fromJson(JsonElement element) {
		if (element != null && element.isJsonPrimitive()) {
			setDouble(element.getAsDouble());
		}
	}
}
