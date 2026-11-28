package net.nightfall.client.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

public class NumberSetting extends Setting<Double> {
	private final double min;
	private final double max;
	private final double step;
	private final String suffix;

	public NumberSetting(String name, String description, double defaultValue, double min, double max, double step) {
		this(name, description, defaultValue, min, max, step, "");
	}

	public NumberSetting(String name, String description, double defaultValue, double min, double max, double step, String suffix) {
		super(name, description, defaultValue);
		this.min = min;
		this.max = max;
		this.step = step;
		this.suffix = suffix == null ? "" : suffix;
	}

	public double getMin() {
		return min;
	}

	public double getMax() {
		return max;
	}

	public double getStep() {
		return step;
	}

	public String getSuffix() {
		return suffix;
	}

	public int getInt() {
		return (int) Math.round(get());
	}

	public float getFloat() {
		return get().floatValue();
	}

	@Override
	public void set(Double val) {
		double clamped = Math.max(min, Math.min(max, val));
		if (step > 0) {
			clamped = Math.round(clamped / step) * step;
			clamped = Math.max(min, Math.min(max, clamped));
		}
		super.set(clamped);
	}

	public String formatValue() {
		String raw;
		if (step >= 1.0) {
			raw = String.valueOf((int) Math.round(get()));
		} else if (step >= 0.1) {
			raw = String.format(java.util.Locale.ROOT, "%.1f", get());
		} else {
			raw = String.format(java.util.Locale.ROOT, "%.2f", get());
		}
		return suffix.isEmpty() ? raw : raw + suffix;
	}

	@Override
	public JsonElement toJson() {
		return new JsonPrimitive(get());
	}

	@Override
	public void fromJson(JsonElement element) {
		if (element != null && element.isJsonPrimitive() && element.getAsJsonPrimitive().isNumber()) {
			set(element.getAsDouble());
		}
	}
}
