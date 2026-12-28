package painter.game;

import java.awt.Toolkit;
import java.awt.datatransfer.DataFlavor;
import java.awt.datatransfer.StringSelection;

/** The system clipboard, for sharing seeds. Silently does nothing where there is none. */
public final class Clipboard {

  private Clipboard() {}

  /** Whether the text was copied. */
  public static boolean copy(String text) {
    try {
      Toolkit.getDefaultToolkit().getSystemClipboard().setContents(new StringSelection(text), null);
      return true;
    } catch (Exception | Error e) {
      return false;
    }
  }

  /** The clipboard's text, or an empty string. */
  public static String paste() {
    try {
      Object data = Toolkit.getDefaultToolkit().getSystemClipboard().getData(DataFlavor.stringFlavor);
      return data == null ? "" : data.toString();
    } catch (Exception | Error e) {
      return "";
    }
  }
}
