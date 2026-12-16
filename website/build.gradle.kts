//~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~
// (C) Copyright 2018-2026 Modeling Value Group B.V. (http://modelingvalue.org)                                        ~
//                                                                                                                     ~
// Licensed under the GNU Lesser General Public License v3.0 (the 'License'). You may not use this file except in      ~
// compliance with the License. You may obtain a copy of the License at: https://choosealicense.com/licenses/lgpl-3.0  ~
// Unless required by applicable law or agreed to in writing, software distributed under the License is distributed on ~
// an 'AS IS' BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied. See the License for the  ~
// specific language governing permissions and limitations under the License.                                          ~
//                                                                                                                     ~
// Maintainers:                                                                                                        ~
//     Wim Bast, Tom Brus, Victor Lap                                                                                  ~
//~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~

import com.github.jengelman.gradle.plugins.shadow.tasks.ShadowJar

plugins {
    id("com.gradleup.shadow") version "9.6.1"
    java
}

java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(21))
    }
}

val archiveName = "nelumbo-web-server"

repositories {
    mavenCentral()
    mavenLocal()
}

dependencies {
    implementation(project(":"))
    implementation(project(":cli"))
    implementation(project(":lsp:server"))
    implementation(libs.lsp4j)
    implementation("io.javalin:javalin:7.3.0")
    implementation(libs.jackson.databind)
    // markdown -> html for the /docs pages (module-unique dependency, so not in the version catalog)
    implementation("org.commonmark:commonmark:0.33.0")
    implementation("org.commonmark:commonmark-ext-gfm-tables:0.33.0")
    runtimeOnly(libs.slf4j.simple)

    testImplementation(libs.junit.jupiter)
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

tasks.test {
    useJUnitPlatform()
    jvmArgs("-ea") // Enable assertions
}

// bake the build version into the pages (the @VERSION@ token in the footers)
tasks.processResources {
    val siteVersion = project.version.toString()
    inputs.property("siteVersion", siteVersion)
    filesMatching("public/*.html") {
        filter { line: String -> line.replace("@VERSION@", siteVersion) }
    }
}

val frontendDir = layout.projectDirectory.dir("src/main/frontend")

// Resolve the npm executable: the PATH first (CI/setup-node and normal shells), then nvm's node
// versions (a Gradle daemon started outside a login shell does not see nvm on the PATH).
fun findNpm(): String {
    val isWindows = System.getProperty("os.name").lowercase().contains("win")
    val exe       = if (isWindows) "npm.cmd" else "npm"
    val onPath    = System.getenv("PATH").orEmpty().split(File.pathSeparator)
            .map { File(it, exe) }
    val nvmDir    = File(System.getProperty("user.home"), ".nvm/versions/node")
    val inNvm     = (nvmDir.listFiles()?.filter { it.isDirectory } ?: emptyList())
            .sortedByDescending { it.lastModified() }
            .map { File(it, "bin/$exe") }
    return (onPath + inNvm).firstOrNull { it.canExecute() }?.absolutePath ?: exe
}

val npmBundle = tasks.register<Exec>("npmBundle") {
    description = "install frontend deps and build both frontend bundles (nelumbo-fields and admin)"
    workingDir  = frontendDir.asFile
    commandLine(findNpm(), "run", "dist")
    inputs.dir(frontendDir.dir("src"))
    inputs.file(frontendDir.file("package.json"))
    inputs.file(frontendDir.file("package-lock.json"))
    inputs.file(frontendDir.file("tsconfig.json"))
    inputs.file(frontendDir.file("esbuild.mjs"))
    outputs.dir(frontendDir.dir("dist"))
}

val copyFrontend = tasks.register<Sync>("copyFrontend") {
    dependsOn(npmBundle)
    from(frontendDir.dir("dist"))
    // source maps only help debug this bundle in devtools; no need to ship ~9 MB of them in the server jar
    exclude("*.map")
    into(layout.buildDirectory.dir("generated-resources/public/assets"))
}

// Bundle the language documentation (rendered to HTML at startup by DocsSite and served under /docs) plus an
// index.txt so it can be enumerated from the classpath at runtime - same pattern as the mcp module's search_docs.
val copyDocs = tasks.register<Sync>("copyDocs") {
    from(rootProject.layout.projectDirectory.dir("docs")) {
        include("**/*.md")
        // standalone HTML pages in the docs root (component-overview.html): DocsSite serves them as they are
        include("*.html")
        include("nelumbo.svg")
        exclude("superpowers/**")
        exclude("site/**")
    }
    into(layout.buildDirectory.dir("generated-resources/nelumbo-docs"))
    doLast {
        val dir = destinationDir
        val index = dir.walkTopDown()
                .filter { it.isFile && (it.extension == "md" || it.extension == "html") }
                .map { it.relativeTo(dir).invariantSeparatorsPath }
                .sorted()
                .joinToString("\n")
        File(dir, "index.txt").writeText(index + "\n")
    }
}

// The repo root holds the single copy of llms.txt (GitHub reads it there); the site serves the same file at /llms.txt
val copyLlms = tasks.register<Copy>("copyLlms") {
    from(rootProject.layout.projectDirectory.file("llms.txt"))
    into(layout.buildDirectory.dir("generated-resources/public"))
}

// Register the copied bundle and docs as a source-set OUTPUT dir (not a resources source dir): this puts them on
// the runtime/test classpath and into serverJar via sourceSets.main.output, carries the copyFrontend/copyDocs
// dependencies, and - unlike resources.srcDir - keeps them out of the sourcesJar.
sourceSets.main {
    output.dir(mapOf("builtBy" to listOf(copyFrontend, copyDocs, copyLlms)), layout.buildDirectory.dir("generated-resources"))
}

// docs/NELUMBO.md (the slide deck) with its ```nelumbo blocks colored by NelumboHighlighter, for the root
// build-slides task. Only the classes and dependencies on the classpath: the full output would pull in npmBundle.
tasks.register<JavaExec>("slideDeck") {
    val deck = rootProject.layout.projectDirectory.file("docs/NELUMBO.md")
    val colored = rootProject.layout.buildDirectory.file("slides/NELUMBO.md")
    inputs.file(deck)
    outputs.file(colored)
    classpath = sourceSets.main.get().output.classesDirs + configurations.runtimeClasspath.get()
    mainClass.set("org.modelingvalue.nelumbo.website.SlideDeck")
    args(deck.asFile.absolutePath, colored.get().asFile.absolutePath)
}

// The slides of build-slides (docs/site, needs Docker) as one pdf, a page per slide, printed by Playwright's chromium
// or else an installed Chrome or Edge. npmBundle installs Playwright itself (npm ci).
tasks.register<Exec>("slidesPdf") {
    description = "print the slide deck to build/slides/nelumbo-slides.pdf"
    dependsOn(":build-slides", npmBundle)
    val site = rootProject.layout.projectDirectory.dir("docs/site").asFile.absolutePath
    val pdf  = rootProject.layout.buildDirectory.file("slides/nelumbo-slides.pdf").get().asFile.absolutePath
    workingDir = frontendDir.asFile
    commandLine(findNpm(), "run", "slides:pdf", "--", site, pdf)
}

tasks.register<ShadowJar>("serverJar") {
    archiveBaseName.set(archiveName)
    // Produce a single shaded jar without the default "-all" classifier
    archiveClassifier.set("")
    manifest {
        attributes["Main-Class"] = "org.modelingvalue.nelumbo.website.Main"
    }
    from(sourceSets.main.get().output)
    configurations = listOf(project.configurations.runtimeClasspath.get())

    // Exclude signature files from signed dependencies to avoid SecurityException
    exclude("META-INF/*.SF", "META-INF/*.DSA", "META-INF/*.RSA")
    mergeServiceFiles()
}

tasks.shadowJar {
    // Disable default shadowJar task; use serverJar instead
    enabled = false
}

tasks.jar {
    // Disable plain jar to avoid duplicate artifact name; we use the shaded jar as the main distribution
    enabled = false
}
