# Vert.x Example Profiling

To profile an application based on Vert.x, we used the
[web API service example](https://github.com/vert-x3/vertx-examples/tree/e43a2ab0890d91f4ce82ba32e82c993dcfff6056/web-api-service-example)
of the examples that the Vert.x team maintains, at the commit that builds it
on Vert.x 4.4.4.
It is a manager of transactions: Vert.x Web builds its router from an OpenAPI
contract, validates each request against the contract, and passes it over the
event bus to a service that keeps the transactions in memory.

The plan `Vert-X-Transactions.jmx` creates three transactions, lists them,
filters them by sender and by receiver, shows one, updates one, and deletes
one.
The three keep their identifiers, so each pass through the plan writes the
same transactions again and the service never holds more than three.
The example answers `404` to a `DELETE` that succeeded, which the plan accepts.

## Building the Project with Maven

The build changes one line of the example, which fixes its port to 8080, so
that the example reads the port from the property `http.port`.
The POM of the example is too old to pack a JAR with the Maven of today, so the
build stops at the classes and starts the example from them:

```shell
git clone https://github.com/vert-x3/vertx-examples.git
git -C vertx-examples checkout e43a2ab0890d91f4ce82ba32e82c993dcfff6056
JDK_JAVAC_OPTIONS=-proc:full mvn \
  -f vertx-examples/web-api-service-example/pom.xml \
  -Dmaven.compiler.fork=true compile dependency:copy-dependencies \
  -DincludeScope=runtime -DoutputDirectory=target/lib
```

The example ships a `logback.xml` that logs at the level `TRACE`, where it
prints the state of every route that a request passes.
The script `start.sh` starts it with the `logback.xml` of this folder instead,
which differs only in the level, `INFO`.
