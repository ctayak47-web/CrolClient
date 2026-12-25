package crolclient.client.module.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

public class StringSetting extends Setting<String> {
	public StringSetting(String name, String defaultValue) {
		super(name, defaultValue == null ? "" : defaultValue);
	}

	@Override
	public JsonElement toJson() { return new JsonPrimitive(value == null ? "" : value); }

	@Override
	public void fromJson(JsonElement element) {
		if (element != null && element.isJsonPrimitive()) {
			value = element.getAsString();
		}
	}
}
