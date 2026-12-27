# CobolContext Type

## Description

State lives in a `CobolContext` owned by the caller, not in `WORKING-STORAGE`. Programs with state take an action code to initialize a new context.

## API

```java
public class CobolContext {
    private final Map<String, Object> state;

    public CobolContext(Map<String, Object> state) {
        this.state = state;
    }

    public Object get(String key) {
        return state.get(key);
    }

    public void put(String key, Object value) {
        state.put(key, value);
    }
}
```

## Usage

```java
// Create context
Map<String, Object> state = new HashMap<>();
CobolContext context = new CobolContext(context);

// Use context
context.put("ACTION_CODE", 1);
Object value = context.get("ACCT-NUM");
```

## Usage Pattern

COBOL programs with state take an action code:
1. Action code 1: Initialise a new context
2. Action code 2: Read/update existing context
3. Action code 3: Update context