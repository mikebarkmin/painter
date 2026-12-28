package painter.game;

import java.util.Arrays;

/**
 * A fixed-size set of bits, for the cells the paint layer redraws: {@link java.util.BitSet} does
 * not exist in Codebude's browser runtime. Bits are kept in a {@code boolean[]};
 * {@link #nextSetBit(int)} walks the array, which is fast enough for the grid's size.
 */
public final class Bits {

  private final boolean[] bits;

  public Bits(int size) {
    this.bits = new boolean[size];
  }

  /** Adds {@code i} to the set. */
  public void set(int i) {
    this.bits[i] = true;
  }

  /** Whether {@code i} is in the set. */
  public boolean get(int i) {
    return this.bits[i];
  }

  /** Removes every bit. */
  public void clear() {
    Arrays.fill(this.bits, false);
  }

  /** Whether the set is empty. */
  public boolean isEmpty() {
    for (boolean b : this.bits) {
      if (b) {
        return false;
      }
    }
    return true;
  }

  /** The first set bit at or after {@code from}, or -1. */
  public int nextSetBit(int from) {
    for (int i = Math.max(0, from); i < this.bits.length; i++) {
      if (this.bits[i]) {
        return i;
      }
    }
    return -1;
  }
}
