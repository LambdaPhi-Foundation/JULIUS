# @Binary Annotation

## Description

Marks a Java parameter as a COMP-5 binary value for COBOL marshalling.

## Syntax

```java
@Binary
```

## Type Mapping

| Java | Annotation | COBOL | Bytes |
|------|-----------|-------|-------|
| `int` | `@Binary` | `PIC S9(9) COMP-5` | 4 |

## Example

```java
@Binary
int years;
```

Maps to COBOL: `PIC S9(9) COMP-5`