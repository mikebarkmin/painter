package painter.game.screens;

import painter.core.Lang;
import org.openpatch.scratch.KeyCode;
import org.openpatch.scratch.Stage;
import org.openpatch.scratch.Window;
import painter.game.Look;
import painter.game.Sfx;
import painter.game.ui.Button;
import painter.game.ui.Label;
import painter.game.ui.Panel;
import painter.game.ui.SettingsPanel;

/** Escape during a wave: the wave stands still under this menu, which also opens the settings. */
public final class PauseMenu extends Stage {

  private SettingsPanel settings;

  public PauseMenu() {
    Sfx.load(this);
    this.buildMenu();
  }

  private void buildMenu() {
    this.removeAll();
    this.settings = null;
    this.add(new Panel("panel", 0, 0, 368, 364));
    this.add(new Label(Lang.t("pause.title"), 0, 137, Look.TEXT_BIG, Look.INK).heading());
    this.add(new Button(Lang.t("pause.resume"), 0, 82, 220, 46, this::close));
    this.add(new Button(Lang.t("button.settings"), 0, 27, 220, 46, "button_blue", this::openSettings));
    this.add(new Button(Lang.t("pause.giveUp"), 0, -28, 220, 46, "button_red",
        () -> Window.getInstance().transitionToStage(
            new RunOverStage(painter.game.Session.run != null && painter.game.Session.run.isWon()), 0.4)));
    this.add(new Button(Lang.t("pause.quit"), 0, -83, 220, 46, "button_grey", () -> Window.getInstance().exit()));
    if (painter.game.Session.run != null) {
      SeedLine.add(this, painter.game.Session.run.seed(), 0, -137);
    }
  }

  private void openSettings() {
    this.removeAll();
    this.settings = new SettingsPanel(this, this::buildMenu, this::openSettings);
  }

  @Override
  public void whenKeyPressed(KeyCode key) {
    if (key != KeyCode.ESCAPE) {
      return;
    }
    if (this.settings != null) {
      this.buildMenu();
    } else {
      this.close();
    }
  }
}
