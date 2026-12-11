# Micronaut Launch Profiling

To profile an application based on Micronaut, we used
[Micronaut Launch](https://github.com/micronaut-projects/micronaut-starter),
the service of the Micronaut team that generates Micronaut projects and
stands behind the project generator on the Micronaut website.
It tells which features it knows, previews the files of a project, compares
a project with and without a feature, and packs a project into a ZIP file.
It keeps no state between requests.

The plan `Micronaut-Launch.jmx` asks for the versions, the application types,
the features, and the options, previews the default project and a Maven
project with a database, compares projects with and without Kafka, and
generates the default project and a Kotlin project.

## Building the Project with Maven

Launch 3.9.3 runs on Micronaut 3.9.3, the version that we analyze.
Its Gradle 7.6.1 build does not run on the JDK that we use, so the file
`pom.xml` in this folder builds its web module, `starter-web-netty`, with
Maven: from the sources of that module at the tag `v3.9.3`, which we do not
change, and from the library `io.micronaut.starter:micronaut-starter-api:3.9.3`
that the Micronaut team published, with the same dependencies that the
`build.gradle` of the module asks for.
The build runs these commands:

```shell
git clone https://github.com/micronaut-projects/micronaut-starter.git
git -C micronaut-starter checkout e895287a0b5da8de760c4561abef1e5c2d649450
mvn -f pom.xml -Dlaunch=micronaut-starter/starter-web-netty \
  -Doutput=micronaut-launch \
  compile dependency:copy-dependencies -DincludeScope=runtime \
  -DoutputDirectory=micronaut-launch/lib
```

The configuration of Launch refuses to start without the credentials of its
GitHub application, so `start.sh` gives it a placeholder for them; no request
of the plan reaches GitHub.
