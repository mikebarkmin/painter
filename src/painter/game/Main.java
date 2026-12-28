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
 * <p>Run it with {@code mvn -q install && mvn -q exec:java}. With
 * {@code -Dexec.args="--debug"}: F2 ends the wave, F3 paints the floor, F4 scatters drops, F5 defeats the boss; add {@code --wave 5} (and {@code --tools airbrush,quill}) to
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

  /** {@code --tools airbrush,drip_stick}: the tools of a debug start, in red, blue, yellow in turn. */
  private static String[] toolsArgument(String[] args) {
    for (int i = 0; i + 1 < args.length; i++) {
      if (args[i].equals("--tools")) {
        return args[i + 1].split(",");
      }
    }
    return new String[] {"balloon", "roller", "brush"};
  }

  /** {@code --items stencil_tape,beeswax}: the items of a debug start, or null for some at random. */
  private static String[] itemsArgument(String[] args) {
    for (int i = 0; i + 1 < args.length; i++) {
      if (args[i].equals("--items")) {
        return args[i + 1].split(",");
      }
    }
    return null;
  }

  /** {@code --curator director} picks the curator (the difficulty) for a debug start. */
  private static painter.core.Curator curatorArgument(String[] args) {
    for (int i = 0; i + 1 < args.length; i++) {
      if (args[i].equals("--curator")) {
        return painter.core.Curator.valueOf(args[i + 1].toUpperCase(java.util.Locale.ROOT));
      }
    }
    return painter.core.Curator.JUNIOR;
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
    Window window = new Window(WIDTH, HEIGHT) {
      @Override
      public void whenExits() {
        // F11 switches full screen on any screen: the next game starts the way this one ended
        Session.settings.setFullScreen(this.isFullScreen());
        Session.settings.save();
      }
    };
    // setFullScreen (the instance method) works on the desktop and in Codebude; the static
    // Window.useFullScreen() does not exist in Codebude's browser runtime
    if (Session.settings.fullScreen()) {
      window.setFullScreen(true);
    }
    Session.settings.apply(window);
    Session.settings.applyLanguage();
    int wave = waveArgument(args);
    if (Session.debug && wave > 1) {
      // debug: start straight at a later wave with a few tools, items and money
      Session.runNumber = Session.gallery.startRun();
      Session.debugRun = true;
      Session.run = new Run(painter.core.SeedCode.random(), painterArgument(args), Paint.RED, curatorArgument(args),
          Session.palette);
      Session.profile.applyLocks(Session.run);
      String[] tools = toolsArgument(args);
      for (int i = 0; i < tools.length; i++) {
        Tool tool = new Tool(ToolType.valueOf(tools[i].toUpperCase(java.util.Locale.ROOT)), 1);
        if (Session.run.canTake(tool)) {
          Session.run.addTool(tool);
        }
      }
      // the items asked for, or an item for every few waves skipped, so the numbers show their gains and costs
      String[] wanted = itemsArgument(args);
      painter.core.ItemType[] items = painter.core.ItemType.values();
      for (int i = 0; i < (wanted != null ? wanted.length : wave / 3); i++) {
        Session.run.addItem(wanted != null ? painter.core.ItemType.valueOf(wanted[i].toUpperCase(java.util.Locale.ROOT))
            : items[(int) ((i * 7 + System.nanoTime() % 5) % items.length)]);
      }
      while (Session.run.wave() < wave) {
        Session.run.finishWave(new WaveResult(0.5, 0.3, 20));
      }
      window.setStage(new ArenaStage(Session.run));
    } else {
      window.setStage(new TitleStage());
    }
  }
}
