# iris

A self-hosted pastebin for sharing text and code.

- **Multi-file pastes**: up to 20 files per paste, each with an optional title and language.
- **Syntax highlighting** for 20 languages, with light and dark themes.
- **Visibility**: public (listed and searchable), unlisted (link only) or private (password protected).
- **Expiry**: pastes can delete themselves after a set number of minutes, or be kept forever.
- **Memorable names** like `amber-otter`, behind unguessable links.
- **Download** a whole paste as a zip, or any file as raw text.
- **CLI** for creating and fetching pastes from the terminal.
- **Database**: SQLite (default), H2 or PostgreSQL. Prometheus metrics are built in.

## Run it

Requires Java 25.

```sh
./mvnw package -DskipTests
java -jar iris-server/target/iris-server-*.jar
```

Open http://localhost:8080. The API docs are at `/swagger-ui.html`.

To use PostgreSQL, set the database with environment variables:

```sh
IRIS_DB_ENGINE=postgresql \
IRIS_DB_URL=jdbc:postgresql://localhost:5432/iris \
IRIS_DB_USERNAME=iris IRIS_DB_PASSWORD=secret \
java -jar iris-server/target/iris-server-*.jar
```

### CLI

```sh
alias iris='java -jar iris-cli/target/iris-cli-*-standalone.jar'
echo 'hello' | iris create --expires 1h
iris create -f main.py -f README.md --visibility unlisted
iris get <id>
```

The CLI talks to `http://localhost:8080` unless you pass `--server` or set `IRIS_SERVER`.

### Kubernetes

```sh
helm install iris oci://ghcr.io/bettem/charts/iris
```

Every option, including the database, scaling and metrics, is listed in [`charts/iris/values.yaml`](charts/iris/values.yaml).

### UI development

```sh
cd iris-ui && npm install && npm run dev
```

The dev server proxies `/api` to the server on port 8080.
