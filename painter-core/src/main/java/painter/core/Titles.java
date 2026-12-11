package painter.core;

import java.util.Random;

/** Titles for finished paintings, like a catalogue would print them. */
public final class Titles {

  private static final String[] NOUNS = {"Panic", "Reverie", "Study", "Storm", "Afternoon", "Quarrel", "Escape",
      "Morning", "Dance", "Siege", "Lullaby", "Riot", "Etude", "Confession", "Commotion", "Weather"};

  private Titles() {}

  public static String adjective(Paint dominant) {
    if (dominant == null) {
      return "Empty";
    }
    return switch (dominant) {
      case RED -> "Crimson";
      case BLUE -> "Cobalt";
      case YELLOW -> "Saffron";
      case PURPLE -> "Violet";
      case ORANGE -> "Tangerine";
      case GREEN -> "Verdant";
      case MUD -> "Muddy";
    };
  }

  public static String title(int number, Paint dominant, Random rnd) {
    return "Untitled No. " + number + " - " + adjective(dominant) + " " + NOUNS[rnd.nextInt(NOUNS.length)];
  }
}
