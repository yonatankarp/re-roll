### 1. CLAUDE.md (append)

Fixture plugins without sdk/system failed StorePackTest and cost a user-prompted fix round.

Add:

```

## Kotlin test fixtures

- A test `plugin.yaml` that goes through the Store install check (packing, installing) must declare `sdk` and `system` like a shipped plugin, or the check refuses it. Copy those values from a shipped `plugin.yaml` of the same kind.
```

Evidence:

- follow-up: The new check fails in StorePackTest: the test plugin.yaml has no sdk or system, so the install check refuses it. Fix the fixtures, then let the checks run again.

From ticket `t-mxx2q9rx-7629`: Kotlin tools left from the TypeScript CLI: bot --avoid-endings, the narration tool, store packing

State: approved
