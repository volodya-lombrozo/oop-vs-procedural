# Dropwizard Example Profiling

To profile an application based on Dropwizard, we used
[dropwizard-example](https://github.com/dropwizard/dropwizard/tree/v4.0.1/dropwizard-example),
the example application that the Dropwizard team maintains inside the
repository of Dropwizard, at the tag `v4.0.1`.
It serves greetings as JSON through Jersey and Jackson, keeps people in an H2
database through Hibernate, renders them as pages with Mustache and
FreeMarker, and protects some resources with basic authentication.

The plan `Dropwizard-Example.jmx` asks for greetings in four ways, one of them
with a JSON body, lists the people, reads one of them as JSON and as a Mustache
page, enters the two protected resources with the credentials of the example,
and calls the resource that demands a `Date` header.
It creates no people, so the table and every response keep their size however
long the program serves the plan.

## Building the Project with Maven

The build runs these commands:

```shell
git clone https://github.com/dropwizard/dropwizard.git
git -C dropwizard checkout cfd9586186870ec9d078988c6d6a521d8756eafe
mvn -f dropwizard/dropwizard-example/pom.xml package -DskipTests
```

The script `start.sh` runs the example on the `example.yml` that it ships,
and points only its ports, its database, and its log file elsewhere.
Before the server starts, it creates the database with the migrations of the
example and fills the table `people` with the ten rows of `fill.sql`.
