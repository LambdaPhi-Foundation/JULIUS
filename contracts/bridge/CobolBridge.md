# CobolBridge.bootstrap

## Signature

```java
public static MethodHandle bootstrap(
    MethodHandles.Lookup lookup,
    String name,
    MethodType type,
    String programName
)
```

## Parameters

| Parameter | Type | Description |
|-----------|------|-------------|
| `lookup` | MethodHandles.Lookup | Method lookup context |
| `name` | String | Method name |
| `type` | MethodType | Method type |
| `programName` | String | COBOL PROGRAM-ID |

## Returns

Returns a `MethodHandle` that links the Java method to the COBOL program via FFM.

## Usage

Called automatically by the Java agent when an annotated `@CobolBacked` method is first called.

## Responsibility

Runs on first call:
1. Reads the method's annotations
2. Loads the DLL from `cobol.dir`
3. Validates the signature
4. Returns a `CallSite`

## Example

```java
@CobolBacked("CALCINT")
public BigDecimal interest(BigDecimal principal, BigDecimal rate, int years, BigDecimal interestOut) {
    throw new UnsupportedOperationException("COBOL agent not loaded");
}
```

When `interest()` is first called, `CobolBridge.bootstrap` is invoked to link the method to `CALCINT.dll`.