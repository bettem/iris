GraalVM native-image config for the CLI (`./mvnw -Pcli-native package`).

`reflect-config.json` lets Jackson create and fill the API model classes the CLI sends and receives.
Add any new class the CLI serialises or deserialises here. Picocli's own config is generated at
compile time by `picocli-codegen` (see the compiler plugin in `pom.xml`).
