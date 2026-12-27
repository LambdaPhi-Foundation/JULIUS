# LOOPCALC Program Specification

## Program ID
LOOPCALC

## DATA DIVISION

```
01  START-VAL   PIC S9(9)V99 COMP-3.
01  LC          PIC S9(9) COMP-5.
01  STEP-VAL    PIC S9(9)V99 COMP-3.
01  RESULT      PIC S9(9)V99 COMP-3.
```

## Parameters

| Parameter | Type | Annotation | COBOL | Bytes |
|-----------|------|-----------|-------|-------|
| START-VAL | BigDecimal | @Comp3(digits=11, scale=2) | PIC S9(9)V99 COMP-3 | 6 |
| LC | int | @Binary | PIC S9(9) COMP-5 | 4 |
| STEP-VAL | BigDecimal | @Comp3(digits=11, scale=2) | PIC S9(9)V99 COMP-3 | 6 |
| RESULT | BigDecimal | @Comp3(digits=11, scale=2) | PIC S9(9)V99 COMP-3 | 6 |

## Procedure

```
PROCEDURE DIVISION USING START-VAL LC STEP-VAL RESULT.
    COMPUTE RESULT = START-VAL + (STEP-VAL * LC)
        ON SIZE ERROR MOVE -1 TO RETURN-CODE
    END-COMPUTE
    GOBACK.
```

## Example

```java
// START-VAL = 100.00, LC = 5, STEP-VAL = 10.50
// RESULT = 100.00 + 5 * 10.50 = 152.50
Object[] results = CobolBridge.invokeTyped(
    method,
    new Object[]{new BigDecimal("100.00"), 5, new BigDecimal("10.50"), new BigDecimal("0.00")}
);
```

Expected result: 152.50