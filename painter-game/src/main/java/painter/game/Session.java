package painter.game;

import painter.core.Run;

/** What lives longer than a stage: the run being played and the gallery. */
public final class Session {

  public static Run run;
  /** The painter and colour picked last, preselected next time. */
  public static painter.core.CharacterType character = painter.core.CharacterType.DABBLER;
  public static painter.core.Paint colour = painter.core.Paint.RED;
  public static boolean debug;
  /** The number of the run being played, counted over all runs. */
  public static int runNumber;
  public static final Gallery gallery = Gallery.load();

  private Session() {}
}
