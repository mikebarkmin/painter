package painter.game;

import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.util.Locale;
import org.junit.jupiter.api.Test;
import painter.core.EnemyType;

class MusicTest {

  @Test
  void everyBossHasItsOwnTheme() {
    for (EnemyType type : EnemyType.values()) {
      if (type.role == EnemyType.Role.BOSS) {
        String path = "assets/music/boss_" + type.name().toLowerCase(Locale.ROOT) + ".ogg";
        assertNotNull(getClass().getClassLoader().getResource(path), "tools/build_music.py should make " + path);
      }
    }
  }
}
