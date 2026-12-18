# Formato de los cuartetos

[English](quartet-format.md) · [Español](quartet-format.es.md)

Cada línea no vacía de un fichero UTF-8 con extensión `.quartets` contiene cuatro campos separados por comas, sin espacios alrededor de los separadores. Usa `_` para un campo vacío. Para representar una coma como carácter, escribe `'\u002c'`.

```csv
INSTRUCCIÓN,ARG1,ARG2,RESULTADO
```

| Categoría | Instrucciones |
| --- | --- |
| Aritmética | `ADD SUB MUL DIV UPLUS UMINUS` |
| Lógica | `AND OR NOT` |
| Comparación | `GT GTE LT LTE EQ NEQ` |
| Control de flujo | `JUMP JUMPT JUMPF LABEL CALL RET PARAM GET_PARAM` |
| Memoria | `ASSIGN NEW GET_FIELD SET_FIELD` |
| Conversión | `CHAR_TO_INT INT_TO_FLOAT` |
| Salida | `PRINT` |

Los valores pueden ser enteros (`42`), reales (`3.14`), booleanos (`true`, `false`), caracteres (`'a'`) o referencias. Las variables no llevan prefijo. Usa `@T` para temporales y `@L` para etiquetas. Define cada etiqueta una sola vez.

## Ejemplo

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

El programa muestra `3`. El destino de `ASSIGN` debe ser una variable de usuario. Las comparaciones y operaciones aritméticas pueden escribir en un temporal. El programa termina tras la última instrucción.

`PARAM,valor,_,_` apila un argumento. `CALL,@Lfn,2,@T1` consume dos argumentos y guarda el valor devuelto en `@T1`. Usa `GET_PARAM,0,_,x` para recuperar el primero. `RET,x,_,_` devuelve el control a quien hizo la llamada. Usa `_` si no se devuelve un valor o si se descarta el resultado. Las llamadas comparten el espacio de variables.

`NEW,2,_,p` reserva dos posiciones. `SET_FIELD,p,0,42` escribe en la primera y `GET_FIELD,p,0,@T1` lee su valor.
