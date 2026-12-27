# ACCTSTATE Test Vectors

## Test Vector 1: INIT Action
| Parameter | Value | Annotation |
|-----------|-------|------------|
| actionCode | 1 | @Binary |
| ctxData | 64-byte zeroed buffer | @Context(bytes=64) |
| Expected ACCT-NUM | 1001 | PIC 9(6) |
| Expected ACCT-BAL | 0.00 | PIC S9(7)V99 COMP-3 |
| Expected ACCT-STAT | "IN" | PIC X(2) |

## Test Vector 2: READ Action (after INIT)
| Parameter | Value | Annotation |
|-----------|-------|------------|
| actionCode | 2 | @Binary |
| ctxData | (context from INIT) | @Context(bytes=64) |
| Expected ACCT-STAT | "RD" | PIC X(2) |

## Test Vector 3: UPDATE Action
| Parameter | Value | Annotation |
|-----------|-------|------------|
| actionCode | 3 | @Binary |
| ctxData | (context from INIT) | @Context(bytes=64) |
| Expected ACCT-STAT | "UP" | PIC X(2) |

## Test Vector 4: Invalid Action Code
| Parameter | Value | Annotation |
|-----------|-------|------------|
| actionCode | 99 | @Binary |
| ctxData | (context from INIT) | @Context(bytes=64) |
| Expected ACCT-STAT | "ER" | PIC X(2) |

## Expected State After INIT
| Field | Value |
|-------|-------|
| ACCT-NUM | 1001 |
| ACCT-BAL | 0.00 |
| ACCT-STAT | "IN" |