package com.kslides

import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldNotBeEmpty
import io.kotest.matchers.ints.shouldBeLessThanOrEqual
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import io.kotest.matchers.string.shouldMatch
import io.kotest.matchers.string.shouldNotContain
import io.kotest.matchers.string.shouldStartWith
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.io.File
import java.text.Normalizer

// The coding-agent plugin's skill is what a presentation author's coding agent reads to write slides, and copies code
// from, so what it shows has to be what kslides ships. Each of its Kotlin blocks is a section of a docs snippet the
// build compiles, named in the comment above the block, as the docs site's pages include them; its links to the site
// and to its own files reach a page and the section they name; its front matter is what the Agent Skills format
// requires; and the marketplace lists the plugin, whose manifest names it as the skill is named, at the release the
// docs give. The AGENTS.md block the Using a coding agent page gives is checked here too, since a coding agent reads
// it in a presentation's repository, far from these docs. kslides-core's build.gradle.kts declares these files as the
// test task's inputs, since most of them are outside this module.
class AgentSkillTest : StringSpec() {
  // A fenced code block of a skill file, with its language and the snippet the comment above it names, if any.
  private class CodeBlock(
    val location: String,
    val language: String,
    val source: String?,
    val code: String,
  )

  private val root: File =
    generateSequence(File("").absoluteFile) { it.parentFile }.first { File(it, "settings.gradle.kts").isFile }

  private val skillDir = File(root, SKILL_DIR)

  private val skillFiles: List<File> get() = skillDir.walkTopDown().filter { it.isFile && it.extension == "md" }.toList()

  private fun json(path: String): JsonObject = Json.parseToJsonElement(File(root, path).readText()).jsonObject

  private fun JsonObject.string(key: String): String? = get(key)?.jsonPrimitive?.content

  // Each fenced code block in [file]. A block may sit indented in a list item.
  private fun codeBlocks(file: File): List<CodeBlock> {
    val lines = file.readLines()
    val blocks = mutableListOf<CodeBlock>()
    var index = 0
    while (index < lines.size) {
      val open = OPENING_FENCE.matchEntire(lines[index])
      if (open != null) {
        val end = (index + 1 until lines.size).firstOrNull { lines[it].trim() == FENCE } ?: lines.size
        val source = lines.getOrNull(index - 1)?.let { SNIPPET_COMMENT.matchEntire(it)?.groupValues?.get(1) }
        val code = lines.subList(index + 1, end).joinToString("\n")
        blocks += CodeBlock("${file.relativeTo(root)}:${index + 1}", open.groupValues[1], source, code)
        index = end
      }
      index++
    }
    return blocks
  }

  // The section a snippet names, file:section, as the docs site resolves it: the lines between its start and end
  // markers, without the markers of the sections inside it. The file is found from the snippet base paths, in order.
  private fun snippet(source: String): String? {
    val path = source.substringBeforeLast(':')
    val section = source.substringAfterLast(':')
    val file = SNIPPET_BASES.map { File(root, "$it/$path") }.firstOrNull { it.isFile }
    val lines = file?.readLines().orEmpty()
    val start = lines.indexOfFirst { "--8<-- [start:$section]" in it }
    val end = lines.indexOfFirst { "--8<-- [end:$section]" in it }
    return if (start < 0 || end < start) {
      null
    } else {
      lines.subList(start + 1, end).filterNot { SECTION_MARKER.containsMatchIn(it) }.joinToString("\n")
    }
  }

  // The AGENTS.md block the Using a coding agent page includes.
  private fun agentsBlock(): String = snippet(AGENTS_SNIPPET).orEmpty()

  // The anchors a Markdown page's headings get, slugified as Python-Markdown's toc extension does by default.
  private fun anchors(markdown: String): Set<String> {
    var inFence = false
    return markdown
      .lines()
      .filter { line ->
        if (line.trimStart().startsWith(FENCE)) inFence = !inFence
        !inFence && HEADING.matches(line)
      }.map { slugify(HEADING.matchEntire(it)!!.groupValues[1]) }
      .toSet()
  }

  private fun slugify(heading: String): String {
    val text = heading.replace(MARKDOWN_LINK, "$1").replace("`", "")
    val ascii = Normalizer.normalize(text, Normalizer.Form.NFKD).replace(NON_ASCII, "")
    return ascii
      .replace(NON_SLUG, "")
      .trim()
      .lowercase()
      .replace(SEPARATORS, "-")
  }

  // Whether a link to the docs site reaches a page it has, and the section the link names. Links to the Dokka API
  // reference, the example decks, and llms.txt reach files the docs workflow publishes beside the site's pages.
  private fun reachesSite(link: MatchResult): Boolean {
    val (path, anchor) = link.destructured
    val page = path.trimEnd('/')
    val file =
      listOf("$page.md", "$page/index.md")
        .map { File(root, "$DOCS_DIR/${it.removePrefix("/")}") }
        .firstOrNull { it.isFile }
    return PUBLISHED_ELSEWHERE.any { path == it || path.startsWith("$it/") } ||
      (file != null && (anchor.isEmpty() || anchor in anchors(file.readText())))
  }

  // The release the docs give, as kslides-core's Maven coordinate on the Installation page.
  private fun docsVersion(): String =
    RELEASE_COORDINATE
      .find(File(root, INSTALLATION_PAGE).readText())
      ?.groupValues
      ?.get(2)
      .orEmpty()

  init {
    "every Kotlin block in the skill should be the section of a compiled docs snippet the comment above it names" {
      val blocks = skillFiles.flatMap(::codeBlocks)
      blocks.shouldNotBeEmpty()

      blocks.filter { it.language == KOTLIN && it.source == null }.map { it.location }.shouldBeEmpty()
      blocks
        .filter { it.source != null }
        .filterNot { block -> snippet(block.source!!)?.trimIndent() == block.code.trimIndent() }
        .map { "${it.location}: not ${it.source} as it is" }
        .shouldBeEmpty()
    }

    "every snippet comment in the skill should name a section, above the block it fills" {
      skillFiles
        .flatMap { file ->
          val lines = file.readLines()
          lines.indices
            .filter { SNIPPET_COMMENT.matches(lines[it]) }
            .filter { lines.getOrNull(it + 1)?.startsWith(FENCE) != true }
            .map { "${file.relativeTo(root)}:${it + 1}" }
        }.shouldBeEmpty()
    }

    "every link the skill and the AGENTS.md block make to the docs site should reach a page, and the section it names" {
      val texts = skillFiles.map { it.relativeTo(root).path to it.readText() } + (AGENTS_SNIPPET to agentsBlock())
      val links = texts.flatMap { (name, text) -> SITE_LINK.findAll(text).map { name to it } }
      links.shouldNotBeEmpty()

      links
        .filterNot { (_, link) -> reachesSite(link) }
        .map { (name, link) -> "$name: ${link.value}" }
        .shouldBeEmpty()
    }

    "every link the skill makes to a file of its own should reach the file, and the section it names" {
      val links = skillFiles.flatMap { file -> LOCAL_LINK.findAll(file.readText()).map { file to it } }
      links.shouldNotBeEmpty()

      links
        .filterNot { (file, link) ->
          val (path, anchor) = link.destructured
          val target = File(file.parentFile, path)
          target.isFile && (anchor.isEmpty() || anchor in anchors(target.readText()))
        }.map { (file, link) -> "${file.name}: ${link.value}" }
        .shouldBeEmpty()
    }

    // The Agent Skills format's limits: a name that's the skill's directory's, of lowercase words, a description a
    // coding agent reads to decide when to use the skill, and a SKILL.md short enough to read whole.
    "the skill's front matter should name it as its directory is named, and describe it within the format's limits" {
      val text = File(skillDir, SKILL_FILE).readText()
      text shouldStartWith "---\n"
      val front = text.removePrefix("---\n").substringBefore("\n---\n")

      val name = Regex("""^name: (.+)$""", RegexOption.MULTILINE)
        .find(front)
        ?.groupValues
        ?.get(1)
        .orEmpty()
      name shouldBe skillDir.name
      name shouldMatch SKILL_NAME
      name.length shouldBeLessThanOrEqual MAX_NAME_LENGTH

      // A folded block: the indented lines after "description: >-", joined by spaces.
      val description =
        front
          .substringAfter("description: >-\n", "")
          .lines()
          .takeWhile { it.startsWith("  ") }
          .joinToString(" ") { it.trim() }
      description shouldNotBe ""
      description.length shouldBeLessThanOrEqual MAX_DESCRIPTION_LENGTH
      File(skillDir, SKILL_FILE).readLines().size shouldBeLessThanOrEqual MAX_SKILL_LINES
    }

    "the marketplace should list the plugin, whose manifest names it as the skill, at the release the docs give" {
      val marketplace = json(MARKETPLACE)
      val manifest = json(PLUGIN_MANIFEST)
      val name = manifest.string("name")
      name shouldBe skillDir.name

      val entry = marketplace["plugins"]!!.jsonArray.map { it.jsonObject }.single { it.string("name") == name }
      File(root, entry.string("source")!!).canonicalFile shouldBe File(root, PLUGIN_DIR).canonicalFile

      val version = docsVersion()
      version shouldNotBe ""
      manifest.string("version") shouldBe version
    }

    "every kslides coordinate in the skill should name the release the docs give" {
      val version = docsVersion()
      val coordinates = skillFiles.flatMap { file -> RELEASE_COORDINATE.findAll(file.readText()).map { file to it } }
      coordinates.shouldNotBeEmpty()

      coordinates
        .filterNot { (_, coordinate) -> coordinate.groupValues[2] == version }
        .map { (file, coordinate) -> "${file.name}: ${coordinate.value}" }
        .shouldBeEmpty()
    }

    // A coding agent reads the block in a presentation's own repository, where it nests under that AGENTS.md's
    // headings, where a relative link reaches nothing, and where a version number would go stale with the next release.
    "the AGENTS.md block should nest under a heading, hold no fence, link absolutely, and name no version" {
      val block = agentsBlock()
      block shouldStartWith "## "
      block shouldNotContain FENCE
      RELATIVE_LINK
        .findAll(block)
        .map { it.value }
        .toList()
        .shouldBeEmpty()
      VERSION_NUMBER
        .findAll(block)
        .map { it.value }
        .toList()
        .shouldBeEmpty()
    }
  }

  companion object {
    private const val PLUGIN_DIR = "plugins/kslides"
    private const val SKILL_DIR = "$PLUGIN_DIR/skills/kslides"
    private const val SKILL_FILE = "SKILL.md"
    private const val PLUGIN_MANIFEST = "$PLUGIN_DIR/.claude-plugin/plugin.json"
    private const val MARKETPLACE = ".claude-plugin/marketplace.json"
    private const val DOCS_DIR = "website/kslides/docs"
    private const val INSTALLATION_PAGE = "$DOCS_DIR/installation.md"
    private const val AGENTS_SNIPPET = "CodingAgent.txt:agents-md"
    private const val FENCE = "```"
    private const val KOTLIN = "kotlin"
    private const val MAX_NAME_LENGTH = 64
    private const val MAX_DESCRIPTION_LENGTH = 1024
    private const val MAX_SKILL_LINES = 500

    // Where a snippet's file is found, as zensical.toml's pymdownx.snippets base_path has it.
    private val SNIPPET_BASES =
      listOf(
        "kslides-core/src/test/kotlin/website",
        "kslides-export/src/test/kotlin/website",
        "kslides-letsplot/src/test/kotlin/website",
      )

    // What the docs workflow copies beside the Zensical pages: the Dokka API reference, the example decks, llms.txt.
    private val PUBLISHED_ELSEWHERE = listOf("api-docs", "docs", "llms.txt")

    private val OPENING_FENCE = Regex("""\s*```(\w*).*""")

    // The comment that names a code block's snippet: <!-- snippet: Output.kt:devmode -->
    private val SNIPPET_COMMENT = Regex("""<!-- snippet: (\S+:[a-z0-9-]+) -->""")
    private val SECTION_MARKER = Regex("""--8<-- \[(start|end):""")

    // A link to a page of the docs site, perhaps to a section of it: https://www.kslides.com/output/#asset-paths. The
    // path ends in a letter, digit, or slash, so the punctuation of the sentence around a bare URL isn't taken for it.
    private val SITE_LINK = Regex("""https://www\.kslides\.com/([\w./-]*[\w/])?(?:#([A-Za-z0-9_-]+))?""")

    // A link to a Markdown file of the skill's, perhaps to a section of it: styling.md#asset-paths
    private val LOCAL_LINK = Regex("""]\((?!https?:)([^)#\s]+\.md)(?:#([A-Za-z0-9_-]+))?\)""")
    private val RELATIVE_LINK = Regex("""]\((?!https?:)[^)]*\)""")
    private val RELEASE_COORDINATE = Regex("""com\.kslides:kslides-(core|letsplot|export):([0-9][0-9A-Za-z.-]*[0-9A-Za-z])""")
    private val VERSION_NUMBER = Regex("""\b\d+\.\d+\.\d+\b""")
    private val SKILL_NAME = Regex("""[a-z0-9]+(-[a-z0-9]+)*""")

    private val HEADING = Regex("""#{1,6}\s+(.+?)\s*#*\s*""")
    private val MARKDOWN_LINK = Regex("""\[([^]]*)]\([^)]*\)""")
    private val NON_ASCII = Regex("""[^\p{ASCII}]""")
    private val NON_SLUG = Regex("""[^\w\s-]""")
    private val SEPARATORS = Regex("""[-\s]+""")
  }
}
