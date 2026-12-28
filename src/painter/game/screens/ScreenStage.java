package painter.game.screens;

import org.openpatch.scratch.Stage;

/** A menu screen: built once, or rebuilt from scratch with {@link #rebuild()} after a change. */
public abstract class ScreenStage extends Stage {

  protected ScreenStage() {
    painter.game.Sfx.load(this);
    painter.game.Sfx.menuMusic();
  }

  /** Takes everything off the screen and builds it again. */
  protected void rebuild() {
    this.removeAll();
    this.build();
  }

  /** Puts everything on the screen; screens that rebuild themselves override it. */
  protected void build() {}
}
