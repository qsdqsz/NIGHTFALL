package net.nightfall.client.setting;

import com.google.gson.JsonElement;

import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

public abstract class Setting<T> {
	private final String name;
	private final String description;
	private final T defaultValue;
	protected T value;
	private BooleanSupplier visibleWhen = () -> true;
	private Consumer<T> onChange;

	protected Setting(String name, String description, T defaultValue) {
		this.name = name;
		this.description = description;
		this.defaultValue = defaultValue;
		this.value = defaultValue;
	}

	public String getName() {
		return name;
	}

	public String getDescription() {
		return description;
	}

	public T getDefaultValue() {
		return defaultValue;
	}

	public T get() {
		return value;
	}

	public void set(T value) {
		this.value = value;
		if (onChange != null) {
			onChange.accept(value);
		}
	}

	public void reset() {
		set(defaultValue);
	}

	public boolean isVisible() {
		return visibleWhen.getAsBoolean();
	}

	public Setting<T> visible(BooleanSupplier visibleWhen) {
		this.visibleWhen = visibleWhen;
		return this;
	}

	public Setting<T> onChange(Consumer<T> onChange) {
		this.onChange = onChange;
		return this;
	}

	public abstract JsonElement toJson();

	public abstract void fromJson(JsonElement element);
}
