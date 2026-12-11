package painter.game;

import org.openpatch.scratch.Text;
import org.openpatch.scratch.Window;
import painter.core.Paint;
import painter.core.Run;
import painter.core.Tool;
import painter.core.ToolType;
import painter.core.WaveResult;
import painter.game.arena.ArenaStage;
import painter.game.screens.TitleStage;

/**
 * Starts Painter: a 960 x 540 window showing the title.
 *
 * <p>Run it with {@code mvn -q install && mvn -q -pl painter-game exec:java}. With
 * {@code -Dexec.args="--debug"}: F2 ends the wave, F3 paints the floor; add {@code --wave 5} to
 * start a run at wave 5.
 */
public final class Main {

  public static final int WIDTH = 960;
  public static final int HEIGHT = 540;

  private Main() {}

  /** {@code --wave 5}: with {@code --debug}, start a run at that wave. */
  private static int waveArgument(String[] args) {
    for (int i = 0; i + 1 < args.length; i++) {
      if (args[i].equals("--wave")) {
        return Integer.parseInt(args[i + 1]);
      }
    }
    return 1;
  }

  /** {@code --painter muralist} picks the painter for a debug start. */
  private static painter.core.CharacterType painterArgument(String[] args) {
    for (int i = 0; i + 1 < args.length; i++) {
      if (args[i].equals("--painter")) {
        return painter.core.CharacterType.valueOf(args[i + 1].toUpperCase(java.util.Locale.ROOT));
      }
    }
    return painter.core.CharacterType.DABBLER;
  }

  public static void main(String[] args) {
    Session.debug = java.util.Arrays.asList(args).contains("--debug");
    Text.useFont(Look.FONT);
    // the floor is painted with pens: two pixels per stage pixel keep it sharp on a 1080p screen
    Window.usePenResolution(2);
    Window window = new Window(WIDTH, HEIGHT);
    int wave = waveArgument(args);
    if (Session.debug && wave > 1) {
      // debug: start straight at a later wave with a few tools and money
      Session.runNumber = Session.gallery.startRun();
      Session.run = new Run(System.nanoTime(), painterArgument(args), Paint.RED);
      Session.run.addTool(new Tool(ToolType.BALLOON, Paint.BLUE, 1));
      Session.run.addTool(new Tool(ToolType.ROLLER, Paint.YELLOW, 1));
      Session.run.addTool(new Tool(ToolType.BRUSH, Paint.RED, 1));
      while (Session.run.wave() < wave) {
        Session.run.finishWave(new WaveResult(0.5, 0.3, false, 0, 20));
      }
      window.setStage(new ArenaStage(Session.run));
    } else {
      window.setStage(new TitleStage());
    }
  }
}
