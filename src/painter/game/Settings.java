package painter.game;

import java.io.IOException;
import org.openpatch.scratch.Window;
import org.openpatch.scratch.save.SaveData;

/** Audio, display, language and painting controls, kept between games beside the gallery. */
public final class Settings {

  /** The save file's content. Public fields: SaveData writes them as JSON. */
  public static class Data {
    /** 0 to 100. */
    public double music = 100;
    /** 0 to 100. */
    public double sounds = 100;
    public boolean fullScreen;
    public boolean autoPaint;
    /** "en", "de", or "" for the system's language. */
    public String language = "";
  }

  private final SaveData<Data> saves;
  private final Data data;

  private Settings(SaveData<Data> saves, Data data) {
    this.saves = saves;
    this.data = data;
  }

  public static Settings load() {
    SaveData<Data> saves = new SaveData<>("painter.game", "settings", Data.class);
    Data data;
    try {
      data = saves.loadOrDefault(Data::new);
    } catch (IOException e) {
      System.err.println("The settings could not be read, using the defaults: " + e.getMessage());
      data = new Data();
    }
    return new Settings(saves, data);
  }

  public double music() {
    return this.data.music;
  }

  public double sounds() {
    return this.data.sounds;
  }

  public boolean autoPaint() {
    return this.data.autoPaint;
  }

  public void setAutoPaint(boolean autoPaint) {
    this.data.autoPaint = autoPaint;
  }

  public boolean fullScreen() {
    return this.data.fullScreen;
  }

  /** The language in use, "en" or "de" (the system's one until the player picks). */
  public String language() {
    return painter.core.Lang.language();
  }

  /** Switches the language; screens built afterwards speak it. */
  public void setLanguage(String language) {
    this.data.language = language;
    painter.core.Lang.use(language);
  }

  public void setMusic(double volume) {
    this.data.music = clamp(volume);
    Window window = Window.getInstance();
    if (window != null) {
      window.setMusicVolume(this.data.music);
    }
  }

  public void setSounds(double volume) {
    this.data.sounds = clamp(volume);
    Window window = Window.getInstance();
    if (window != null) {
      window.setSoundVolume(this.data.sounds);
    }
  }

  public void setFullScreen(boolean fullScreen) {
    this.data.fullScreen = fullScreen;
    Window window = Window.getInstance();
    if (window != null && window.isFullScreen() != fullScreen) {
      window.setFullScreen(fullScreen);
    }
  }

  /** Puts the language into effect; call it before the first screen is built. */
  public void applyLanguage() {
    painter.core.Lang.use(this.data.language);
  }

  /** Puts the volumes into effect; call it once the window is open. */
  public void apply(Window window) {
    window.setMusicVolume(this.data.music);
    window.setSoundVolume(this.data.sounds);
  }

  public void save() {
    try {
      this.saves.save(this.data);
    } catch (IOException e) {
      System.err.println("The settings could not be saved: " + e.getMessage());
    }
  }

  private static double clamp(double volume) {
    return Math.max(0, Math.min(100, volume));
  }
}
