package crolclient.client.module.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;
import java.util.Arrays;
import java.util.List;

public class ModeSetting extends Setting<String> {
	public final List<String> modes;

	public ModeSetting(String name, String defaultValue, String... modes) {
		super(name, defaultValue);
		this.modes = Arrays.asList(modes);
	}

	public boolean is(String mode) { return value.equalsIgnoreCase(mode); }

	public void cycle(int dir) {
		if (modes.isEmpty()) return;
		int idx = modes.indexOf(value);
		if (idx < 0) idx = 0;
		idx = (idx + dir + modes.size()) % modes.size();
		value = modes.get(idx);
	}

	@Override
	public JsonElement toJson() { return new JsonPrimitive(value); }

	@Override
	public void fromJson(JsonElement element) {
		if (element != null && element.isJsonPrimitive()) {
			String s = element.getAsString();
			if (modes.contains(s)) value = s;
		}
	}
}
