package vgh.quartet.studio.utils;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.logging.Formatter;
import java.util.logging.Level;
import java.util.logging.LogRecord;

public final class LoggerFormatter extends Formatter {

  private static final String RESET = "\u001B[0m";
  private static final String RED = "\u001B[31m";
  private static final String YELLOW = "\u001B[33m";
  private static final String GREEN = "\u001B[32m";
  private static final String CYAN = "\u001B[36m";
  private static final String GRAY = "\u001B[90m";

  private static final int LEVEL_BLOCK_WIDTH = 9;
  private static final int LOCATION_BLOCK_WIDTH = 30;

  private static final DateTimeFormatter TS = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")
      .withZone(ZoneId.systemDefault());

  @Override
  public String format(LogRecord r) {
    var color = GRAY;
    if (r.getLevel() == Level.SEVERE)
      color = RED;
    if (r.getLevel() == Level.WARNING)
      color = YELLOW;
    if (r.getLevel() == Level.INFO)
      color = GREEN;
    if (r.getLevel() == Level.CONFIG)
      color = CYAN;

    var level = "[" + r.getLevel().getName() + "]";
    var location = "[" + locationOf(r) + "]";

    return String.format(
        "%s[%s]  %s %s %s%s%n",
        color,
        TS.format(Instant.ofEpochMilli(r.getMillis())),
        padRight(level, LEVEL_BLOCK_WIDTH),
        padRight(location, LOCATION_BLOCK_WIDTH),
        formatMessage(r),
        RESET);
  }

  private static String padRight(String s, int width) {
    if (s.length() >= width) {
      return s.substring(0, width - 1) + "…";
    }
    return s + " ".repeat(width - s.length());
  }

  private static String locationOf(LogRecord r) {
    var cls = r.getSourceClassName();
    var mtd = r.getSourceMethodName();

    if (cls == null)
      return "unknown";

    var lastDot = cls.lastIndexOf('.');
    cls = lastDot == -1 ? cls : cls.substring(lastDot + 1);

    return mtd == null ? cls : cls + "::" + mtd;
  }
}
