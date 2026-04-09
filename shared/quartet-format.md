# Quartet Intermediate Representation — Format Specification

Quartet (.quartets) is a line-based CSV format for intermediate representation. Each line represents a single "Quad" (four-operand instruction).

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

## Example Program

```csv
ASSIGN,1,_,@T1
ASSIGN,2,_,@T2
ADD,@T1,@T2,@T3
PRINT,@T3,_,_
RET,_,_,_
```
