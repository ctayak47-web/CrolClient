package crolclient.client.module.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

public class ColorSetting extends Setting<Integer> {
	public ColorSetting(String name, int defaultRgb) {
		super(name, defaultRgb & 0xFFFFFF);
	}

	public int getRgb() { return value & 0xFFFFFF; }
	public int getArgb(float alpha) {
		int a = Math.max(0, Math.min(255, Math.round(alpha * 255f)));
		return (a << 24) | getRgb();
	}

	public String hex() {
		return String.format("#%06X", getRgb());
	}

	public void cyclePreset() {
		int[] presets = {0x1F4A37, 0x3D6E56, 0x4E8AA3, 0x56677D, 0x3E62B5, 0xF2F5F3, 0xC89B6E, 0xB85D6E};
		int cur = getRgb();
		for (int i = 0; i < presets.length; i++) {
			if (presets[i] == cur) {
				value = presets[(i + 1) % presets.length];
				return;
			}
		}
		value = presets[0];
	}

	@Override
	public JsonElement toJson() { return new JsonPrimitive(getRgb()); }

	@Override
	public void fromJson(JsonElement element) {
		if (element != null && element.isJsonPrimitive()) {
			value = element.getAsInt() & 0xFFFFFF;
		}
	}
}
