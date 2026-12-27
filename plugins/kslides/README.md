# kslides Skill

A skill for coding assistants that write [reveal.js](https://revealjs.com) presentations with
[kslides](https://www.kslides.com/), the Kotlin DSL. It helps an assistant:

- set up a project, from the template or in an existing Gradle build;
- choose between Markdown, HTML, and DSL slides, and write each without the escaping mistakes that break a build;
- configure decks through the global → presentation → slide cascade, with typed themes and font sizes before raw CSS;
- write a static site, serve the decks over HTTP, and iterate with live reload;
- embed code, Kotlin Playground, Mermaid, Kroki, and Lets-Plot content;
- present to a remote audience, and export decks to PDF;
- find why a build fails or a slide renders wrong.

Its Kotlin examples are the documentation's, which the project's build compiles, and it describes the release its
version gives.

## Installing It

In Claude Code 2.1.275 or later:

```text
/plugin install kslides --marketplace kslides/kslides
```

In earlier versions, add the marketplace, then install the plugin:

```text
/plugin marketplace add kslides/kslides
/plugin install kslides@kslides
```

From a shell, `claude plugin marketplace add kslides/kslides`, then `claude plugin install kslides@kslides`.

The skill is in the [Agent Skills](https://agentskills.io/) format, so another assistant that reads that format can
use [`skills/kslides`](skills/kslides/) as it is: copy the directory to where the assistant reads skills.

See [Using a coding agent](https://www.kslides.com/coding-agents/) for the rules to keep in a presentation
repository's `AGENTS.md`.
