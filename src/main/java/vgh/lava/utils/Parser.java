package vgh.lava.utils;

public final class Parser {

  private Parser() {}

  public static char parseChar(String s) {
    var inner = s.substring(1, s.length() - 1);
    char c;

    if (inner.charAt(0) == '\\') {
      if (inner.length() == 2) {
        c =
            switch (inner.charAt(1)) {
              case 'n' -> '\n';
              case 't' -> '\t';
              case 'r' -> '\r';
              case 'b' -> '\b';
              case 'f' -> '\f';
              case '\'' -> '\'';
              case '\"' -> '\"';
              case '\\' -> '\\';
              default -> throw new IllegalArgumentException("Bad escape");
            };
      } else if (inner.startsWith("\\u") && inner.length() == 6) {
        int code = Integer.parseInt(inner.substring(2), 16);
        c = (char) code;
      } else {
        throw new IllegalArgumentException("Bad escape");
      }
    } else {
      if (inner.length() != 1) {
        throw new IllegalArgumentException("Too many characters");
      }
      c = inner.charAt(0);
    }

    return c;
  }
}
