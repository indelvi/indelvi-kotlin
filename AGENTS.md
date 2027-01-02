# Agent instructions

<!-- BEGIN axiotypic/standards agents:shared v0.2.0 -->
## Shared conventions

Edit this synced block at its [source](https://github.com/axiotypic/standards/tree/main/standards/shared).
`check-agent-standards` rejects local edits. More specific repository instructions take precedence.

- **GitHub writing.** Before writing a commit message, issue, PR or comment, read
  [docs/agents/conventions.md](docs/agents/conventions.md). Before triaging, read
  [docs/agents/triage-labels.md](docs/agents/triage-labels.md).
- **Parallel work.** In a linked Git worktree or alongside other agents, use your own browser
  session and stop only processes you started. Change shared tools only when asked. Keep secrets
  and local settings in their original checkout.
- **Workflow pins.** Pin external `uses:` references to a full commit ID, of 40 or 64 characters,
  with the release in a comment, for example `owner/repo@<commit ID> # v1.2.3`.
  `check-agent-standards` reads the release of these standards from that comment.
- **Commit IDs.** They have 40 characters in some repositories and 64 in others. A script, check or
  record that reads one accepts both. Git cannot fetch or merge between the two formats, so compare
  files by their content.
- **pnpm.** Install pnpm itself, at the version `packageManager` names, and run `pnpm`. Do not use
  Corepack, which Node 26 does not include.
- **Code owners.** Name a person or a team that exists in `CODEOWNERS`. GitHub asks nobody to review
  for a name it does not know.
<!-- END axiotypic/standards agents:shared -->

This repository is public. Never add a private feed, package, repository name, URL, issue link or internal
identifier, and never commit a secret.

Read [CONTRIBUTING.md](CONTRIBUTING.md) first. It has the commands and the rules for code.

- **Check your work:** run `./gradlew build`, and `pnpm lint` if you changed a Markdown or YAML file.
- **Public API:** run `./gradlew updateKotlinAbi` after a change to what a library exports, and commit the `.api` file.
- **Android:** the libraries are plain Kotlin and use no Android class. The build checks that the oldest supported
  version of Android has each part of the Java library that they use.
- **Same behavior as the services:** a type here has the same values and the same JSON as Indelvi's services. Never
  give a missing or unknown value a meaning, such as the lowest rating. Test them with the examples from .NET, in
  `test-data/`. Do not edit those files here.
- **Dependencies:** a library has none at run time but kotlinx.serialization unless a maintainer agrees. Put every
  version in `gradle/libs.versions.toml`.
- **Build:** read [docs/agents/kotlin.md](docs/agents/kotlin.md) before you change how the libraries build. The files in
  `build-logic/src` are copies from axiotypic/standards.
- **Gradle plugins:** commit IDs here have 64 characters. Do not add a plugin that reads the Git history, unless you
  have checked that it works. Many use JGit, which does not support them.
- **Spelling:** use US English. Add a correct word to `cspell.yaml` rather than reword to avoid it.
- **Commits and pull requests:** use Conventional Commits, `type(scope): description`, with the library as the scope.
  Open pull requests as drafts.
- **AI authorship:** disclose it in pull requests and issues, never in files. Keep authorship credit.
  Before committing or posting on GitHub, remove AI session links, IDs and session trailers, including
  `Claude-Session`. Check pull requests, issues, comments, reviews, replies and quoted text.
