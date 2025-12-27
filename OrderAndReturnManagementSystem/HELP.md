Order & Return Management System

Run the application:

mvn spring-boot:run

Run tests:

mvn test

Notes:
- H2 console available at /h2-console
- Invoices are generated to ./invoices

Run with PostgreSQL (example):

1) Ensure PostgreSQL is running and create database + user (example):

```bash
# Adjust names/passwords as needed
psql -U postgres -c "CREATE USER articuser WITH PASSWORD 'strongpassword';"
psql -U postgres -c "CREATE DATABASE articurated OWNER articuser;"
```

2) Run the app with the `postgres` Spring profile using the Maven profile:

```bash
# runs with spring.profiles.active=postgres (reads application-postgres.properties)
mvn -Ppostgres spring-boot:run
```

Or build and run the jar while activating the spring profile:

```bash
mvn -DskipTests clean package
java -jar -Dspring.profiles.active=postgres target/demo-0.0.1-SNAPSHOT.jar
```

Swagger / OpenAPI docs:

- After starting the application, Swagger UI is available at: http://localhost:8080/swagger-ui.html or http://localhost:8080/swagger-ui/index.html
- The OpenAPI JSON is available at: http://localhost:8080/v3/api-docs
