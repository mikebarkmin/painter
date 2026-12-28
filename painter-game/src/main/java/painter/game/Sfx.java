package painter.game;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import org.openpatch.scratch.Stage;
import org.openpatch.scratch.Window;
import painter.core.EnemyType;
import painter.core.WaveSpec;

/**
 * The sound effects (made by tools/build_sfx.py) and the music. A sound heard often comes in four
 * variants, one picked at random, and the same sound starts at most every 60 ms, so a spray can
 * firing six times a second stays pleasant.
 */
public final class Sfx {

  private static final String[] VARIED = {"splat", "spray", "pop", "hit", "poof", "pickup"};
  private static final String[] SINGLE = {"hurt", "click", "buy", "deny", "stripe", "wave_start", "wave_won",
      "wave_lost", "boss", "frame"};
  private static final Map<String, Long> LAST = new HashMap<>();
  private static final Random RND = new Random();

  private Sfx() {}

  /** Adds every sound to a stage; call it in the stage's constructor. */
  public static void load(Stage stage) {
    for (String name : VARIED) {
      for (int v = 0; v < 4; v++) {
        stage.addSound(name + "_" + v, "assets/sfx/" + name + "_" + v + ".ogg");
      }
    }
    for (String name : SINGLE) {
      stage.addSound(name, "assets/sfx/" + name + ".ogg");
    }
  }

  /** Plays a sound at a volume from 0 to 100; for a varied sound, one of its variants. */
  public static void play(Stage stage, String name, double volume) {
    if (stage == null) {
      return;
    }
    long now = System.nanoTime();
    Long last = LAST.get(name);
    if (last != null && now - last < 60_000_000L) {
      return;
    }
    LAST.put(name, now);
    boolean varied = false;
    for (String v : VARIED) {
      varied |= v.equals(name);
    }
    stage.playSoundCopy(varied ? name + "_" + RND.nextInt(4) : name, volume);
  }

  public static void menuMusic() {
    music("assets/music/menu.ogg");
  }

  /** The arena's loop, or on a boss wave that boss's own theme (made by tools/build_music.py). */
  public static void arenaMusic(WaveSpec wave) {
    EnemyType boss = wave.boss();
    music(boss == null ? "assets/music/arena.ogg"
        : "assets/music/boss_" + boss.name().toLowerCase(Locale.ROOT) + ".ogg");
  }

  /** Crossfades to a track; nothing without a window (headless previews and tests). */
  private static void music(String path) {
    Window window = Window.getInstance();
    if (window != null) {
      window.playMusic(path, 1.0);
    }
  }
}
