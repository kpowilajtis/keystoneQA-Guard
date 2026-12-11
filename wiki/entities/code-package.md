---
title: Code package
type: entity
summary: eu.keystoneqa.guard.code implements the code.* checks, with ArchUnit on compiled classes (CodeRules) and with a small Java tokenizer on the test sources (JavaSource, SourceChecks).
sources:
  - src/main/java/eu/keystoneqa/guard/code
  - src/main/java/eu/keystoneqa/guard/engine/KeystoneCodeGuard.java
  - docs/checks.md
updated: 2026-12-09
---

# Code package

`eu.keystoneqa.guard.code` implements the seven `code.*` checks of the [code guard](code-guard.md). Four of them
(`forbidden-apis`, `naming`, `no-test-order-dependency`, `assertions-library`) analyse the compiled test classes
with ArchUnit in `CodeRules`. Three (`todo-has-issue`, `no-hardcoded-urls`, `no-hardcoded-credentials`) need comments
and literals, which do not survive compilation, so `SourceChecks` runs them on Java sources tokenised by
`JavaSource`. The tokenizer is also used by `steps.max-length` in the [steps package](steps-package.md) and by the
resource checks of the [references package](references-package.md).

## Classes

| Class | Responsibility |
|---|---|
| [`JavaSource`](../../src/main/java/eu/keystoneqa/guard/code/JavaSource.java) | Tokenises one `.java` file (comments, strings, identifiers, symbols with their line), finds the package and counts statements of a method. |
| [`SourceChecks`](../../src/main/java/eu/keystoneqa/guard/code/SourceChecks.java) | The three source-based checks, and `inAny` (package against ArchUnit package patterns). |
| [`CodeRules`](../../src/main/java/eu/keystoneqa/guard/code/CodeRules.java) | The four class-based checks. |

## How Java sources are analysed

`JavaSource.readAll(root)` walks the test sources (`keystoneqa.guard.test-sources`, default `src/test/java`), sorted
by path; a missing root gives an empty list. Each file is read as UTF-8 and split by a hand-written lexer. It is not a
parser: it builds no syntax tree and accepts any input.

| Token kind | Produced for |
|---|---|
| `COMMENT` | `//` comments, and each non-empty line of a `/* */` block with leading `*` removed, one token per line so line-based checks see the right line |
| `STRING` | `"..."` literals (ending at the closing quote or the end of the line) and `"""` text blocks; escapes kept |
| `CHAR` | `'...'` literals |
| `NUMBER` | a digit followed by letters, digits, `_` or `.` |
| `IDENTIFIER` | Java identifiers and keywords |
| `SYMBOL` | one character, or one of `== != <= >= -> :: && \|\| += -= *= /= ++ --` |

The package is the tokens between `package` and `;`; an annotation or `import` before any `package` means the
default package. Comment text is stored without the comment markers.

### Statement counting

`statementCount(methodName, parameterCount)` searches the non-comment tokens for `name (`, counts parameters as commas
outside nested `()` and `<>` plus one, skips a `throws` clause, and requires a `{` body; a `new Name(` call is not a
declaration. In the body it counts every `;` outside parentheses plus every `if`, `for`, `while`, `do`, `switch` and
`try`. The first matching declaration wins, so methods of the same name and arity in nested classes are not told
apart. Because semicolons inside parentheses are not counted, statements in a lambda block passed as an argument are
not counted either.

## Source checks

| Check id | Method | Algorithm |
|---|---|---|
| `code.todo-has-issue` | `todoHasIssue(sources, issuePattern)` | Each `COMMENT` token containing the word `TODO` or `FIXME` must also contain a match of `code.issue-pattern` on the same comment line. The message quotes the comment, collapsed to one line and cut to 80 characters. |
| `code.no-hardcoded-urls` | `noHardcodedUrls(sources, allowedUrls, allowedIn)` | Skips sources whose package matches `code.urls-allowed-in`. In every `STRING` token, each `https?://...` match (up to whitespace, quotes or angle brackets) that fully matches none of `code.allowed-urls` is reported. |
| `code.no-hardcoded-credentials` | `noHardcodedCredentials(sources, namePattern)` | Looks for the token sequence identifier, `=`, non-blank string literal, where the identifier fully matches `code.credential-name-pattern`. The value is never included in the message. |

The credential check only sees a literal that directly follows `=`: a field or variable initialiser, an assignment or
an annotation attribute. A credential passed as a method argument (for example to a map) is not found.

> [!WARNING]
> Contradiction: the [checks reference](../../docs/checks.md#codetodo-has-issue) shows the violation
> `TODO without an issue key: "// TODO poll the user service instead"`. `JavaSource` stores comment text without the
> `//` marker, so `SourceChecks.todoHasIssue` quotes `"TODO poll the user service instead"`.

## Class checks

All four use the ArchUnit `JavaClasses` imported by the [project scan](project-scan.md) and phrase violations in
ArchUnit's wording (`Method <a.B.c()> calls method <...> in (B.java:12)`) followed by advice.

| Check id | Method | Algorithm |
|---|---|---|
| `code.forbidden-apis` | `forbiddenApis(classes, apis)` | Each `code.forbidden-api-list` entry is parsed into a target. Classes in an `allowed-in` package, and the target class itself, are skipped. A class or package target reports every direct dependency on it (array types resolved to their component); a member target (`Type#method`, `Type#new` for constructors) reports every method or constructor access with that name on that owner. Duplicates are removed. |
| `code.naming` | `naming(classes, rules, packages)` | For each `code.naming-rules` entry (null or blank values skipped), the value is a layer name (`steps`, `domain`, `perf` of `architecture.packages`) or an ArchUnit package pattern. Every non-anonymous class whose simple name ends with the suffix and is longer than it must reside in a matching package. |
| `code.no-test-order-dependency` | `noTestOrderDependency(classes)` | Reports `@TestMethodOrder`, `@Order` and JUnit 4 `@FixMethodOrder` on classes and members, and `static final` fields (not synthetic, not starting with `$`) holding mutable state: an array, a type from a fixed list (mutable `java.util` collections and maps, concurrent collections, atomics, `StringBuilder`, `StringBuffer`), or a collection interface when the class's static initializer constructs a mutable type assignable to it. |
| `code.assertions-library` | `assertionsLibrary(classes, stepsPackage, library, banned, bannedInSteps)` | Detects the `assert` keyword through reads of the synthetic `$assertionsDisabled` field; reports method calls whose owner matches a `code.banned-assertions` entry anywhere, or a `code.banned-assertions-in-steps` entry from a class in `architecture.packages.steps`. Entries are classes or `pkg..` packages. |

The mutable-collection test for interface-typed fields is per class, not per field: any mutable construction in the
static initializer that is assignable to the field's interface marks the field. Non-final static fields are left to
`architecture.static-fields-are-final` in the [architecture package](architecture-package.md).

## See also

- [Code guard](code-guard.md)
- [Architecture package](architecture-package.md)
- [Steps package](steps-package.md)
- [References package](references-package.md)
- [Guard configuration](guard-config.md)
