# ACCTSTATE Program Specification

## Program ID
ACCTSTATE

## Data Division

```
01  ACTION-CODE    PIC S9(9) COMP-5.
01  CTX-DATA       PIC X(64).
01  CTX-REDEF      REDEFINES CTX-DATA.
    05  ACCT-NUM   PIC 9(6).
    05  ACCT-BAL   PIC S9(7)V99 COMP-3.
    05  ACCT-STAT  PIC X(2).
    05  FILLER     PIC X(51).
```

## Parameters

| Parameter | Type | Annotation | COBOL | Bytes |
|-----------|------|-----------|-------|-------|
| ACTION-CODE | int | @Binary | PIC S9(9) COMP-5 | 4 |
| CTX-DATA | MemorySegment | @Context(bytes=64) | Group item | 64 |

## Action Codes

| Action | Meaning |
|--------|---------|
| 1 | INIT - Initialize a new context |
| 2 | READ - Read current state |
| 3 | UPDATE - Update context |

## Example

```java
// INIT
CobolContext context = new CobolContext(new HashMap<>());
Object[] result = CobolBridge.invokeTyped(
    method,
    new Object[]{1, context}
);
```

## State Management

State lives in a `CobolContext` owned by the caller, not in `WORKING-STORAGE`.
Programs with state take an action code so they can initialise a new context.