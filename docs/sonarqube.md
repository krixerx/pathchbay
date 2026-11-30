# SonarQube rules for the engine

This repository has no SonarQube scan in CI, but the engine's code is kept clean under the "Sonar way" profile. These are the rules it has already hit; write new code so they don't come back.

| Rule | What triggers it | How to write it here |
|---|---|---|
| S2178 | `&` or `\|` between booleans | Use `&&`/`\|\|`. Where both sides must run (constant-time login check in `config/AdminLogin`), compute each into a variable first, then combine. |
| S1845 | Two members whose names differ only by case, such as constant `METHOD` and method `method()` | Give the constant a longer name (`HTTP_METHOD`, `REQUEST_FORMATS`). |
| S5998 | A repeated group in a regex that Java matches recursively and can overflow the stack on long input | Make it possessive and non-capturing: `[a-z0-9]++(?:-[a-z0-9]++)*+`. Use `Drafts.SLUG` for slugs instead of a new literal. |
| S5852, S5850 | A regex that can backtrack a long time, or anchors in an ungrouped alternation such as `(^-+\|-+$)` | Use a small loop (`trimDashes`) or a regex without nested repetition. |
| S6218 | A record with an array component: the generated `equals`, `hashCode` and `toString` use the array reference | Override all three: `Arrays.equals`, `Arrays.hashCode`, and print only the length so file contents don't reach the logs. |
| S2259 | A value that may be null is dereferenced | Check for null, or use a helper with a fallback, such as `TestRunner.problem(e)` for exception messages. |

## Fixes that must not change stored data

- Don't rename a record method to `isX()`/`getX()` to please a rule: Jackson 2 treats it as a property and writes it into every stored version file (`soap12()` became `usesSoap12()`, not `isSoap12()`).
- Static constants are never serialized, so renaming them is safe. Record component names and `@JsonProperty` names are not: they are the stored JSON (`StoredContractJsonTest`).
- `Drafts.SLUG` is embedded in larger patterns in `config/Packages` that read `group(2)`, so it must never contain a capturing group.
