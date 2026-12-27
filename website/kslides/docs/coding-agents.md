---
icon: lucide/bot
description: >-
  What kslides gives a coding agent, such as Claude Code or Codex, that writes presentations with it: a skill to
  install, llms.txt, and rules to keep in the presentation's repository.
---

# Using a coding agent

A coding agent, such as Claude Code or Codex, that writes presentations with kslides can read the project's
instructions as it works: a skill to install, `llms.txt`, and a block of rules to keep in the presentation's
repository. Then check what it wrote as you would check your own.

## Install the skill

The skill helps a coding agent:

- set up a project, from the template or in an existing Gradle build;
- choose between Markdown, HTML, and DSL slides, and write each without the escaping mistakes that break a build;
- configure decks through the global → presentation → slide cascade, with typed themes and font sizes before raw CSS;
- write a static site, serve the decks over HTTP, and iterate with live reload;
- embed code, Kotlin Playground, Mermaid, Kroki, and Lets-Plot content;
- present to a remote audience, and export decks to PDF;
- find why a build fails or a slide renders wrong.

Its Kotlin examples are these docs', which the kslides build compiles.

In Claude Code 2.1.275 or later:

```text
/plugin install kslides --marketplace kslides/kslides
```

In earlier versions, add the marketplace, then install the plugin:

```text
/plugin marketplace add kslides/kslides
/plugin install kslides@kslides
```

Or from a shell:

```bash
claude plugin marketplace add kslides/kslides
claude plugin install kslides@kslides
```

### Other coding agents

The skill is in the [Agent Skills](https://agentskills.io/) format, so another coding agent that reads the format can
use its directory,
[`plugins/kslides/skills/kslides`](https://github.com/kslides/kslides/tree/master/plugins/kslides/skills/kslides),
as it is. Copy it to where the coding agent reads skills, such as `.agents/skills/` in the presentation's repository
for Codex, or `.claude/skills/` for Claude Code. From the presentation's repository:

```bash
tmp=$(mktemp -d)
git clone --depth 1 https://github.com/kslides/kslides.git "$tmp"
mkdir -p .agents/skills
cp -R "$tmp/plugins/kslides/skills/kslides" .agents/skills/
```

## llms.txt

[`llms.txt`](https://www.kslides.com/llms.txt) tells a coding agent what kslides is, how its DSL nests, how its
configuration cascades, and the rules for its slide types, then links to these pages. Point a coding agent without
the skill at it before it starts. The rules below do that for every session.

## Rules for your presentation's AGENTS.md

A coding agent reads the instructions in a repository's `AGENTS.md` at the start of every session; Claude Code reads
`CLAUDE.md`, which can import it with a line reading `@AGENTS.md`. Paste this block into your presentation
repository's, so the coding agent reads the docs before it writes slides, and avoids the mistakes that break a build
or a deck:

```markdown
--8<-- "CodingAgent.txt:agents-md"
```

## Check what it wrote

Three checks show that the slides work:

1. **The decks build.** Run the deck's `main()`, or `./gradlew run`. A malformed `htmlSlide` stops the build with a
   message naming the deck, the line, and the fix, and a malformed font size throws `IllegalArgumentException` naming
   the property.

2. **The slides look right.** Open <http://localhost:8080/> while the server runs, and step through every slide that
   changed, fragments and vertical stacks included. With [dev mode](output.md#dev-mode-live-reload) on, the page reloads
   onto the same slide each time the app restarts.

3. **The published site works.** For a static site, check the deck under `docs/` from a static server, such as
   `python3 -m http.server --directory docs 8081`, rather than the Ktor one, since the two serve static files from
   different places: `docs/` and `src/main/resources/public/`.
   [Asset paths](output.md#asset-paths) explains which paths are relative to what.
