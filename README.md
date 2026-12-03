# URL shortener (create path, story ID 2)

Java 21, Spring Boot 3.5, Spring Data JPA, Flyway, PostgreSQL, Maven.

## Environment variables

| Variable | Required | Meaning |
| --- | --- | --- |
| `URL_SHORTENER_CODE_KEY` | yes | Secret key for the short-code permutation (ADR-002). At least 16 characters. The app will not start without it. Never commit it. |
| `URL_SHORTENER_BASE_URL` | no | Base of the `shortUrl` in responses. Default `http://localhost:8080`. |
| `SPRING_DATASOURCE_URL` | no | Default `jdbc:postgresql://localhost:5432/urlshortener`. |
| `SPRING_DATASOURCE_USERNAME` / `SPRING_DATASOURCE_PASSWORD` | yes | Database login. |

## Run locally

Start PostgreSQL (replace the password placeholder):

    docker run --name urlshortener-db -e POSTGRES_DB=urlshortener -e POSTGRES_USER=urlshortener -e POSTGRES_PASSWORD=<choose-a-password> -p 5432:5432 -d postgres:16-alpine

Then, from this folder (bash syntax; in PowerShell use `$env:NAME = "value"`):

    export URL_SHORTENER_CODE_KEY=<a-long-random-string>
    export SPRING_DATASOURCE_USERNAME=urlshortener
    export SPRING_DATASOURCE_PASSWORD=<same-password>
    mvn spring-boot:run

    curl -i -X POST localhost:8080/api/urls -H "Content-Type: application/json" -d '{"url":"https://example.com/a/long/path"}'

Flyway creates the `urls` table and `url_code_seq` sequence on first start.

## Tests

    mvn test

Integration tests use Testcontainers, so Docker must be running. Tests use a fixed test-only key from
`src/test/resources/application-test.properties`.
