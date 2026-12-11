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
 * Plays a wave without a window and saves what the floor looks like, for checking changes:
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
      run.addTool(new Tool(ToolType.BALLOON, Paint.BLUE, 1));
      run.addTool(new Tool(ToolType.ROLLER, Paint.YELLOW, 1));
      run.addTool(new Tool(ToolType.BRUSH, Paint.RED, 1));
    }
    if (args.length > 2 && args[2].equals("six")) {
      run.addTool(new Tool(ToolType.BALLOON, Paint.BLUE, 1));
      run.addTool(new Tool(ToolType.ROLLER, Paint.YELLOW, 1));
      run.addTool(new Tool(ToolType.BRUSH, Paint.RED, 1));
      run.addTool(new Tool(ToolType.PIPETTE, Paint.BLUE, 2));
      run.addTool(new Tool(ToolType.SPRAY, Paint.YELLOW, 1));
    }
    run.earn(10000);
    while (run.wave() < waveNumber) {
      run.finishWave(new painter.core.WaveResult(1, 0, false, 0, 0));
    }
    Session.run = run;
    ArenaStage arena = new ArenaStage(run);
    game.setStage(arena);
    KeyCode[] walk = {KeyCode.D, KeyCode.W, KeyCode.A, KeyCode.S};
    long start = System.nanoTime();
    for (int second = 1; second <= 30; second++) {
      KeyCode key = walk[(second / 3) % walk.length];
      game.post(new InputEvent.Key(key, true));
      game.post(new InputEvent.Move(480 + 300 * Math.cos(second), 270 + 200 * Math.sin(second)));
      game.runTicks(60);
      game.post(new InputEvent.Key(key, false));
      if (second % 10 == 0 || second == 2) {
        save(Pixels.of(arena), out.resolve("wave" + waveNumber + "-" + second + "s.png"));
        System.out.printf("%2ds  painted %.1f%%  rival %.1f%%  enemies %d%n", second, arena.grid().coverage() * 100,
            arena.grid().enemyShare() * 100, arena.find(painter.game.arena.Enemy.class).size());
      }
    }
    System.out.printf("30 s of game in %.2f s%n", (System.nanoTime() - start) / 1e9);
    System.exit(0);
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
