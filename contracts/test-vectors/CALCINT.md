# CALCINT Test Vectors

## Test Vector 1: Basic Interest Calculation
| Parameter | Value | Annotation |
|-----------|-------|------------|
| principal | 1000.00 | @Comp3(digits=11, scale=2) |
| rate | 0.0500 | @Comp3(digits=5, scale=4) |
| years | 10 | @Binary |
| interest | 500.00 | @Comp3(digits=11, scale=2) |

**Expected:** 1000.00 * 0.0500 * 10 = 500.00

## Test Vector 2: Zero Rate
| Parameter | Value | Annotation |
|-----------|-------|------------|
| principal | 5000.00 | @Comp3(digits=11, scale=2) |
| rate | 0.0000 | @Comp3(digits=5, scale=4) |
| years | 5 | @Binary |
| interest | 0.00 | @Comp3(digits=11, scale=2) |

**Expected:** 5000.00 * 0.0000 * 5 = 0.00

## Test Vector 3: Zero Years
| Parameter | Value | Annotation |
|-----------|-------|------------|
| principal | 2500.00 | @Comp3(digits=11, scale=2) |
| rate | 0.0750 | @Comp3(digits=5, scale=4) |
| years | 0 | @Binary |
| interest | 0.00 | @Comp3(digits=11, scale=2) |

**Expected:** 2500.00 * 0.0750 * 0 = 0.00

## Test Vector 4: Large Values
| Parameter | Value | Annotation |
|-----------|-------|------------|
| principal | 99999.99 | @Comp3(digits=11, scale=2) |
| rate | 0.9999 | @Comp3(digits=5, scale=4) |
| years | 99999 | @Binary |
| interest | ~499945000.05 | @Comp3(digits=11, scale=2) |

**Expected:** 99999.99 * 0.9999 * 99999 ≈ 499945000.05

---

## Test Vector 5: Rounding Test (ROUNDED)
| Parameter | Value | Annotation |
|-----------|-------|------------|
| principal | 100.00 | @Comp3(digits=11, scale=2) |
| rate | 0.0050 | @Comp3(digits=5, scale=4) |
| years | 1 | @Binary |
| interest | 0.01 | @Comp3(digits=11, scale=2) |

**Expected:** 100.00 * 0.0050 * 1 = 0.50, rounded to 0.01 (scale=2)
Note: COBOL ROUNDED rounds half away from zero