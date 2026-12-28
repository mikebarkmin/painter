package painter.game;

import java.nio.file.Files;
import java.nio.file.Path;
import org.openpatch.scratch.KeyCode;
import org.openpatch.scratch.Pixels;
import org.openpatch.scratch.internal.Game;
import org.openpatch.scratch.internal.input.InputEvent;
import painter.core.Paint;
import painter.core.Run;
import painter.core.Tool;
import painter.core.ToolType;
import painter.game.arena.ArenaStage;

/**
 * Plays a whole wave without a window and saves what the floor looks like, for checking changes:
 * {@code java ... painter.game.HeadlessPreview <folder> [wave]}.
 */
public final class HeadlessPreview {

  public static void main(String[] args) throws Exception {
    Path out = Path.of(args.length > 0 ? args[0] : "preview");
    int waveNumber = args.length > 1 ? Integer.parseInt(args[1]) : 1;
    Files.createDirectories(out);
    Game game = Game.headless(Main.WIDTH, Main.HEIGHT);
    painter.core.CharacterType who = painter.core.CharacterType.valueOf(System.getProperty("painter", "dabbler").toUpperCase(java.util.Locale.ROOT));
    Run run = new Run(42, who, Paint.RED);
    if (args.length > 2 && args[2].equals("full")) {
      run.addTool(new Tool(ToolType.BALLOON, 1));
      run.addTool(new Tool(ToolType.ROLLER, 1));
      run.addTool(new Tool(ToolType.BRUSH, 1));
    }
    if (args.length > 2 && args[2].equals("six")) {
      run.addTool(new Tool(ToolType.BALLOON, 1));
      run.addTool(new Tool(ToolType.ROLLER, 1));
      run.addTool(new Tool(ToolType.BRUSH, 1));
      run.addTool(new Tool(ToolType.PIPETTE, 2));
      run.addTool(new Tool(ToolType.SPRAY, 1));
    }
    run.earn(10000);
    while (run.wave() < waveNumber) {
      run.finishWave(new painter.core.WaveResult(1, 0, 0));
    }
    Session.run = run;
    Session.previewAllColours = true; // the scripted player paints all the time
    ArenaStage arena = new ArenaStage(run);
    game.setStage(arena);
    KeyCode[] walk = {KeyCode.D, KeyCode.W, KeyCode.A, KeyCode.S};
    long start = System.nanoTime();
    int seconds = (int) Math.ceil(arena.wave().duration()) + 1;
    int ticks = 0;
    for (int second = 1; second <= seconds && !arena.isOver(); second++) {
      KeyCode key = walk[(second / 3) % walk.length];
      game.post(new InputEvent.Key(key, true));
      game.post(new InputEvent.Move(480 + 300 * Math.cos(second), 270 + 200 * Math.sin(second)));
      // Stop before the outro tries to open a results window, even on an early stress loss.
      for (int frame = 0; frame < 60 && !arena.isOver(); frame++) {
        game.runTicks(1);
        ticks++;
      }
      game.post(new InputEvent.Key(key, false));
      if (second % 10 == 0 || second == 2 || arena.isOver()) {
        save(wholeFloor(arena), out.resolve("wave" + waveNumber + "-" + second + "s.png"));
        System.out.printf(java.util.Locale.ROOT, "%.1fs  painted %.2f%%  (%.0f)  enemies %d%n",
            ticks / 60.0, arena.grid().coverage() * 100,
            0.0, arena.find(painter.game.arena.Enemy.class).size());
      }
    }
    if (arena.isOver()) {
      // the unveiling: the floor redrawn as a finished painting
      for (int frame = 0; frame < 600 && !arena.isUnveiling(); frame++) {
        game.runTicks(1);
      }
      for (int frame = 0; frame < 600 && arena.isUnveiling(); frame++) {
        game.runTicks(1);
      }
      save(wholeFloor(arena), out.resolve("wave" + waveNumber + "-finished.png"));
    }
    double score = arena.wave().score(arena.grid());
    String outcome = run.health() <= 0 ? "overwhelmed" : score >= arena.wave().target() ? "passed" : "short";
    System.out.printf(java.util.Locale.ROOT, "%s: score %.2f%%, goal %.2f%%, %.1f s of game in %.2f s%n",
        outcome, score * 100, arena.wave().target() * 100, ticks / 60.0, (System.nanoTime() - start) / 1e9);
    System.exit(0);
  }

  /** The whole floor, as the gallery takes it: the camera zoomed out for a moment. */
  private static Pixels wholeFloor(ArenaStage arena) {
    var camera = arena.getCamera();
    double x = camera.getX(), y = camera.getY();
    camera.setPosition(0, 0);
    camera.setZoom(100 * Main.WIDTH / ArenaStage.W);
    Pixels p = Pixels.of(arena);
    camera.setZoom(100);
    camera.setPosition(x, y);
    return p;
  }

  private static void save(Pixels p, Path file) throws Exception {
    var image = new java.awt.image.BufferedImage(p.getWidth(), p.getHeight(), java.awt.image.BufferedImage.TYPE_INT_RGB);
    for (int y = 0; y < p.getHeight(); y++) {
      for (int x = 0; x < p.getWidth(); x++) {
        image.setRGB(x, y, p.getArgb(x, y));
      }
    }
    javax.imageio.ImageIO.write(image, "png", file.toFile());
  }
}
