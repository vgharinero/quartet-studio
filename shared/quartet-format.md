# Quartet Intermediate Representation — Format Specification

[English](quartet-format.md) · [Español](quartet-format.es.md)

Each nonblank UTF-8 line has exactly four comma-separated fields. Use no spaces around delimiters. There is no CSV quoting. For a comma character, use the escape `'\u002c'` instead.

## File extension: `.quartets`

---

## Line Format

```csv
INSTRUCTION,ARG1,ARG2,OUTPUT
```

- **INSTRUCTION**: One of the supported Instruction enums (e.g., `ADD`, `JUMP`, `ASSIGN`).
- **ARG1 / ARG2**: Input values or references.
- **OUTPUT**: Reference to where the result is stored.
- **Empty field (`_`)**: Use an underscore for fields that are not applicable to the instruction.

---

## Supported Instructions

| Category | Instructions |
|---|---|
| **Arithmetic** | `ADD`, `SUB`, `MUL`, `DIV`, `UPLUS`, `UMINUS` |
| **Logic** | `AND`, `OR`, `NOT` |
| **Comparison** | `GT`, `GTE`, `LT`, `LTE`, `EQ`, `NEQ` |
| **Control Flow** | `JUMP`, `JUMPT`, `JUMPF`, `LABEL`, `CALL`, `RET`, `PARAM`, `GET_PARAM` |
| **Data / Memory** | `ASSIGN`, `NEW`, `GET_FIELD`, `SET_FIELD` |
| **Casting** | `CHAR_TO_INT`, `INT_TO_FLOAT` |
| **Standard I/O** | `PRINT` |

---

## Value Types

| Type | Format | Example |
|---|---|---|
| **Integer** | Raw numbers | `42`, `-1` |
| **Float** | Numbers with a decimal point | `3.14`, `0.0` |
| **Boolean** | `true` or `false` | `true` |
| **Character** | Single character in single quotes | `'a'`, `'\n'` |
| **Reference** | Alphanumeric (often starts with `@`) | `counter`, `@T1`, `@L1` |
| **Empty** | `_` | `_` |

---

## Example program

```csv
ASSIGN,0,_,x
LABEL,@L1,_,_
LT,x,3,@T1
JUMPF,@T1,@L2,_
ADD,x,1,@T2
ASSIGN,@T2,_,x
JUMP,@L1,_,_
LABEL,@L2,_,_
PRINT,x,_,_
```

This prints `3`. Ordinary variable names are unprefixed. Use `@T` for temporaries and `@L` for labels. Declare each label once. `ASSIGN` stores into a user variable. Comparisons and arithmetic can write a temporary. Execution ends after the last instruction.

`PARAM,value,_,_` pushes an argument. `CALL,@Lfn,2,@T1` consumes two arguments and stores a returned value in `@T1`. Use `GET_PARAM,0,_,x` for the first argument. `RET,x,_,_` returns from a call. Use `_` for a void return or an unused destination. Function frames share the variable map.

`NEW,2,_,p` allocates two slots. `SET_FIELD,p,0,42` stores a value in the first slot. `GET_FIELD,p,0,@T1` reads it.
