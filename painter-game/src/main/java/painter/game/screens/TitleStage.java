package painter.game.screens;

import org.openpatch.scratch.Window;
import painter.core.Paint;
import painter.core.Run;
import painter.game.Art;
import painter.game.Look;
import painter.game.Session;
import painter.game.arena.ArenaStage;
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

    this.add(new Panel("panel", 0, -70, 520, 150));
    this.add(new Label("Pick the colour of your first spray can", 0, -22, Look.TEXT, Look.INK));
    this.add(new Button("Red", -160, -80, 140, 48, "button_red", () -> start(Paint.RED)));
    this.add(new Button("Blue", 0, -80, 140, 48, "button_blue", () -> start(Paint.BLUE)));
    this.add(new Button("Yellow", 160, -80, 140, 48, "button", () -> start(Paint.YELLOW)));
    this.add(new Label("Red hits harder - blue dries faster - yellow splashes wider", 0, -122, Look.SMALL, Look.MUTED));

    int n = Session.gallery.count();
    this.add(new Button("Gallery (" + n + ")", -110, -205, 200, 44, "button_grey",
        () -> Window.getInstance().transitionToStage(new GalleryStage(), 0.4)));
    this.add(new Button("Quit", 110, -205, 200, 44, "button_grey", () -> Window.getInstance().exit()));
    this.add(new Label("WASD to walk - your tools aim at the mouse and fire by themselves", 0, -255, 13,
        Look.CANVAS));
  }

  private static void start(Paint color) {
    Session.runNumber = Session.gallery.startRun();
    Session.run = new Run(System.nanoTime(), color);
    Window.getInstance().transitionToStage(new ArenaStage(Session.run), 0.5);
  }
}
