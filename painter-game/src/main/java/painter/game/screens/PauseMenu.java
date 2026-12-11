package painter.game.screens;

import org.openpatch.scratch.KeyCode;
import org.openpatch.scratch.Stage;
import org.openpatch.scratch.Window;
import painter.game.Look;
import painter.game.Sfx;
import painter.game.ui.Button;
import painter.game.ui.Label;
import painter.game.ui.Panel;

/** Escape during a wave: the wave stands still under this menu. */
public final class PauseMenu extends Stage {

  public PauseMenu() {
    Sfx.load(this);
    this.add(new Panel("panel", 0, 0, 320, 260));
    this.add(new Label("Paused", 0, 90, Look.TEXT_BIG, Look.INK).heading());
    this.add(new Button("Resume", 0, 35, 220, 46, this::close));
    this.add(new Button("Give up the run", 0, -22, 220, 46, "button_red",
        () -> Window.getInstance().transitionToStage(new RunOverStage(false), 0.4)));
    this.add(new Button("Quit the game", 0, -79, 220, 46, "button_grey", () -> Window.getInstance().exit()));
  }

  @Override
  public void whenKeyPressed(KeyCode key) {
    if (key == KeyCode.ESCAPE) {
      this.close();
    }
  }
}
