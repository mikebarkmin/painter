package painter.core;

import java.util.Locale;
import java.util.MissingResourceException;
import java.util.ResourceBundle;

/**
 * The game's texts in the player's language: English (painter/lang/painter.properties) or German
 * (painter_de.properties). Rules keep numbers and ids; whatever a player reads comes from here.
 * Patterns use {@link String#format} with {@link Locale#ROOT}, so a German machine does not turn
 * numbers into "0,5" behind the game's back; each language orders its arguments with
 * {@code %1$s}, {@code %2$s}.
 */
public final class Lang {

  /** The languages there are texts for. */
  public static final String[] LANGUAGES = {"en", "de"};

  private static Locale locale = Locale.ENGLISH;
  private static ResourceBundle bundle = load(Locale.ENGLISH);

  private Lang() {}

  /** Switches the language: "en", "de", or null/"" for the system's language (English if unknown). */
  public static void use(String language) {
    String code = language == null || language.isEmpty() ? systemLanguage() : language;
    locale = code.equals("de") ? Locale.GERMAN : Locale.ENGLISH;
    bundle = load(locale);
  }

  /** The system's language if there are texts for it, else English. */
  public static String systemLanguage() {
    String own = Locale.getDefault().getLanguage();
    for (String l : LANGUAGES) {
      if (l.equals(own)) {
        return l;
      }
    }
    return "en";
  }

  /** @return "en" or "de" */
  public static String language() {
    return locale.getLanguage();
  }

  /** The text for {@code key}, filled in with {@code args}; the key itself if it is missing. */
  public static String t(String key, Object... args) {
    String pattern;
    try {
      pattern = bundle.getString(key);
    } catch (MissingResourceException e) {
      return key;
    }
    return args.length == 0 ? pattern : String.format(Locale.ROOT, pattern, args);
  }

  /** A list kept in one text, its parts split by "|". */
  public static String[] list(String key) {
    return t(key).split("\\|");
  }

  private static ResourceBundle load(Locale l) {
    // English is the base bundle (painter.properties, no suffix): ask for Locale.ROOT so the
    // runtime does not fall back to the system's locale and pick German on a German machine.
    // Codebude's browser runtime has no ResourceBundle.Control to prevent that fallback.
    Locale wanted = l.getLanguage().equals("de") ? Locale.GERMAN : Locale.ROOT;
    return ResourceBundle.getBundle("painter.lang.painter", wanted);
  }
}
