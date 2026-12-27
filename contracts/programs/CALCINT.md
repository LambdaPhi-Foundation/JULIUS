# CALCINT Program Specification

## Program ID
CALCINT

## Signature

```
PROCEDURE DIVISION USING PRINCIPAL RATE YEARS INTEREST-OUT.
```

## Parameters

| Parameter | Type | Annotation | COBOL | Bytes |
|-----------|------|-----------|-------|-------|
| PRINCIPAL | BigDecimal | @Comp3(digits=11, scale=2) | PIC S9(9)V99 COMP-3 | 6 |
| RATE | BigDecimal | @Comp3(digits=5, scale=4) | PIC S9V9(4) COMP-3 | 4 |
| YEARS | int | @Binary | PIC S9(9) COMP-5 | 4 |
| INTEREST-OUT | BigDecimal | @Comp3(digits=11, scale=2) | PIC S9(9)V99 COMP-3 | 6 |

## Behavior

Computes INTEREST-OUT = PRINCIPAL * RATE * YEARS with rounding.

On SIZE ERROR, moves 1 to RETURN-CODE.

## Example Call

```java
Object[] results = CobolBridge.invokeTyped(
    method,
    new Object[]{new BigDecimal("1000.00"), new BigDecimal("0.0500"), 10, new BigDecimal("0.00")}
);
```

Expected: interest = 500.00