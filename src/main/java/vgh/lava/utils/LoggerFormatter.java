package vgh.lava.utils;

import static java.util.logging.Level.SEVERE;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.logging.*;

public final class LoggerFormatter extends Formatter {

  private static final String RESET = "\u001B[0m";
  private static final String RED = "\u001B[31m";
  private static final String YELLOW = "\u001B[33m";
  private static final String GREEN = "\u001B[32m";
  private static final String CYAN = "\u001B[36m";
  private static final String GRAY = "\u001B[90m";

  private static final DateTimeFormatter TS =
      DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss").withZone(ZoneId.systemDefault());

  @Override
  public String format(LogRecord r) {
    var color = GRAY;
    if (r.getLevel() == SEVERE) color = RED;
    if (r.getLevel() == Level.WARNING) color = YELLOW;
    if (r.getLevel() == Level.INFO) color = GREEN;
    if (r.getLevel() == Level.CONFIG) color = CYAN;

    return String.format(
        "%s[%s] [%s] [%s] %s%s%n",
        color,
        TS.format(Instant.ofEpochMilli(r.getMillis())),
        r.getLevel().getName(),
        r.getLoggerName().replace("vgh.lava.", "") + "::" + r.getSourceMethodName(),
        formatMessage(r),
        RESET);
  }
}
