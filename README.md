# Repository Scoring Application

A Spring Boot (Java 21) service that finds public GitHub repositories by language and creation date, then scores them based on stars, forks, and recent activity.

## How Scoring Works
- **Stars and forks**: Show popularity. We use a log scale so big repos don’t always win.
- **Recent activity**: Repos with recent code pushes gets bonus.
- **Weights**: Stars (42.5%), forks (42.5%), recency (15%).
- **Max score**: 100.

## Example API Call
```
GET /repo/scoring?earliestCreatedDate=2025-01-01&language=Java
```
Returns a JSON response with the total number of repositories and their scores:
```json
{
  "totalCount": 2,
  "repositories": [
    {
      "repository": {
        "id": 123456,
        "name": "example-repo",
        "fullName": "user/example-repo",
        "description": "A sample repository.",
        "language": "Java",
        "createdAt": "2025-01-01T12:00:00Z",
        "updatedAt": "2025-11-09T15:34:13Z",
        "pushedAt": "2025-11-09T15:34:13Z",
        "htmlUrl": "https://github.com/user/example-repo",
        "stargazersCount": 42,
        "forksCount": 10,
        "archived": false
      },
      "score": 37.84
    },
    {
      "repository": {
        "id": 789012,
        "name": "another-repo",
        "fullName": "user/another-repo",
        "description": "Another example.",
        "language": "Java",
        "createdAt": "2025-02-01T10:00:00Z",
        "updatedAt": "2025-11-08T12:00:00Z",
        "pushedAt": "2025-11-08T12:00:00Z",
        "htmlUrl": "https://github.com/user/another-repo",
        "stargazersCount": 15,
        "forksCount": 3,
        "archived": false
      },
      "score": 21.71
    }
  ]
}
```

## How to Run
1. **Java 21** and **Maven 3.9+** required.
2. (Optional) Set your GitHub token for higher rate limits: This is optional. API calls can be made without a token. There is a limit of maximum 10 calls of GitHub search API per minute without a token.
   ```bash
   export GITHUB_TOKEN=your_token_here
   ```
3. Build the project:
   ```bash
   mvn clean compile
   ```
4. Start the app:
   ```bash
   mvn spring-boot:run
   ```
5. Call the API:
   ```bash
   curl "http://localhost:8080/repo/scoring?earliestCreatedDate=2025-11-01&language=Java"
   ```
6. View the Swagger API documentation in your browser:
   - [http://localhost:8080/swagger-ui.html](http://localhost:8080/swagger-ui.html)
   - Or [http://localhost:8080/swagger-ui/index.html](http://localhost:8080/swagger-ui/index.html) (for Springdoc 2.x+)

## Project Structure
- `controller/` – REST API
- `service/` – Scoring logic
- `client/` – GitHub API calls
- `model/` – Data objects
- `validation/` – Input checks

## Testing
Run all tests:
```bash
mvn test
```

---
For details or issues, see the code or open an issue.
