# Struts Showcase Profiling

To profile an application based on Apache Struts, we used the
[Showcase](https://github.com/apache/struts/tree/STRUTS_6_1_2/apps/showcase),
the sample application that the Struts team maintains and publishes as
`org.apache.struts:struts2-showcase:6.1.2`.
It demonstrates the tags, the validators, the type conversion, and the result
types of Struts on pages rendered by JSP and FreeMarker and decorated by
SiteMesh, and keeps its few people and skills in memory.

The plan `Struts-Showcase.jmx` acts as one visitor: it opens the front page,
lists the people, opens the form that edits them and submits it with the
names they already hold, opens and submits the forms that convert types,
take a quiz, validate fields, and fill a model, and opens the pages of the
interface tags, the iterator tags, the date tags, and the FreeMarker tags.
It keeps one session through its cookie and creates nothing, so the pages keep
their size however long the program serves the plan.
It follows no redirects, so each sample that JMeter records is one request.

## Getting the Application

The build downloads the WAR file into its cache with this command:

```shell
mvn dependency:copy -Dartifact=org.apache.struts:struts2-showcase:6.1.2:war
```

The script `start.sh` deploys it without changes on Jetty 10.0.15, under the
context path `/showcase`.
