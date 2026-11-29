import com.vanniktech.maven.publish.MavenPublishBaseExtension

apply(plugin = "com.vanniktech.maven.publish")

configure<MavenPublishBaseExtension> {
    publishToMavenCentral()
    signAllPublications()
    configure<SigningExtension> {
        isRequired = false
        if (providers.gradleProperty("signing.gnupg.keyName").isPresent) {
            useGpgCmd()
        }
    }

    pom {
        name = project.name
        description = provider { project.description }
        inceptionYear = "2026"
        url = "https://github.com/Philio/skriva"
        licenses {
            license {
                name = "The Apache License, Version 2.0"
                url = "https://www.apache.org/licenses/LICENSE-2.0.txt"
                distribution = "repo"
            }
        }
        developers {
            developer {
                id = "Philio"
                name = "Phil Bayfield"
                url = "https://github.com/Philio"
            }
        }
        scm {
            url = "https://github.com/Philio/skriva"
            connection = "scm:git:https://github.com/Philio/skriva.git"
            developerConnection = "scm:git:ssh://git@github.com/Philio/skriva.git"
        }
    }
}
