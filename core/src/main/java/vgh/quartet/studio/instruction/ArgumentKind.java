package vgh.quartet.studio.instruction;

import java.util.List;

import vgh.quartet.studio.runtime.value.EmptyValue;
import vgh.quartet.studio.runtime.value.RefValue;
import vgh.quartet.studio.runtime.value.Value;

public enum ArgumentKind {

  ANY {
    @Override
    public boolean accepts(Value v) {
      return true;
    }
  },
  EMPTY {
    @Override
    public boolean accepts(Value v) {
      return v instanceof EmptyValue;
    }
  },
  VALUE {
    @Override
    public boolean accepts(Value v) {
      return !(v instanceof EmptyValue);
    }
  },
  REF {
    @Override
    public boolean accepts(Value v) {
      return v instanceof RefValue;
    }
  },
  USER_REF {
    @Override
    public boolean accepts(Value v) {
      return isKindRef(v, List.of(RefValue.Kind.USER));
    }
  },
  LABEL_REF {
    @Override
    public boolean accepts(Value v) {
      return isKindRef(v, List.of(RefValue.Kind.LABEL));
    }
  },
  TEMP_REF {
    @Override
    public boolean accepts(Value v) {
      return isKindRef(v, List.of(RefValue.Kind.TEMP));
    }
  },
  NOT_LABEL_REF {
    @Override
    public boolean accepts(Value v) {
      return isKindRef(v, List.of(RefValue.Kind.USER, RefValue.Kind.TEMP));
    }
  };

  public abstract boolean accepts(Value v);

  private static boolean isKindRef(Value v, List<RefValue.Kind> kinds) {
    if (v instanceof RefValue r) {
      return kinds.contains(r.kind());
    }

    return false;
  }
}
