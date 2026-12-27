# @Comp3 Annotation

## Description

Marks a Java parameter or result field as a COMP-3 packed decimal value for COBOL marshalling.

## Syntax

```java
@Comp3(digits = N, scale = S)
```

| Attribute | Description |
|-----------|-------------|
| `digits` | Total number of digits (precision) |
| `scale` | Number of digits after the decimal point |

## Type Mapping

| Java | Annotation | COBOL | Bytes |
|------|-----------|-------|-------|
| `BigDecimal` | `@Comp3(digits, scale)` | `PIC S9(digits-scale)V9(scale) COMP-3` | `digits / 2 + 1` |

## Example

```java
@Comp3(digits = 11, scale = 2)
public BigDecimal principal;
```

Maps to COBOL: `PIC S9(7)V99 COMP-3` (7 + 2 = 9 digits before scale, 2 digits after)

## Validation Rules

- Every parameter declared with `@Comp3` must have `digits >= scale`
- Scale must be >= 0
- Digits must be >= 1
- Values exceeding declared digits throw before the call
- Values exceeding declared scale throw before the call (Java never rounds silently)