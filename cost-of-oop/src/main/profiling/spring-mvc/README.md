# Spring PetClinic Profiling

To profile a Spring-based application, we used
[Spring PetClinic](https://github.com/spring-projects/spring-petclinic),
the sample application that the Spring team maintains.
It serves HTML pages rendered by Thymeleaf and a JSON list of veterinarians,
and keeps its owners, pets, and visits in an in-memory H2 database
through Spring Data JPA and Hibernate.

The plan `Spring-PetClinic.jmx` acts as one clerk of the clinic:
it opens the welcome page, searches and lists the owners, shows the
veterinarians as HTML and JSON, opens one owner and every form that creates
or edits an owner, a pet, or a visit, and submits the forms that edit the
owner and their pet with the values they already hold.
It creates nothing, so the database and every page it shows keep their size
however long the program serves the plan.
It follows no redirects, so each sample that JMeter records is one request.

## Building the Project with Maven

First of all, to download the project, run the following command:

```shell
git clone https://github.com/spring-projects/spring-petclinic.git
```

then check out the commit that we profiled, which builds PetClinic
on Spring Boot 3.0.0 with Spring Framework 6.0.2,
and go to the project directory:

```shell
cd spring-petclinic
git checkout e8e37b35c3c1f8c49582b8bcaa53df957729ec33
```

And run the following command:

```shell
mvn clean package -DskipTests
```

in the `target` directory you will find
the `spring-petclinic-3.0.0-SNAPSHOT.jar`
file that you might use to run a profiling pipeline.
