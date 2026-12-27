# Shared Contracts

This directory contains the shared contracts for the COBOL-on-JVM Bridge project,
agreed first before any implementation changes are made.

## Directory Structure

| File/Directory | Contents |
|----------------|----------|
| `annotations/` | `@CobolBacked`, `@Comp3`, `@Binary`, `@Context` annotations |
| `types/` | `CobolContext`, `CobolException` types |
| `bridge/` | `CobolBridge.bootstrap` signature documentation |
| `programs/` | `CALCINT`, `ACCTSTATE`, `LOOPCALC` program signatures |
| `test-vectors/` | Inputs and expected outputs from real COBOL runs |

## Contract Rules

1. All contracts must be agreed upon before any implementation changes.
2. Changing a contract requires agreement from all workstream owners.
3. Changes must be documented here before implementation.
