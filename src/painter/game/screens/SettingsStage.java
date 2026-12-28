package painter.game.screens;

import org.openpatch.scratch.KeyCode;
import org.openpatch.scratch.Window;
import painter.game.Art;
import painter.game.ui.SettingsPanel;

/** The settings from the title screen. */
public final class SettingsStage extends ScreenStage {

  public SettingsStage() {
    this.addBackdrop("title", Art.bg("title"), true);
    new SettingsPanel(this, this::back, () -> Window.getInstance().setStage(new SettingsStage()));
  }

  private void back() {
    Window.getInstance().transitionToStage(new TitleStage(), 0.4);
  }

  @Override
  public void whenKeyPressed(KeyCode key) {
    if (key == KeyCode.ESCAPE) {
      this.back();
    }
  }
}
