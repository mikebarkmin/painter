package painter.core;

import java.util.Random;

/** Titles for finished paintings, like a catalogue would print them. */
public final class Titles {

  /** How many nouns each language has for titles (title.nouns): a seed picks the same one in both. */
  public static final int NOUNS = 16;

  private Titles() {}

  public static String adjective(Paint dominant) {
    return Lang.t("title.colour." + (dominant == null ? "empty" : dominant.name().toLowerCase()));
  }

  public static String title(int number, Paint dominant, Random rnd) {
    return Lang.t("title.untitled", number, adjective(dominant), Lang.list("title.nouns")[rnd.nextInt(NOUNS)]);
  }
}
