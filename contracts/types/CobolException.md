# CobolException

## Description

Thrown when COBOL operations fail due to overflow, missing symbols, or other errors.

## Usage

```java
throw new CobolException("Error message");
throw new CobolException("Error message", cause);
```

## When Thrown

- COMP-3 precision overflow
- COMP-3 scale overflow
- Missing DLL
- Missing symbol
- Invalid COBOL return code