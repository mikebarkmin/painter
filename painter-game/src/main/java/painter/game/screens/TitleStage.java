package painter.game.screens;

import org.openpatch.scratch.Window;
import painter.game.Art;
import painter.game.Look;
import painter.game.Session;
import painter.game.ui.Button;
import painter.game.ui.Label;
import painter.game.ui.Panel;

/** The title: pick the colour of the first spray can and start a run, or visit the gallery. */
public final class TitleStage extends ScreenStage {

  public TitleStage() {
    this.addBackdrop("title", Art.bg("title"), true);
    this.add(new Panel("panel_dark", 0, 120, 520, 150));
    this.add(new Label("PAINTER", 0, 150, 84, Look.GOLD).heading());
    this.add(new Label("Paint the arena. Keep the mops away. Frame the result.", 0, 88, Look.TEXT, Look.CANVAS));

    this.add(new Button("New run", 0, -70, 260, 60, "button_red",
        () -> Window.getInstance().transitionToStage(new CharacterStage(), 0.4)));

    int n = Session.gallery.count();
    this.add(new Button("Gallery (" + n + ")", -110, -205, 200, 44, "button_grey",
        () -> Window.getInstance().transitionToStage(new GalleryStage(), 0.4)));
    this.add(new Button("Quit", 110, -205, 200, 44, "button_grey", () -> Window.getInstance().exit()));
    this.add(new Label("WASD to walk - your tools aim at the mouse and fire by themselves", 0, -255, 13,
        Look.CANVAS));
  }

}
