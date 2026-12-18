plugins { java }
group="io.github.ytmine01"
version="0.2.0"
repositories { mavenCentral(); maven(url="https://repo.papermc.io/repository/maven-public/"){name="papermc"} }
dependencies { compileOnly("io.papermc.paper:paper-api:26.3.build.+"); implementation("org.xerial:sqlite-jdbc:3.50.3.0"); testImplementation("org.junit.jupiter:junit-jupiter:5.11.4") }
java { toolchain.languageVersion.set(JavaLanguageVersion.of(25)) }
tasks {
 compileJava { options.encoding="UTF-8"; options.release.set(25) }
 processResources { filteringCharset="UTF-8"; filesMatching("plugin.yml"){expand("version" to project.version)} }
 test { useJUnitPlatform() }
 jar { from(configurations.runtimeClasspath.get().filter{it.name.endsWith(".jar")}.map{zipTree(it)}); duplicatesStrategy=DuplicatesStrategy.EXCLUDE }
}