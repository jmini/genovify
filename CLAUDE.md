# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Project

Genovify (`fr.jmini.genovify`, GitHub `jmini/genovify`): a Kotlin DSL to write generators of Java source code. Public repository.
Kotlin only. Multi-module Gradle build (9.8 wrapper), versions in `gradle/libs.versions.toml`.
The build is made of convention plugins, each `build.gradle` lists the ones it uses: the published ones [`fr.jmini.gradle.*`](https://jmini.github.io/gradle-conventions/), and the ones of this project in `build-logic/src/main/groovy/buildlogic.*.gradle`. No `subprojects { }`.

**Read `docs/adr/` before changing what a record covers.** Correct or complete a record when the code evolves, without changing its decision. A changed decision is a new record that supersedes the old one, except if it is not in a release yet.

## Commands

```
./gradlew build                                   # compile + all tests (what CI runs)
./gradlew spotlessApply                           # format the Kotlin code, checked by build
./gradlew :genovify-java:check                    # one module: test + fixtureTest
./gradlew :genovify-java:test --tests '*ImportsTest'
./gradlew :dokkaGeneratePublicationHtml           # API documentation -> build/dokka/html/index.html
./gradlew asciidoctor                             # docs/ -> build/docs/html5/index.html, fails on a missing include
```

Built with a Java 21 toolchain, the libraries target Java 17. Releases go to Maven Central with JReleaser, see `docs/build.adoc`.

## Modules

| Module | Content |
|---|---|
| `genovify-core` | What does not depend on the generated language: `References`, `Scope`, `Name`, `BlockCreator`, layout, `SourceFile`, `GeneratedFolders` |
| `genovify-java` | The Java DSL, complete for the declarations and the statements |
| `genovify-java-beans` | Beans and their usual methods, written only with the public API of `genovify-java` |
| `genovify-testing` | `GeneratedFiles`: compares generated files with a source folder, and updates them |
| `genovify-kotlin`, `genovify-typescript` | Proofs of concept, not published |

`docs/architecture.adoc` explains how a file is rendered.

## Rules

- **Structure is code, expressions are text** (ADR 6). No function for an operator, a call or a field access. A convenience goes to another module as an extension function (ADR 9).
- **What declares a name returns it**, or gives it to the nested block (ADR 5).
- A type in a text is `type("com.foo.Bar")`: the text holds a marker until the file is rendered (ADR 7). Use `References.plain` for a text shown in a message.
- The Kotlin code has the standard format of ktlint, configured in `.editorconfig` only. Add a deviation only for a rule that ktlint can not correct. After a change of this file, run `./gradlew --stop`: the daemon keeps the values.
- `explicitApi()` is on: what is public has a KDoc if its name does not say everything.

## Documentation

- A reader can start with any page of `docs/`, except the decision records. Its first lines say what the page is for, and what a generator written with Genovify is, in one or two sentences or with an example. The details are links, not copies.
- Name the things, do not number the steps.
- One word for one thing: a _reference_ is a type in a text, a _marker_ is how it is written until the file is rendered; a _reusable part_ is an extension function which writes several elements of the code at once (ADR 9 calls it a _convenience_); _free text_ is only what is given to `code(..)`.
- `user-guide` has nothing optional: what is written in a generator goes to `java-dsl`, what is set in the build goes to `integration`.
- A decision record starts with its status and its date. The words that it needs are defined at the start of its section "Context". It does not present the project: `docs/adr/index.adoc` does.
- The setup in the README is a copy of `examples/currencies/build.gradle`, since GitHub does not render includes: change both. In `integration`, the build does not run the lines of `GeneratedFolders`, Spotless and JBang.
- After a change of a setup, and before a release, follow `user-guide` and `integration` from the rendered page, in an empty folder.

## Tests are the generators

- `test` runs the generators and compares with `src/fixture`. **On a difference it overwrites the file, then fails.** Inspect `git diff`, then run again: the second run passes if the output is stable.
- `fixtureTest` compiles `src/fixture` and runs the generated code. `test` must not depend on it, otherwise a broken generated file blocks its generator.
- `spotlessCheck` checks that the formatters change nothing in `src/fixture` (ADR 10). On a failure, change the generator or the formatter settings (`.settings/org.eclipse.jdt.core.prefs`, `.editorconfig`). Formatting them with `spotlessApply` makes `test` fail.
- Never edit a generated file. In `src/fixture`, only `fixture/model` and `Account.kt` are written by hand.
- `GeneratedFiles.assertFolderUpToDate` **deletes** the files which are not generated any more: same extension as a generated file, in a folder which has one. If nothing is generated in a folder any more, delete its files by hand.
- `JavaSyntaxTest` uses JavaParser as the checklist of the syntax: a new kind of node must be generated by a test. Update `docs/java-coverage.adoc` too.
- `UserGuideTest` has the examples of `docs/java-dsl.adoc`, included by tag.
- `examples/currencies` is the project of `docs/user-guide.adoc`: a separate Gradle build, written as the project of a user. `check` runs its test and its program. The test, the end of `build.gradle` (tag `test`) and the JBang lines (tag `jbang`) are for `docs/integration.adoc`, the guide excludes these tags.
