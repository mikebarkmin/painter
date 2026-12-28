package painter.game;

import java.io.IOException;
import java.nio.file.Files;
import org.openpatch.scratch.save.SaveData;
import painter.core.Run;

/**
 * The run being played, kept between games. It is written whenever the shop changes, so a game
 * closed in the shop or during a wave goes on from the shop; it goes when the run ends.
 */
public final class SavedRun {

  /** Public fields: SaveData writes them as JSON. */
  public static class Data {
    /** The run's number, counted over all runs. */
    public int number;
    public Run.Saved run;
  }

  private static final SaveData<Data> SAVES = new SaveData<>("painter.game", "run", Data.class);

  private SavedRun() {}

  /** Keeps the run being played; a debug run started at a later wave is not kept. */
  public static void save() {
    if (Session.run == null || Session.debugRun) {
      return;
    }
    Data data = new Data();
    data.number = Session.runNumber;
    data.run = Session.run.save();
    try {
      SAVES.save(data);
    } catch (IOException e) {
      System.err.println("The run could not be saved: " + e.getMessage());
    }
  }

  /** The run kept from an earlier game, or null. */
  public static Data load() {
    if (!Files.exists(SAVES.path())) {
      return null;
    }
    try {
      Data data = SAVES.loadOrDefault(Data::new);
      return data.run == null ? null : data;
    } catch (IOException | RuntimeException e) {
      System.err.println("The saved run could not be read: " + e.getMessage());
      return null;
    }
  }

  /** Makes the kept run the one being played. */
  public static void resume(Data data) {
    Session.run = Run.restore(data.run);
    Session.profile.applyLocks(Session.run);
    Session.runNumber = data.number;
    Session.character = Session.run.character();
    Session.debugRun = false;
  }

  /** Forgets the kept run: it ended, or a new one began. */
  public static void clear() {
    try {
      Files.deleteIfExists(SAVES.path());
    } catch (IOException e) {
      System.err.println("The saved run could not be removed: " + e.getMessage());
    }
  }
}
