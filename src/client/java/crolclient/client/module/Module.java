package crolclient.client.module;

import crolclient.client.anim.AnimatedRow;
import crolclient.client.anim.ToastManager;
import crolclient.client.audio.SoundManager;
import crolclient.client.bind.Bind;
import crolclient.client.config.ConfigManager;
import crolclient.client.module.setting.Setting;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import net.minecraft.client.Minecraft;

public abstract class Module {
	public final String name;
	public final String description;
	public final Category category;
	public final List<Setting<?>> settings = new ArrayList<>();
	public final Bind bind = new Bind();
	public boolean enabled;
	public boolean expanded;
	public float toggleAnim;
	public float expandAnim;
	public final AnimatedRow rowAnim = new AnimatedRow();

	protected final Minecraft mc = Minecraft.getInstance();

	protected Module(String name, String description, Category category) {
		this.name = name;
		this.description = description;
		this.category = category;
		this.enabled = defaultEnabled();
		this.toggleAnim = this.enabled ? 1f : 0f;
	}

	protected Module(String name, String description, Category category, boolean enabled) {
		this(name, description, category);
		this.enabled = enabled;
		this.toggleAnim = enabled ? 1f : 0f;
	}

	protected boolean defaultEnabled() {
		return false;
	}

	protected final <S extends Setting<?>> S add(S setting) {
		settings.add(setting);
		return setting;
	}

	protected final <S extends Setting<?>> S add(S setting, BooleanSupplier visibility) {
		setting.setVisibility(visibility);
		settings.add(setting);
		return setting;
	}

	public final void toggle() {
		setEnabled(!enabled);
	}

	public final void setEnabled(boolean value) {
		if (this.enabled == value) {
			return;
		}
		this.enabled = value;
		if (value) {
			onEnable();
			SoundManager.play(SoundManager.ENABLE);
			ToastManager.show(ToastManager.Type.ENABLE, name, "Enabled", 1800L);
		} else {
			onDisable();
			SoundManager.play(SoundManager.DISABLE);
			ToastManager.show(ToastManager.Type.DISABLE, name, "Disabled", 1800L);
		}
		ConfigManager.markDirty();
	}

	public final void setExpanded(boolean value) {
		if (this.expanded != value) {
			this.expanded = value;
			SoundManager.play(value ? SoundManager.SETTINGS_OPEN : SoundManager.SETTINGS_CLOSE, 1.0f);
		}
	}

	protected void onEnable() {}
	protected void onDisable() {}
	public void onTick() {}
}
