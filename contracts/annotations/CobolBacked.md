# @CobolBacked Annotation

Marks a Java method as backed by a COBOL program. The annotation value declares
the COBOL program ID that implements the method.

## Syntax

```java
@CobolBacked("PROGRAM-ID")
```

## Example

```java
@CobolBacked("CALCINT")
public BigDecimal interest(
    @Comp3(digits = 11, scale = 2) BigDecimal principal,
    @Comp3(digits = 5, scale = 4) BigDecimal rate,
    @Binary int years
);
```

## Binding Rules
- The annotation value must match the COBOL PROGRAM-ID exactly
- The annotation value must match the .cbl file name
- The annotation value must match the DLL file name
- Use letters and digits only