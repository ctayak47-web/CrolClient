package crolclient.client.module.setting;

import com.google.gson.JsonElement;
import java.util.function.BooleanSupplier;

public abstract class Setting<T> {
	public final String name;
	protected final T defaultValue;
	protected T value;
	private BooleanSupplier visibility = () -> true;

	protected Setting(String name, T defaultValue) {
		this.name = name;
		this.defaultValue = defaultValue;
		this.value = defaultValue;
	}

	public T get() { return value; }
	public void set(T value) { this.value = value; }
	public void reset() { this.value = defaultValue; }

	public void setVisibility(BooleanSupplier visibility) {
		this.visibility = visibility != null ? visibility : () -> true;
	}

	public boolean isVisible() {
		return visibility.getAsBoolean();
	}

	public abstract JsonElement toJson();
	public abstract void fromJson(JsonElement element);
}
