# LOOPCALC Test Vectors

## Test Vector 1: Basic Loop Calculation
| Parameter | Value | Annotation |
|-----------|-------|------------|
| startVal | 100.00 | @Comp3(digits=11, scale=2) |
| lc (count) | 5 | @Binary |
| stepVal | 10.50 | @Comp3(digits=11, scale=2) |
| result | 152.50 | @Comp3(digits=11, scale=2) |

**Expected:** 100.00 + 5 * 10.50 = 152.50

## Test Vector 2: Zero Count
| Parameter | Value | Annotation |
|-----------|-------|------------|
| startVal | 42.50 | @Comp3(digits=11, scale=2) |
| lc | 0 | @Binary |
| stepVal | 1.00 | @Comp3(digits=11, scale=2) |
| result | 42.50 | @Comp3(digits=11, scale=2) |

**Expected:** 42.50 + 0 * 1.00 = 42.50

## Test Vector 3: Zero Step
| Parameter | Value | Annotation |
|-----------|-------|------------|
| startVal | 50.00 | @Comp3(digits=11, scale=2) |
| lc | 10 | @Binary |
| stepVal | 0.00 | @Comp3(digits=11, scale=2) |
| result | 50.00 | @Comp3(digits=11, scale=2) |

**Expected:** 50.00 + 10 * 0.00 = 50.00

## Test Vector 4: Large Values
| Parameter | Value | Annotation |
|-----------|-------|------------|
| startVal | 999999.99 | @Comp3(digits=11, scale=2) |
| lc | 100 | @Binary |
| stepVal | 0.01 | @Comp3(digits=11, scale=2) |
| result | 1000000.00 | @Comp3(digits=11, scale=2) |

**Expected:** 999999.99 + 100 * 0.01 = 1000000.00