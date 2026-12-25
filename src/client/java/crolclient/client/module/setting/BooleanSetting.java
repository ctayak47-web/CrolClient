package crolclient.client.module.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

public class BooleanSetting extends Setting<Boolean> {
	public float anim;

	public BooleanSetting(String name, boolean defaultValue) {
		super(name, defaultValue);
		this.anim = defaultValue ? 1f : 0f;
	}

	public boolean isEnabled() { return Boolean.TRUE.equals(value); }
	public void toggle() { value = !isEnabled(); }

	@Override
	public JsonElement toJson() { return new JsonPrimitive(isEnabled()); }

	@Override
	public void fromJson(JsonElement element) {
		if (element != null && element.isJsonPrimitive()) {
			value = element.getAsBoolean();
			anim = value ? 1f : 0f;
		}
	}
}
