package painter.game;

import painter.core.Run;

/** What lives longer than a stage: the run being played and the gallery. */
public final class Session {

  public static Run run;
  public static boolean debug;
  /** The number of the run being played, counted over all runs. */
  public static int runNumber;
  public static final Gallery gallery = Gallery.load();

  private Session() {}
}
