package painter.game;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class LookTest {
  @Test
  void aNarrowMissDoesNotLookLikeAWin() {
    double goal = 0.25 / 1.44;
    assertEquals("17.36%", Look.goal(goal));
    assertEquals("17.31%", Look.progress(0.1731, goal));
    assertEquals("<17.36%", Look.progress(goal - 0.000001, goal));
    assertEquals("17.36%", Look.progress(goal, goal));
    assertEquals("60%", Look.goal(0.6));
    assertEquals("<60%", Look.progress(0.599999, 0.6));
  }
}
