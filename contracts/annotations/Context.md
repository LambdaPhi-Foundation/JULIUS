# @Context Annotation

## Description

Marks a Java parameter as a caller-owned state buffer (CobolContext) for COBOL programs with state.

## Syntax

```java
@Context(bytes = N)
```

| Attribute | Description |
|-----------|-------------|
| `bytes` | Size of the context buffer in bytes |

## Example

```java
@Context(bytes = 64)
MemorySegment ctxData;
```

Maps to COBOL: Group item in `LINKAGE SECTION`

## Usage Notes

- State lives in a `CobolContext` owned by the caller, not in `WORKING-STORAGE`
- Programs with state take an action code to initialize a new context
- The buffer size must match between Java and COBOL