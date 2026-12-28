package painter.game;

import painter.core.Run;

/** What lives longer than a stage: the run being played and the gallery. */
public final class Session {

  public static Run run;
  /** The painter and colour picked last, preselected next time. */
  public static painter.core.CharacterType character = painter.core.CharacterType.DABBLER;
  public static painter.core.Paint colour = painter.core.Paint.RED;
  /** The palette picked last, preselected next time. */
  public static painter.core.Palette palette = painter.core.Palette.MATISSE;
  /** The curator picked last: the difficulty. */
  public static painter.core.Curator curator = painter.core.Curator.JUNIOR;
  public static boolean debug;
  /** The seed typed for the next run: a seed code or any word; empty for a random run. */
  public static String seedText = "";
  /** The run was made by a debug start at a later wave: it is not kept between games. */
  public static boolean debugRun;
  /** The tools paint without the mouse button held: for the headless preview's scripted player. */
  public static boolean previewAllColours;
  /** The number of the run being played, counted over all runs. */
  public static int runNumber;
  public static final Gallery gallery = Gallery.load();
  public static final Settings settings = Settings.load();
  /** Achievements and everything met, over all games. */
  public static final Profile profile = Profile.load();

  private Session() {}
}
