> **Team project.** Built collaboratively during a training program. Team: [@fbwfresh](https://github.com/fbwfresh), [@josephychin](https://github.com/josephychin), [@acetaiji108](https://github.com/acetaiji108) and me. My contributions are the commits by [@Sboler](https://github.com/Sboler), my earlier GitHub account. Starter template provided by GitHub Classroom.

# Game Ranker

Game Ranker is a video game ranking site. Players add games, vote them up or down, and browse leaderboards.

Author of the Version 2 upgrade: Shakila Boler.

![1](https://user-images.githubusercontent.com/37349912/230755976-1dc8e0bd-38ea-473f-8175-74c2acbcc745.png)
![2](https://user-images.githubusercontent.com/37349912/230755979-bb13f47d-677b-4d06-ab5b-00767320fcd3.png)
![3](https://user-images.githubusercontent.com/37349912/230755980-47fedbcb-df0a-4e80-ab5c-ae96c6fb6dac.png)
![4](https://user-images.githubusercontent.com/37349912/230755981-ddd93445-0ba0-4d24-840c-300f24257053.png)
![5](https://user-images.githubusercontent.com/37349912/230755982-9690c525-bbb5-4263-ae8c-4cd33be0a93f.png)
![6](https://user-images.githubusercontent.com/37349912/230755984-dfa92750-058a-4ed4-bb6f-641b84e0d4df.png)
![7](https://user-images.githubusercontent.com/37349912/230755985-f0ef00c5-2ae3-43ca-a44a-4cd34aa08cea.png)
![8](https://user-images.githubusercontent.com/37349912/230755986-c586df42-2f7b-4d8f-8839-0aa527c3ea22.png)
![9](https://user-images.githubusercontent.com/37349912/230755988-5b78a47e-d240-4165-882d-371c954a79a3.png)
![10](https://user-images.githubusercontent.com/37349912/230755989-6ee03add-e331-47cf-b94a-873c7bf7ebc3.png)

## How it works

The project has four Java modules and a web front end.

| Module | What it does |
| --- | --- |
| `Application` | Spring Boot REST API at `/games`. Holds the ranking, voting and suggestion logic. |
| `ServiceLambdaJavaClient` | Java client the API uses to call the Lambda service over HTTPS. |
| `ServiceLambda` | AWS Lambda handlers. They store games in the DynamoDB table `VideoGames`. |
| `ServiceLambdaModel` | Request and response types shared by the client and the Lambda service. |
| `Frontend` | HTML and JavaScript pages, bundled with webpack. |

Request flow: browser, then Spring Boot API, then API Gateway, then Lambda, then DynamoDB.

This was a team capstone with a fixed course template. Version 2 keeps the same REST routes, the same JSON field names and the same Lambda routes, so the existing pages and deploy scripts still work.

### REST API

| Method and path | Result |
| --- | --- |
| `GET /games/all` | All games, A to Z. 204 when there are none. |
| `GET /games/{name}` | One game. 404 when it does not exist. |
| `POST /games` | Add a game. 201 with a `Location` header. 400 on bad input. 409 when the name is taken. |
| `PUT /games/{name}` | Change a game. Fields you leave out keep their value. 404 when it does not exist. |
| `PUT /games/{name}/upvote` | Add one up vote. |
| `PUT /games/{name}/downvote` | Add one down vote. |
| `DELETE /games/{name}` | Delete a game. 204, or 404 when it does not exist. |
| `GET /games/leaderboard/top5` | The five best ranked games. |
| `GET /games/leaderboard/highToLow` | All games, best first. |
| `GET /games/leaderboard/lowToHigh` | All games, lowest first. |
| `GET /games/suggestion` | A random pick from the top 15 games. |

Ranking rule: more up votes ranks higher. On a tie, fewer down votes ranks higher. On a full tie, games sort by name. The total vote count is always up votes plus down votes.

## Version 2 upgrade

The 2023 code worked for the class demo but had real bugs. Version 2 fixes them, moves to current Java, and adds tests that run anywhere.

### Bugs fixed

- **Suggestion crashed with fewer than 15 games.** It always called `nextInt(15)` on the list. It now picks from the top 15, or from all games when there are fewer, and returns 204 when there are none.
- **Delete never worked through the client.** The client sent a POST to the literal path `games/{name}`. The Lambda read the name from the body, which held a quoted JSON string. Delete now sends HTTP DELETE to the encoded name, and the Lambda reads the name from the path.
- **Every game was written twice.** The API saved each new game to DynamoDB through Spring Data and then asked the Lambda to save it again with a "must not exist" check. The two writes fought each other. The Lambda service is now the only writer.
- **Unknown games returned 500 instead of 404.** The client threw on any non-200 answer and the API only caught `NullPointerException`. Not found now returns 404 at every layer.
- **An empty table returned an error.** The "get all" Lambda answered 400 "No Games". It now answers 200 with an empty list.
- **Updates wiped data.** The Lambda update copied every field from the request, so a missing description, console list or image became null. Missing fields now keep their stored value. The body can no longer change which game is updated, because the name in the path wins.
- **Duplicate names crashed the Lambda.** Adding a game that already existed threw a plain `RuntimeException`. It now returns 409 with a clear message.
- **Empty console lists failed deep in DynamoDB.** They are now rejected up front with "A game must list at least one console".
- **Vote totals could drift.** The caller could send any `TotalVote`. The total is now computed from up and down votes.
- **The up vote and down vote methods could never work.** They called "add game", which fails for a game that exists. They now update the game and have their own routes.
- **The Location header was wrong for names with spaces.** `URLEncoder` turned spaces into `+`. It now uses proper path encoding (`%20`).
- **The Redis cache layer was broken.** Reads crashed on a cache miss (`Optional.get()` on empty). Writes went only to the cache and never to the table. Delete cleared a different key than reads used. All three are fixed and covered by tests. The cache is still off by default, as it was.
- **A logger was never set.** `NonCachingVideoGameDao` called `log.info` on a null field when a delete failed.
- **Unclosed resources.** The env file reader and Redis connections now use try-with-resources.
- **Network errors were hidden.** The HTTP helper returned the exception message as if it were the response body, which then failed to parse. It now raises a clear error and the API answers 502.
- **The API Gateway lookup ran twice per request.** It now runs once and is cached. It can also be skipped with `VIDEO_GAME_API_URL`.
- **Test failures were ignored.** The old build set `ignoreFailures` on every test run. Failures now fail the build.
- **Missing Lambda path parameters crashed the handler.** They now return 400.

### Modernized

- Java 17 (LTS), up from Java 8 and 11. The Lambda runtime in `LambdaService-template.yml` is now `java17`.
- Gradle 8.10.2 wrapper with a Java toolchain. Spring Boot 2.7.18. Current Dagger, Gson, Jackson, JUnit 5 and Mockito 5.
- Records for the API request and response types. `Optional` for results that may not exist. Stream pipelines and `Comparator` chains for ranking.
- Ranking rules moved into one small class, `GameRanking`, so they are easy to read and test.
- Bean Validation on request bodies, with one JSON error format for all errors.
- Lambda handlers share one helper for JSON responses and error codes, and build the Dagger graph once per container.
- Removed unused starter code: the Example classes, the empty scheduler, unused caches, committed `.class` files, `.DS_Store` files, SAM build output, and the course checkstyle and spotbugs setup that no longer runs on current Gradle.
- `./gradlew test` needs no AWS account, DynamoDB, Redis, Docker or Node.
- GitHub Actions runs the tests on every push and pull request.

### Tests

104 unit tests in three modules.

- `Application`: ranking order and tie breaks, top 5, the suggestion pool, partial updates, vote counts, and every REST status code with MockMvc.
- `ServiceLambda`: input validation, not found and duplicate handling, JSON parsing, the Redis cache layer, and each Lambda handler.
- `ServiceLambdaJavaClient`: path encoding, 404 handling, error mapping and env file parsing.

`LambdaIntegrationTest` talks to the real AWS table. It is tagged `integration` and only runs with `./gradlew integrationTest`.

## Build and test

You need JDK 17 or newer. Gradle downloads a JDK 17 toolchain if you do not have one.

```
./gradlew test
```

Build the runnable jar without the web pages (no Node needed):

```
./gradlew :Application:bootJar -PskipFrontend
```

Build the jar with the web pages (needs Node and Yarn):

```
./gradlew :Application:bootJar
```

Build the Lambda zip:

```
./gradlew :ServiceLambda:buildZip
```

## Run locally

The API needs a deployed Lambda service. Point it at one, then start it:

```
export VIDEO_GAME_API_URL=https://<api-id>.execute-api.us-east-1.amazonaws.com/Prod/
./gradlew :Application:bootRun
```

`bootRun` uses the `local` profile on port 5001. The front end dev server (`cd Frontend && npm start`, on port 8080) proxies `/games` to that port.

Without `VIDEO_GAME_API_URL`, the client finds the API in API Gateway by stack name. It reads the stack name from `CAPSTONE_SERVICE_STACK_DEV` or `setupEnvironment.sh`.

### Sample run

Test run on macOS with JDK 21 (tests run on the JDK 17 toolchain):

```
$ ./gradlew test
...
HandlerTest > getAll_emptyTable_is200WithEmptyList() PASSED
VideoGameServiceClientTest > delete_usesHttpDeleteOnNamePath() PASSED
...
BUILD SUCCESSFUL in 15s

Application              37 tests, 0 failures
ServiceLambda            53 tests, 0 failures
ServiceLambdaJavaClient  14 tests, 0 failures
```

The API with no Lambda service reachable:

```
$ curl -i localhost:5001/games/all
HTTP/1.1 502
{"message":"The video game service is not available","errorType":"service_unavailable"}

$ curl -i -H 'Content-Type: application/json' -d '{"name":"","Consoles":[]}' localhost:5001/games
HTTP/1.1 400
{"message":"Consoles must list at least one console; Description is required; name is required","errorType":"invalid_request"}
```

## Deploy

The deploy scripts are the ones from the course and still work the same way.

1. Fill in `setupEnvironment.sh` with the repo name and owner.
2. Run `./deployDev.sh` to deploy the Lambda service. Run `./cleanupDev.sh` to remove it.
3. Run `./createPipeline.sh` for the CI/CD pipeline. Run `./cleanupPipeline.sh` to remove it.

`Application-template.yml` now defaults to a Corretto 17 Elastic Beanstalk platform. Check the current platform name in the AWS console before you deploy, because AWS retires old platform versions.

## Future work

- Move to Spring Boot 3. That needs the `javax` to `jakarta` package change and a newer AWS setup.
- Move from AWS SDK v1 to v2.
- Turn on the Redis cache by returning `CachingVideoGameDao` in `DaoModule`.
