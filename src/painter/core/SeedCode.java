package painter.core;

import java.security.SecureRandom;
import java.util.Locale;

/**
 * A run's seed as a code people can share: 64 bits in 13 Crockford base-32 characters, shown as
 * {@code XXXX-XXXX-XXXXX}. The alphabet has no I, L, O or U, so the code reads aloud without
 * mix-ups; typing an I or L counts as 1 and an O as 0. Any other text (a word, a sentence) is
 * hashed into a seed, so "PAINTER" is a seed too.
 */
public final class SeedCode {

  private static final String ALPHABET = "0123456789ABCDEFGHJKMNPQRSTVWXYZ";
  private static final int LENGTH = 13; // 13 x 5 bits = 65 >= 64

  private SeedCode() {}

  /** A new random seed. */
  public static long random() {
    return new SecureRandom().nextLong();
  }

  /** The seed as {@code XXXX-XXXX-XXXXX}. */
  public static String format(long seed) {
    char[] c = new char[LENGTH];
    long v = seed;
    for (int i = LENGTH - 1; i >= 0; i--) {
      c[i] = ALPHABET.charAt((int) (v & 31));
      v >>>= 5;
    }
    String s = new String(c);
    return s.substring(0, 4) + "-" + s.substring(4, 8) + "-" + s.substring(8);
  }

  /** The seed a code (or any other text) stands for; blank text means a random seed. */
  public static long parse(String text) {
    if (text == null || text.isBlank()) {
      return random();
    }
    String clean = normalise(text);
    if (clean.length() == LENGTH && clean.chars().allMatch(ch -> ALPHABET.indexOf(ch) >= 0)
        && ALPHABET.indexOf(clean.charAt(0)) < 16) { // the first character carries only 4 bits
      long v = 0;
      for (int i = 0; i < LENGTH; i++) {
        v = (v << 5) | ALPHABET.indexOf(clean.charAt(i));
      }
      return v;
    }
    return hash(text.trim().toUpperCase(Locale.ROOT));
  }

  /** The text without dashes and spaces, upper case, I and L as 1, O as 0. */
  static String normalise(String text) {
    return text.toUpperCase(Locale.ROOT).replaceAll("[\\s-]", "").replace('I', '1').replace('L', '1')
        .replace('O', '0');
  }

  /** FNV-1a, then a final mix: any text gives a well spread seed. */
  private static long hash(String text) {
    long h = 0xcbf29ce484222325L;
    for (int i = 0; i < text.length(); i++) {
      h ^= text.charAt(i);
      h *= 0x100000001b3L;
    }
    return mix(h);
  }

  /** The SplitMix64 finaliser: a cheap, good 64-bit mixing function. */
  public static long mix(long z) {
    z = (z ^ (z >>> 30)) * 0xbf58476d1ce4e5b9L;
    z = (z ^ (z >>> 27)) * 0x94d049bb133111ebL;
    return z ^ (z >>> 31);
  }
}
