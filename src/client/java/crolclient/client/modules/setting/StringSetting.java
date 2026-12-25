package crolclient.client.modules.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

public final class StringSetting extends Setting<String> {
	public final String defaultValue;
	public final int maxLength;

	public StringSetting(String name, String value) {
		this(name, value, 64);
	}

	public StringSetting(String name, String value, int maxLength) {
		super(name, value == null ? "" : value);
		this.defaultValue = this.value;
		this.maxLength = maxLength;
	}

	public void set(String v) {
		String next = v == null ? "" : v;
		if (next.length() > maxLength) {
			next = next.substring(0, maxLength);
		}
		if (!next.equals(value)) {
			value = next;
			changed();
		}
	}

	@Override
	public void reset() {
		set(defaultValue);
	}

	@Override
	public JsonElement serialize() {
		return new JsonPrimitive(value);
	}

	@Override
	public void deserialize(JsonElement element) {
		if (element != null && element.isJsonPrimitive() && element.getAsJsonPrimitive().isString()) {
			set(element.getAsString());
		}
	}
}
