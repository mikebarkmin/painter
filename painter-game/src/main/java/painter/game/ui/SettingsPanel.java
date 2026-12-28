package painter.game.ui;

import painter.core.Lang;
import java.util.ArrayList;
import java.util.List;
import org.openpatch.scratch.Stage;
import org.openpatch.scratch.Window;
import painter.game.Look;
import painter.game.Session;
import painter.game.Settings;
import painter.game.Sfx;

/**
 * The settings, on any stage: audio, display, language and painting controls. Changes take effect at
 * once and are saved; {@code back} leaves. The title screen and the pause menu both show it.
 */
public final class SettingsPanel {

  private final List<Object> parts = new ArrayList<>();
  private final Button fullScreen;

  /**
   * @param back leaves the settings
   * @param relabel builds the screen again: the language or painting mode changed
   */
  public SettingsPanel(Stage stage, Runnable back, Runnable relabel) {
    Settings settings = Session.settings;
    this.add(stage, new Panel("panel", 0, 0, 540, 480));
    this.add(stage, new Label(Lang.t("settings.title"), 0, 200, Look.TEXT_BIG, Look.INK).heading());
    this.add(stage, new Slider(Lang.t("settings.music"), -215, -90, 250, 144, settings.music(), settings::setMusic, settings::save));
    this.add(stage, new Slider(Lang.t("settings.sounds"), -215, -90, 250, 92, settings.sounds(), settings::setSounds, () -> {
      settings.save();
      Sfx.play(stage, "splat", 80); // what the new volume sounds like
    }));
    this.add(stage, new Label(Lang.t("settings.fullScreen"), -215, 40, Look.TEXT, Look.INK, org.openpatch.scratch.TextAlign.LEFT, 0));
    this.fullScreen = new Button("", 0, 38, 180, 42, "button_blue", () -> {
      settings.setFullScreen(!this.isFullScreen());
      settings.save();
      this.update();
    }) {
      @Override
      public void run() {
        super.run();
        SettingsPanel.this.update();
      }
    };
    this.add(stage, this.fullScreen);
    this.add(stage, new Label("F11", 128, 40, 17, Look.MUTED, org.openpatch.scratch.TextAlign.LEFT, 0));
    this.add(stage, new Label(Lang.t("settings.language"), -215, -14, Look.TEXT, Look.INK,
        org.openpatch.scratch.TextAlign.LEFT, 0));
    this.add(stage, new Button(Lang.t("lang.name"), 0, -16, 180, 42, "button_blue", () -> {
      // the next language there are texts for
      String[] all = painter.core.Lang.LANGUAGES;
      int i = java.util.Arrays.asList(all).indexOf(settings.language());
      settings.setLanguage(all[(i + 1) % all.length]);
      settings.save();
      relabel.run();
    }));
    this.add(stage, new Label(Lang.t("settings.paint"), -215, -74, Look.TEXT, Look.INK,
        org.openpatch.scratch.TextAlign.LEFT, 0));
    this.add(stage, paintOption(false, -17, relabel));
    this.add(stage, paintOption(true, 137, relabel));
    this.add(stage, new Label(Lang.t(settings.autoPaint() ? "settings.autoHint" : "settings.mouseHint"),
        0, -123, 17, Look.MUTED));
    this.add(stage, new Button(Lang.t("button.back"), 0, -190, 200, 46, "button", back));
    this.update();
  }

  private static Button paintOption(boolean auto, double x, Runnable relabel) {
    Settings settings = Session.settings;
    boolean selected = settings.autoPaint() == auto;
    return new Button(Lang.t(auto ? "settings.auto" : "settings.mouse"), x, -76, 146, 42,
        selected ? "button" : "button_grey", () -> {
          if (!selected) {
            settings.setAutoPaint(auto);
            settings.save();
            relabel.run();
          }
        });
  }

  private void add(Stage stage, org.openpatch.scratch.Sprite sprite) {
    stage.add(sprite);
    this.parts.add(sprite);
  }

  private void add(Stage stage, org.openpatch.scratch.Text text) {
    stage.add(text);
    this.parts.add(text);
  }

  private boolean isFullScreen() {
    Window window = Window.getInstance();
    return window != null ? window.isFullScreen() : Session.settings.fullScreen();
  }

  private String shown;

  /** Shows the window's state: F11 switches it outside the menu too. */
  public void update() {
    String text = Lang.t(this.isFullScreen() ? "settings.on" : "settings.off");
    if (!text.equals(this.shown)) {
      this.shown = text;
      this.fullScreen.setText(text);
    }
  }

  /** Takes the panel off its stage. */
  public void remove() {
    for (Object part : this.parts) {
      if (part instanceof org.openpatch.scratch.Sprite s) {
        s.remove();
      } else if (part instanceof org.openpatch.scratch.Text t) {
        t.remove();
      }
    }
    this.parts.clear();
  }
}
