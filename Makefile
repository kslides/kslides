.PHONY: default help stop clean clean-cache slides clean-slides build local-build lint detekt refresh tests \
        fatjar uber dist docker-scan deps process-resources versions versions-all dev-server kroki-start kroki-stop \
        pdf clean-pdf kdocs zizmor advisories check-site upgrade-site clean-site site \
        publish-local publish-local-snapshot publish-snapshot publish-maven-central upgrade-wrapper \
        release release-check release-tag release-promote _confirm-release _review-release-changes _tag-release \
        _check-gpg-env _check-maven-central-env _require-kroki _require-version _require-gradle-version

VERSION := $(shell sed -n 's/^version=\(.*\)/\1/p' gradle.properties)
GRADLE_VERSION := $(shell sed -n 's/^gradle-wrapper = "\(.*\)"/\1/p' gradle/libs.versions.toml)
GRADLE_SHA256_URL = https://services.gradle.org/distributions/gradle-$(GRADLE_VERSION)-bin.zip.sha256

WEBSITE_DIR := website
SITE_DIR    := $(WEBSITE_DIR)/kslides
KROKI_DIR   := kroki

REPO_URL := https://github.com/kslides/kslides
# `make release` publishes only from a clean, up-to-date checkout of this branch whose GitHub CI has passed: develop,
# where pull requests go, or master for a hotfix (RELEASE_BRANCH=master; the Hotfixes section of CLAUDE.md).
RELEASE_BRANCH ?= develop
# The default branch, which holds the last release and which the docs site deploys from. `make release` fast-forwards it
# to the release (release-promote), and nothing else moves it but a hotfix/ branch's pull request.
RELEASED_BRANCH := master
# The artifacts every release publishes to Maven Central, as com.kslides:<artifact>, at one version. release-check and
# the release's confirmation read them from here.
MAVEN_ARTIFACTS := kslides-core kslides-letsplot kslides-export
MAVEN_CENTRAL_URL := https://repo1.maven.org/maven2/com/kslides
# VERSION as a regex, its dots escaped
VERSION_RE = $(subst .,\.,$(VERSION))
# Prints the previous release's tag. It starts at HEAD and skips VERSION's own tag, which may be there already, rather
# than starting at HEAD^: that is only HEAD's first parent, so when HEAD merges a patch release back into develop, it
# would miss the patch's tag.
PREVIOUS_TAG = git describe --tags --abbrev=0 --exclude '$(VERSION)' HEAD 2>/dev/null
# What CHANGELOG.md and RELEASE_NOTES.md put between a release's version and its date: `## [1.5.2] — 2026-11-10`.
DATE_SEP := —
# The files a release bumps to the new version (the Releasing section of CLAUDE.md); release-check fails if one doesn't
# mention VERSION, or still has the previous release's version where a release bumps it. Keep this list in step with
# that section. The coding-agent plugin's manifest and skill name the release they describe.
RELEASE_VERSION_FILES := README.md llms.txt CLAUDE.md website/kslides/docs/installation.md \
	website/kslides/docs/extensions/letsplot.md plugins/kslides/.claude-plugin/plugin.json \
	plugins/kslides/skills/kslides/SKILL.md
# The CI jobs that must have passed for the release commit, as workflow-file/job-name, separated by semicolons since
# job names hold spaces. make release itself runs only the tests and the build, so these are what cover the Dokka
# build, the workflow audit, and the docs site's build. Its deploy isn't here, since docs.yml deploys from master alone,
# which gets the release last; a hotfix's deploy is among HEAD's checks, all of which must have passed anyway. The
# workflow file tells apart jobs with the same name. Renaming one of these jobs, or adding a check a release should
# wait for, means updating this list. CodeQL (GitHub's default setup, which runs as the dynamic workflow codeql) is
# off until it supports Kotlin 2.5; when it is back on, append ;codeql/Analyze (java-kotlin);codeql/Analyze (actions).
RELEASE_REQUIRED_JOBS := ci.yml/Build & Test;dokka.yml/Build Dokka docs;zizmor.yml/Audit GitHub Actions;\
	docs.yml/Build site

# The signing key's passphrase comes from the keychain entry gradle-signing-password (account gpg-signing), added with
#   security add-generic-password -a gpg-signing -s gradle-signing-password -T "" -w
# -T "" trusts no app with the entry, so macOS asks before every read, this Makefile's included. Without it, the
# security command that adds the entry can read it again silently, and so can any build script that runs it.
GPG_ENV = \
	ORG_GRADLE_PROJECT_signingInMemoryKey="$$(gpg --armor --export-secret-keys $$GPG_SIGNING_KEY_ID)" \
	ORG_GRADLE_PROJECT_signingInMemoryKeyId="$$GPG_SIGNING_KEY_ID" \
	ORG_GRADLE_PROJECT_signingInMemoryKeyPassword=$$(security find-generic-password -a "gpg-signing" -s "gradle-signing-password" -w)

# Maven Central's credentials, a user token's name and password from central.sonatype.com, from the macOS keychain, as
# the signing key's passphrase is: the maven-central-username and maven-central-password entries (account
# maven-central), shared by every repository that publishes this way. They reach only the publishing commands, as the
# vanniktech plugin's mavenCentralUsername and mavenCentralPassword, never ~/.gradle/gradle.properties, which every
# Gradle build on the machine is given. Add them once with
#   security add-generic-password -a maven-central -s maven-central-username -T "" -w
#   security add-generic-password -a maven-central -s maven-central-password -T "" -w
# each of which asks for the value, so it stays out of the shell's history, and trusts no app with it (-T "", as for
# the passphrase above). To replace an entry, delete it first: security delete-generic-password -a <account> -s <entry>.
MAVEN_CENTRAL_ENV = \
	ORG_GRADLE_PROJECT_mavenCentralUsername="$$(security find-generic-password -a "maven-central" -s "maven-central-username" -w)" \
	ORG_GRADLE_PROJECT_mavenCentralPassword="$$(security find-generic-password -a "maven-central" -s "maven-central-password" -w)"

default: help

help:  ## Show this help (list of targets)
	@awk 'BEGIN {FS = ":.*?## "; printf "Usage: make <target>\n\nTargets:\n"} \
		/^[a-zA-Z0-9_-]+:.*?## / {printf "  \033[36m%-24s\033[0m %s\n", $$1, $$2}' \
		$(MAKEFILE_LIST)

stop:  ## Stop the Gradle daemon
	./gradlew --stop

clean:  ## Remove Gradle build artifacts
	./gradlew clean

clean-cache: clean  ## Clean and delete the Gradle configuration cache
	rm -rf .gradle/configuration-cache

# clean-slides runs in the recipe rather than as a prerequisite so it can only follow the Kroki
# check, even under make -j: a missing server fails the target before anything is deleted.
slides: _require-kroki  ## Regenerate the example slides under docs/ (needs kroki-start)
	@$(MAKE) --no-print-directory clean-slides
	./gradlew :kslides-examples:writeDocs

clean-slides:  ## Remove the generated example slides under docs/
	rm -rf docs/demo1 docs/kroki docs/letsPlot docs/playground docs/*.html

build: clean  ## Clean and build (skips tests)
	./gradlew build -x test

local-build: clean  ## Clean and build using Maven Local artifacts
	./gradlew build -PuseMavenLocal=true -x test

lint: detekt  ## Run Detekt and Kotlinter lint on main and test sources
	./gradlew lintKotlinMain lintKotlinTest

detekt:  ## Run Detekt static analysis
	./gradlew detekt

refresh:  ## Refresh dependencies and build (skips tests)
	./gradlew --refresh-dependencies build -x test

tests:  ## Clean test results and re-run the test suite
	./gradlew cleanTest test --no-build-cache

fatjar:  ## Build the executable fat JAR for kslides-examples
	./gradlew buildFatJar

uber: fatjar  ## Build the fat JAR and run the example presentation
	java -jar kslides-examples/build/libs/kslides.jar

dist:  ## Assemble the distribution via installDist
	./gradlew installDist

# kslides ships no image, so this scans the example app's runtime dependencies, one JAR each, from installDist's lib/.
# Not the fat JAR: buildFatJar merges the dependencies and drops the metadata that names them, leaving Docker Scout a
# handful of the 150-odd packages. kslides-export (Playwright) is not on the example app's classpath, so not scanned.
docker-scan: dist  ## List the CVEs in the example app's runtime dependencies with Docker Scout
	@docker scout version >/dev/null 2>&1 || { echo "ERROR: Docker Scout not found (it ships with Docker Desktop)" >&2; exit 1; }
	docker scout cves fs://kslides-examples/build/install/kslides-examples/lib

deps:  ## Print the Gradle dependency tree
	./gradlew -q dependencies

process-resources:  ## Run kslides-core processResources (grafts reveal.js assets)
	./gradlew :kslides-core:processResources

# dependencyUpdates is marked incompatible with the configuration cache (kslides.stable-versions), so a run with the
# cache on builds an entry only to discard it, and says so. --no-configuration-cache skips the cache for this run
# instead. Only the root task runs: it merges every module's report, where the unqualified name would also print each
# module's own. kslides.stable-versions gives the task a formatter that lists only what is behind; versions-all names
# the plugin's own plain report, which also lists everything up to date.
versions:  ## List the dependencies with newer versions, and any that could not be checked
	./gradlew :dependencyUpdates --no-configuration-cache --no-parallel

versions-all:  ## The plugin's full dependency report, up-to-date dependencies included
	./gradlew :dependencyUpdates --no-configuration-cache --no-parallel --output-formatter=plain

dev-server:  ## Run the live-reload dev loop (watch sources, rebuild, reload the browser)
	./kslides-dev.sh --task :kslides-examples:run --watch kslides-examples/src

kroki-start:  ## Start a local Kroki diagram server on port 8000 (docker-compose)
	cd $(KROKI_DIR) && docker-compose up -d

kroki-stop:  ## Stop the local Kroki diagram server
	cd $(KROKI_DIR) && docker-compose down

# The example deck's Kroki diagrams render through the local Kroki server (make kroki-start).
pdf:  ## Export the example presentations to PDF in build/pdf (optionally DECK=<name>)
	./gradlew :kslides-examples:exportPdf $(if $(DECK),-Pdeck=$(DECK))

clean-pdf:  ## Remove the exported PDFs
	rm -rf build/pdf

kdocs:  ## Generate Dokka HTML API docs
	./gradlew :dokkaGenerate

zizmor:  ## Audit the GitHub Actions workflows with zizmor
	@command -v zizmor >/dev/null 2>&1 || { echo "ERROR: zizmor not found (brew install zizmor, or uv tool install zizmor)" >&2; exit 1; }
	zizmor .

# The libraries the published modules and the example app ship, against GitHub's advisory database and the security
# advisories each library's own project has published, which the database, and so Dependabot, can lack. It fails when
# one applies. The com.pambrose.advisories Gradle plugin does the work, through gh, which has to be logged in (or
# GH_TOKEN set).
advisories:  ## Check the shipped libraries against their projects' security advisories
	./gradlew advisories

check-site:  ## Check for outdated website dependencies
	cd $(WEBSITE_DIR) && env -u VIRTUAL_ENV uv lock --upgrade --dry-run

upgrade-site:  ## Upgrade the website dependencies
	cd $(WEBSITE_DIR) && env -u VIRTUAL_ENV uv lock --upgrade

clean-site:  ## Remove the Zensical site artifacts
	rm -rf $(SITE_DIR)/site $(SITE_DIR)/.cache

site: clean-site  ## Serve the Zensical docs site locally
	cd $(SITE_DIR) && env -u VIRTUAL_ENV uv run zensical serve

publish-local: _require-version ## Publish artifacts to Maven Local
	./gradlew publishToMavenLocal

publish-local-snapshot: _require-version ## Publish a -SNAPSHOT build to Maven Local
	./gradlew -PoverrideVersion=$(VERSION)-SNAPSHOT publishToMavenLocal

# publish-snapshot stages a -SNAPSHOT build to the Sonatype snapshots repo (vanniktech routes
# -SNAPSHOT versions there automatically). publish-maven-central uses the *AndRelease* variant
# to both stage and auto-release the version on the Central Portal — do not "fix" the asymmetry.
publish-snapshot: _require-version _check-gpg-env _check-maven-central-env ## Stage a signed -SNAPSHOT to Sonatype snapshots
	$(GPG_ENV) $(MAVEN_CENTRAL_ENV) ./gradlew -PoverrideVersion=$(VERSION)-SNAPSHOT publishToMavenCentral

publish-maven-central: _require-version _check-gpg-env _check-maven-central-env ## Stage and release a signed build to Maven Central
	$(GPG_ENV) $(MAVEN_CENTRAL_ENV) ./gradlew publishAndReleaseToMavenCentral

# Publishes nothing: it fails unless this checkout is fit to publish VERSION. The local checks run first, then the
# network ones (GitHub's CI checks for HEAD, Maven Central). A bumped file also fails if it still has the previous
# release's version (the CHANGELOG section below VERSION's) where a release bumps it: a com.kslides coordinate, the
# version catalog's kslides entry, README's "`kslides` X.Y.Z is published", llms.txt's "(latest: X.Y.Z)", or CLAUDE.md's
# current version, tag, and GitHub release. Historical mentions, such as "added in 1.3.0", don't match. And every CI
# check passing isn't enough, since with [skip ci] or a disabled workflow a lone third-party check can be the whole
# list: each RELEASE_REQUIRED_JOBS job must also have run for HEAD and passed. The Base branch check doesn't count: it
# judges a pull request's base, not the commit, and one opened from develop into master by mistake fails it on
# develop's own commit, even once closed. A network check that gets no clear answer fails. origin is asked for
# VERSION's tag alone, since fetching every tag fails if any local one differs from origin's. CHANGELOG.md's [Unreleased]
# link compares with develop, since GitHub takes HEAD to be the default branch, master, which holds only what is released.
release-check: _require-version _check-gpg-env _check-maven-central-env  ## Fail unless this checkout is fit to publish VERSION
	@case "$(VERSION)" in *SNAPSHOT*|*-rc*|*-beta*|*-alpha*) \
		echo "ERROR: $(VERSION) is a pre-release; make release publishes final versions" >&2; exit 1;; esac
	@test -z "$$(git status --porcelain)" \
		|| { echo "ERROR: the working tree is dirty; commit or stash first" >&2; exit 1; }
	@branch=$$(git rev-parse --abbrev-ref HEAD); [ "$$branch" = "$(RELEASE_BRANCH)" ] \
		|| { echo "ERROR: releases are cut from $(RELEASE_BRANCH), not $$branch" >&2; exit 1; }
	@git fetch -q origin $(sort $(RELEASE_BRANCH) $(RELEASED_BRANCH)) \
		&& [ "$$(git rev-parse HEAD)" = "$$(git rev-parse origin/$(RELEASE_BRANCH))" ] \
		|| { echo "ERROR: HEAD is not origin/$(RELEASE_BRANCH); pull or push first" >&2; exit 1; }
	@git merge-base --is-ancestor origin/$(RELEASED_BRANCH) HEAD \
		|| { echo "ERROR: origin/$(RELEASED_BRANCH) has commits HEAD lacks, so it can't fast-forward to the release;" \
			"merge it into $(RELEASE_BRANCH) first (the Hotfixes section of CLAUDE.md)" >&2; exit 1; }
	@grep -qE '^## \[$(VERSION_RE)\] $(DATE_SEP) [0-9]{4}-[0-9]{2}-[0-9]{2}$$' CHANGELOG.md \
		|| { echo "ERROR: CHANGELOG.md has no dated '## [$(VERSION)] $(DATE_SEP) YYYY-MM-DD' section" >&2; exit 1; }
	@grep -qxF '[Unreleased]: $(REPO_URL)/compare/$(VERSION)...develop' CHANGELOG.md \
		&& grep -qxF '[$(VERSION)]: $(REPO_URL)/releases/tag/$(VERSION)' CHANGELOG.md \
		|| { printf 'ERROR: CHANGELOG.md needs the link references\n  [Unreleased]: %s\n  [%s]: %s\n' \
			"$(REPO_URL)/compare/$(VERSION)...develop" "$(VERSION)" "$(REPO_URL)/releases/tag/$(VERSION)" >&2; exit 1; }
	@date=$$(sed -n 's/^## \[$(VERSION_RE)\] $(DATE_SEP) \([0-9-]*\)$$/\1/p' CHANGELOG.md); \
	grep -qxF "## $(VERSION) $(DATE_SEP) $${date:-YYYY-MM-DD}" RELEASE_NOTES.md \
		|| { echo "ERROR: RELEASE_NOTES.md has no '## $(VERSION) $(DATE_SEP) $${date:-YYYY-MM-DD}' section, dated as CHANGELOG.md's is" >&2; exit 1; }
	@missing=$$(for f in $(RELEASE_VERSION_FILES); do grep -qF '$(VERSION)' "$$f" || echo "  $$f"; done); \
	[ -z "$$missing" ] || { printf 'ERROR: not bumped to $(VERSION) (the Releasing section of CLAUDE.md):\n%s\n' "$$missing" >&2; exit 1; }
	@prev=$$(awk -v h='## [$(VERSION)]' 'f && /^## \[/ { sub(/^## \[/, ""); sub(/\].*/, ""); print; exit } index($$0, h) == 1 { f = 1 }' CHANGELOG.md); \
	[ -n "$$prev" ] || { echo "ERROR: CHANGELOG.md has no release section below [$(VERSION)]" >&2; exit 1; }; \
	p=$$(printf '%s' "$$prev" | sed 's/\./\\./g'); \
	stale=$$(grep -nE "com\.kslides:kslides-[a-z]+:$$p([^0-9.]|\$$)|kslides = \"$$p\"|\`kslides\` $$p |\(latest: $$p\)|current version is \`$$p\`|tag \`$$p\`|release \`v$$p\`|\"version\": \"$$p\"" \
		$(RELEASE_VERSION_FILES) | sed 's/^/  /'); \
	[ -z "$$stale" ] || { printf 'ERROR: still at the previous version, %s (the Releasing section of CLAUDE.md):\n%s\n' "$$prev" "$$stale" >&2; exit 1; }
	@tagged=$$(git rev-parse -q --verify "refs/tags/$(VERSION)^{commit}"); \
	[ -z "$$tagged" ] || [ "$$tagged" = "$$(git rev-parse HEAD)" ] \
		|| { echo "ERROR: tag $(VERSION) is on another commit here. If $(VERSION) was published, finish its release (the" \
			"Releasing section of CLAUDE.md); if it never was, delete the tag: git tag -d $(VERSION)" >&2; exit 1; }
	@tagged=$$(git ls-remote origin "refs/tags/$(VERSION)" "refs/tags/$(VERSION)^{}") \
		|| { echo "ERROR: could not read origin's tags" >&2; exit 1; }; \
	tagged=$$(echo "$$tagged" | tail -n 1 | cut -f 1); \
	[ -z "$$tagged" ] || [ "$$tagged" = "$$(git rev-parse HEAD)" ] \
		|| { echo "ERROR: origin already has tag $(VERSION), on another commit; did someone create its GitHub release early?" >&2; exit 1; }
	@runs=$$(gh api "repos/{owner}/{repo}/commits/$$(git rev-parse HEAD)/check-runs" --paginate \
		--jq '.check_runs[] | "\(.status) \(.conclusion) \(.name)"') \
		|| { echo "ERROR: could not read HEAD's CI checks from GitHub; is gh logged in?" >&2; exit 1; }; \
	[ -n "$$runs" ] || { echo "ERROR: no CI checks have run for HEAD" >&2; exit 1; }; \
	failed=$$(echo "$$runs" | grep -Ev '^completed (success|skipped|neutral) |^[a-z_]+ [a-z_]+ Base branch$$' | sed 's/^/  /'); \
	[ -z "$$failed" ] || { printf 'ERROR: CI has not passed for HEAD:\n%s\n' "$$failed" >&2; exit 1; }
	@wfruns=$$(gh api "repos/{owner}/{repo}/actions/runs?head_sha=$$(git rev-parse HEAD)&per_page=100" \
		--jq '.workflow_runs[] | "\(.id) \(.path | sub(".*/"; ""))"') \
		|| { echo "ERROR: could not read HEAD's workflow runs from GitHub; is gh logged in?" >&2; exit 1; }; \
	jobs=$$(echo "$$wfruns" | while read -r id wf; do \
			[ -n "$$id" ] || continue; \
			gh api "repos/{owner}/{repo}/actions/runs/$$id/jobs?per_page=100" \
				--jq ".jobs[] | \"$$wf/\(.name) \(.conclusion)\"" || exit 1; \
		done) \
		|| { echo "ERROR: could not read the jobs of HEAD's workflow runs from GitHub" >&2; exit 1; }; \
	missing=$$(echo '$(RELEASE_REQUIRED_JOBS)' | tr ';' '\n' | sed 's/^ *//' | while read -r job; do \
		echo "$$jobs" | grep -qFx "$$job success" || echo "  $$job"; done); \
	[ -z "$$missing" ] || { printf 'ERROR: required CI jobs have not passed for HEAD:\n%s\n' "$$missing" >&2; exit 1; }
	@for a in $(MAVEN_ARTIFACTS); do \
		url="$(MAVEN_CENTRAL_URL)/$$a/$(VERSION)/$$a-$(VERSION).pom"; \
		code=$$(curl -sI -o /dev/null -w '%{http_code}' --max-time 30 "$$url"); \
		case "$$code" in \
			404) ;; \
			200) echo "ERROR: com.kslides:$$a:$(VERSION) is already on Maven Central; bump the version" >&2; exit 1;; \
			*) echo "ERROR: could not tell whether com.kslides:$$a:$(VERSION) is on Maven Central (HTTP $$code from $$url)" >&2; exit 1;; \
		esac; \
	done
	@echo "Ready to release $(VERSION) from $$(git rev-parse --short HEAD)"

# Asks before publishing, then tests again that RELEASED_BRANCH can fast-forward to HEAD, or already holds it: a hotfix
# can merge while the tests and the build run, and nothing after this can be taken back.
_confirm-release:
	@echo "About to publish $(VERSION). A Maven Central release can't be removed."
	@label="  Maven Central:"; for a in $(MAVEN_ARTIFACTS); do \
		printf '%-16s com.kslides:%s:%s\n' "$$label" "$$a" "$(VERSION)"; label=""; \
	done
	@echo "  Git tag:       $(VERSION), on $$(git rev-parse --short HEAD), pushed to origin"
	@echo "  $(RELEASED_BRANCH):        moved to the release if it isn't there yet, which deploys the docs site"
	@printf 'Continue? [y/N] ' && read ans && [ "$$ans" = "y" ] || { echo "Nothing published."; exit 1; }
	@git fetch -q origin $(RELEASED_BRANCH) \
		|| { echo "ERROR: could not fetch $(RELEASED_BRANCH) from origin. Nothing published." >&2; exit 1; }
	@git merge-base --is-ancestor origin/$(RELEASED_BRANCH) HEAD || git merge-base --is-ancestor HEAD origin/$(RELEASED_BRANCH) \
		|| { echo "ERROR: a commit reached origin/$(RELEASED_BRANCH) since release-check, so it can't fast-forward to the" \
			"release; merge it into $(RELEASE_BRANCH) first (the Hotfixes section of CLAUDE.md). Nothing published." >&2; exit 1; }

# The files that run on every Gradle call, an IDE's Gradle sync included, before any task does
BUILD_LOGIC_PATHS := buildSrc gradle gradlew gradlew.bat '*.gradle.kts' gradle.properties Makefile

# Every Gradle run executes the checkout's build scripts, and make tests its test code as well, and the publish step hands
# that code the signing key and the Maven Central token. A change merged with a stolen write token would run here, so
# before any Gradle run this lists the commits since the previous release and the build-logic files they changed, and
# asks to go on. A merge commit can hold code that neither of its branches has, such as in a conflict's resolution, so
# merges are listed too, with the files each one changed itself (git's --remerge-diff). The keychain entries ask before
# every read, and nothing reads them between release-check and the publish step, so a keychain dialog in that stretch is
# not this release's: deny it.
_review-release-changes:
	@prev=$$($(PREVIOUS_TAG)) \
		|| { echo "ERROR: no earlier release tag to compare HEAD with" >&2; exit 1; }; \
	echo "Commits since $$prev, whose code the tests, the build, and the publish step run:"; \
	git --no-pager log --format='  %h %as %s' "$$prev..HEAD"; \
	merges=$$(git log --merges --remerge-diff --stat=120 --format='  %h %s' "$$prev..HEAD") \
		|| { echo "ERROR: could not list what the merges since $$prev changed" >&2; exit 1; }; \
	if [ -n "$$merges" ]; then \
		echo "The merges among them, each with the files it changed itself, such as to resolve a conflict:"; echo "$$merges"; \
	fi; \
	changed=$$(git diff --stat=120 "$$prev..HEAD" -- $(BUILD_LOGIC_PATHS)); \
	if [ -n "$$changed" ]; then \
		echo "Build logic changed since $$prev (it runs on every Gradle call):"; echo "$$changed" | sed 's/^/  /'; \
	else \
		echo "No build logic changed since $$prev."; \
	fi; \
	echo "Nothing reads the keychain again until \"About to publish\"; deny any keychain dialog before then."; \
	printf 'Did you make or review every commit above? [y/N] '; \
	read ans && [ "$$ans" = "y" ] || { echo "Stopped before running Gradle."; exit 1; }

# Each step runs only if the one before it passed, so nothing is published until the checkout passes release-check, you
# confirm the commits since the previous release, and the advisory check (which runs the build scripts, so not before
# you confirm), the test suite and the release build (lint and Detekt included) pass. It then tags the commit in this
# checkout, publishes it to Maven Central, and pushes the tag, which the GitHub release attaches to; release-tag prints
# that as the next step. master moves last, since its push deploys the docs site, which tells readers to install
# VERSION. After a partial release, finish with the remaining targets, release-promote last: release-check refuses a
# version already on Maven Central.
release:  ## Gate, test, build, publish VERSION to Maven Central (asks first), tag it, then move master to it
	$(MAKE) release-check
	@$(MAKE) --no-print-directory _review-release-changes
	$(MAKE) advisories
	$(MAKE) tests
	$(MAKE) build
	@$(MAKE) --no-print-directory _confirm-release
	@$(MAKE) --no-print-directory _tag-release
	$(MAKE) publish-maven-central
	$(MAKE) release-tag
	$(MAKE) release-promote

# Tags HEAD as VERSION, in this checkout only, just before make release publishes it. The publish step can fail after the
# upload, when Maven Central still publishes the version, and by the time the release is finished HEAD may have moved, so
# the tag is what records the published commit. It is lightweight, as the earlier releases' tags are. One already on
# HEAD, from a release that stopped partway, is kept.
_tag-release: _require-version
	@tagged=$$(git rev-parse -q --verify "refs/tags/$(VERSION)^{commit}"); \
	if [ -z "$$tagged" ]; then \
		git tag "$(VERSION)"; \
	elif [ "$$tagged" != "$$(git rev-parse HEAD)" ]; then \
		echo "ERROR: tag $(VERSION) is on another commit. Nothing published." >&2; exit 1; \
	fi

# Pushes the tag make release put on the commit it published. It never adds one, since HEAD may have moved since then. It
# prints what is left to do by hand, rather than make release doing so at its end, so that a release that stops at
# release-promote, or is finished by hand, says so too.
release-tag: _require-version  ## Push VERSION's tag (make release adds it before publishing, and runs this after)
	@tagged=$$(git rev-parse -q --verify "refs/tags/$(VERSION)^{commit}"); \
	if [ -z "$$tagged" ]; then \
		echo "ERROR: there is no tag $(VERSION) here. make release adds it just before publishing; if you published some" \
			"other way, tag the commit you published: git tag $(VERSION) <commit>" >&2; exit 1; \
	elif [ "$$tagged" != "$$(git rev-parse HEAD)" ]; then \
		echo "ERROR: HEAD isn't the commit tagged $(VERSION); check that one out: git switch --detach $(VERSION)" >&2; exit 1; \
	fi; \
	git push --quiet origin "refs/tags/$(VERSION)" \
		&& echo "Pushed tag $(VERSION), on $$(git rev-parse --short HEAD)"
	@echo
	@echo "$(VERSION) can take up to 30 minutes to appear on Maven Central. Once $(RELEASED_BRANCH) has it (release-promote), create"
	@echo "the GitHub release (tag $(VERSION), title v$(VERSION)) with a summary that ends with"
	@echo "  **Full Changelog**: $(REPO_URL)/compare/$$($(PREVIOUS_TAG))...$(VERSION)"
	@echo "  gh release create $(VERSION) --verify-tag --title v$(VERSION) --notes-file <notes>"
	@if [ "$(RELEASE_BRANCH)" = "$(RELEASED_BRANCH)" ]; then \
		echo "Then merge $(RELEASED_BRANCH) into develop, through a branch of develop (the Hotfixes section of CLAUDE.md)."; \
	fi
	@echo

# Fast-forwards RELEASED_BRANCH to HEAD, and so deploys the docs site. The push is never forced, so it fails rather than
# drop a commit the release lacks. Run by hand, to finish a release that stopped partway, it also fails unless HEAD is on
# RELEASE_BRANCH and carries the tag VERSION has on origin, where release-tag puts it once VERSION is published, so it
# can't move RELEASED_BRANCH to work merged since the release. It has nothing to push when RELEASED_BRANCH already holds
# HEAD: a hotfix is released from there, and another may have merged since. Only a repository admin can push it: master's
# branch protection requires the Base branch check, which runs for pull requests alone, and lets admins past it. Nothing
# here waits for the deploy, so it prints the command that shows whether it worked.
release-promote: _require-version  ## Fast-forward master to the release (make release runs it last)
	@git fetch -q origin $(sort $(RELEASE_BRANCH) $(RELEASED_BRANCH)) \
		|| { echo "ERROR: could not fetch from origin" >&2; exit 1; }
	@git fetch -q origin "refs/tags/$(VERSION):refs/tags/$(VERSION)" \
		|| { echo "ERROR: origin has no tag $(VERSION), or has it on another commit than here. make release-tag pushes it," \
			"once $(VERSION) is published" >&2; exit 1; }
	@[ "$$(git rev-parse -q --verify "refs/tags/$(VERSION)^{commit}")" = "$$(git rev-parse HEAD)" ] \
		|| { echo "ERROR: HEAD isn't the commit tagged $(VERSION); check that one out: git switch --detach $(VERSION)" >&2; exit 1; }
	@if git merge-base --is-ancestor HEAD origin/$(RELEASED_BRANCH); then \
		echo "$(RELEASED_BRANCH) already has $$(git rev-parse --short HEAD), the $(VERSION) release"; \
	elif ! git merge-base --is-ancestor HEAD origin/$(RELEASE_BRANCH); then \
		echo "ERROR: HEAD is not on origin/$(RELEASE_BRANCH), which this release is cut from" >&2; exit 1; \
	elif git merge-base --is-ancestor origin/$(RELEASED_BRANCH) HEAD; then \
		git push --quiet origin "HEAD:refs/heads/$(RELEASED_BRANCH)" \
			&& echo "Fast-forwarded $(RELEASED_BRANCH) to $$(git rev-parse --short HEAD), the $(VERSION) release. That deploys the docs" \
				"site; check that it worked:" \
			&& echo "  gh run list --workflow docs.yml --branch $(RELEASED_BRANCH) --commit $$(git rev-parse HEAD)"; \
	else \
		echo "ERROR: origin/$(RELEASED_BRANCH) got a commit the release lacks, so it can't fast-forward; merge the release" \
			"into it (the end of the Hotfixes section of CLAUDE.md)" >&2; exit 1; \
	fi

# Gradle's documented upgrade procedure: the first run rewrites
# gradle-wrapper.properties using the *old* wrapper jar; the second run
# regenerates the wrapper itself with the new version.
#
# Both runs pass the distribution's published SHA-256, which the wrapper records
# as distributionSha256Sum and checks every download against. Once it is pinned,
# Gradle refuses to change the version without a new one. One shell line, so
# both runs see the same checksum.
upgrade-wrapper: _require-gradle-version  ## Upgrade the Gradle wrapper to the version pinned in libs.versions.toml
	@sha=$$(curl -fsSL --max-time 30 $(GRADLE_SHA256_URL)) && echo "$$sha" | grep -Eq '^[0-9a-f]{64}$$' \
		|| { echo "ERROR: could not fetch the SHA-256 for Gradle $(GRADLE_VERSION) from $(GRADLE_SHA256_URL)" >&2; exit 1; }; \
	for run in first second; do \
		echo "./gradlew wrapper --gradle-version=$(GRADLE_VERSION) --distribution-type=bin --gradle-distribution-sha256-sum=$$sha"; \
		./gradlew wrapper --gradle-version=$(GRADLE_VERSION) --distribution-type=bin --gradle-distribution-sha256-sum=$$sha || exit 1; \
	done

_check-gpg-env:
	@if [ -z "$$GPG_SIGNING_KEY_ID" ]; then \
		echo "ERROR: GPG_SIGNING_KEY_ID is not set" >&2; exit 1; \
	fi
	@if ! gpg --list-secret-keys "$$GPG_SIGNING_KEY_ID" >/dev/null 2>&1; then \
		echo "ERROR: no GPG secret key found for GPG_SIGNING_KEY_ID=$$GPG_SIGNING_KEY_ID" >&2; exit 1; \
	fi
	@if ! security find-generic-password -a "gpg-signing" -s "gradle-signing-password" -w >/dev/null 2>&1; then \
		echo "ERROR: keychain entry 'gradle-signing-password' (account 'gpg-signing') not found" >&2; exit 1; \
	fi

# Fails, naming the keychain entry and never its value, when either of Maven Central's credentials is missing or empty
_check-maven-central-env:
	@for entry in maven-central-username maven-central-password; do \
		if [ -z "$$(security find-generic-password -a 'maven-central' -s "$$entry" -w 2>/dev/null)" ]; then \
			echo "ERROR: keychain entry '$$entry' (account 'maven-central') is missing or empty; add it with: security add-generic-password -a maven-central -s $$entry -T \"\" -w" >&2; \
			exit 1; \
		fi; \
	done

_require-kroki:
	@curl -s -o /dev/null --max-time 5 http://localhost:8000/ || { echo "ERROR: no Kroki server on localhost:8000 (make kroki-start)" >&2; exit 1; }

_require-version:
	@[ -n "$(VERSION)" ] || { echo "ERROR: Could not determine project version from gradle.properties" >&2; exit 1; }

_require-gradle-version:
	@[ -n "$(GRADLE_VERSION)" ] || { echo "ERROR: Could not determine gradle version from gradle/libs.versions.toml" >&2; exit 1; }
