# Decisions

## 1. Which endpoints did you add, and why does this system need them?

The three required endpoints can create, list and fetch employees, but I found three gaps specifically to target, so I
added one endpoint for each.

-> `PUT /api/v1/employee/{uuid}/termination` records when an employee's contract ends. Without it nobody can ever leave,
   because the date can only be set when the employee is created. It is safe to retry, so sending the same date again
   returns 200. A different date returns 409 (conflict), because quietly overwriting a recorded date could hide a
   mistake.

-> `GET /api/v1/employee/search?status=&email=` finds employees even without knowing the UUID. Employees-R-US does not
   have our UUIDs, and email is the attribute most likely to exist on both sides. A filter that is left out is ignored
   (status and email are the filters).

-> `GET /api/v1/employee/summary` returns the total, active and terminated counts. To know when the migration is
   finished someone has to compare counts on both sides after the fact, and that should not mean downloading everyone
   again, name and salary.

All three follow the pattern of the required ones, and the controller passes the work to `EmployeeService`.

## 2. Did you add any dependency? What does it buy, and what does it cost?

I added `spring-boot-starter-validation`. It lets me put annotation rules like `@NotBlank` directly on the request, and
Spring reports every invalid attribute in one response. Doing that by hand is more code and easier to get wrong. The
cost is one more library (Hibernate Validator). I followed Spring's "Validating Form Input" guide for this.

I also added `lineEndings = 'UNIX'` to the Spotless settings and a `.gitattributes` file. The project failed `./gradlew build` on Windows because Spotless expected different line endings, and this makes the build pass on Windows and on
Linux CI.

## 3. How did you handle errors and logging, and why those mechanisms?

**Errors:** One `@RestControllerAdvice` class, `ApiExceptionHandler`, handles every exception, so controllers stay simple
and every error has the same `application/problem+json` shape. I got the idea from Spring's "Error Responses" docs,
which recommend extending `ResponseEntityExceptionHandler` because it already covers things like incorrect JSON.

My own errors share a sealed parent, `EmployeeException`, which carries the HTTP status. Sealed classes are something I
have learned from the OCP 17 book, and this project being in Java 17 gives me a good chance to put them to
use! A sealed class names exactly which subclasses are allowed, so one handler method covers all three. The trade-off is
that the service layer knows about HTTP statuses, which I accepted for an app this small.

-> 404 when the employee does not exist.

-> 400 for an invalid UUID, missing or invalid attributes (each one is listed), incorrect JSON, a wrong type such as a
   salary of `85000.75`, or a termination date that is not after the hire date.

-> 409 when a different termination date is already recorded.

-> 500 for anything unexpected, with a generic message so internal details do not leak.

**Logging:** I asked what I would want to know in production: what changed, and whether a problem is the caller's fault  
or ours.

-> INFO when an employee is created or terminated, with the UUID.

-> WARN when a request is rejected, with the status and the names of the invalid attributes. A spike in one attribute
   suggests a caller is sending bad data.

-> ERROR for unexpected failures, with the stack trace.

Names, emails and salaries are never logged because they are PII. Only UUIDs are, and a test checks it.

## 4. Where the brief left a decision to you, what did you decide?

**Required attributes:** All seven listed ones must be present and text must not be blank. Only `contractTerminationDate`
is optional. Spaces are trimmed first, so three spaces counts as blank. Salary must be above 0 and age between 16 and
100. These are sanity checks that I would confirm with the customer.

**Termination date:** It must be after the hire date. A future date is allowed because someone can be serving notice, and  
they stay active until then. That is why status is worked out from the dates each time instead of stored, since a stored  
value would go out of date. This is implemented with a small enum, `EmploymentStatus`.

**Strict numbers:** By default Jackson turns a salary of `85000.75` into `85000` and accepts `"85000"` as a number.
Quietly changing someone's pay is worse than rejecting it, so I turned both off in the `application.yml` file.

**Other choices**

-> `uuid` and `fullName` are set by the server and ignored if a caller sends them. Other unknown attributes are ignored
   too, because a web hook may send extra fields. The downside is that a misspelled `contractTerminationDate` is
   dropped.

-> `POST` returns 201, and the list is sorted by hire date so repeated reads match.

-> `contractTerminationDate` is always in the JSON, as `null` when not set.

-> The request bodies are records (OCP 17, Chapter 7), because they never change. `EmployeeModel` is a normal class
   because the `Employee` interface needs setters and record fields are final.

**Concurrency:** Spring handles requests on several threads, so the employees live in a `ConcurrentHashMap` instead of a
`HashMap`. Terminating checks the current date and then updates it, so two requests could both pass the check. I made
`terminateEmployee` `synchronized` and the date field `volatile`. I added a test that makes 16 threads race to
terminate one employee with different dates, and exactly one may succeed. The test fails when `synchronized`
is removed. I am currently taking an OS class so my eyes were definitely peeled for race conditions!

**Storage:** It is in memory, as the readme expects, so data is lost on restart. `MockDataLoader` adds four mock
employees at startup using a `CommandLineRunner`, the same approach as Spring's "Building REST services with Spring" tutorial.

## 5. What did you deliberately choose *not* to do?

I think the big next one is authentication. This API exposes salaries, and it must not be deployed like this. It is the
first thing I would add. Some other things:

-> Unique emails. It would stop duplicates from a retried `POST`, but a rehired person could have a second employee
   contract, which is why `search` returns a list.

-> Update and delete endpoints. Termination covers the real gap, and deleting would remove records the migration needs.

-> Strict UUID checking. UUID accepts odd edge cases like `1-1-1-1-1`, so that returns 404 instead of 400.
   It still does not report success, so I did not write something custom for it but could be done in depth for all
   cases.

-> More in depth logging such as Pagination for thousands of employees, request IDs and metrics to analyze. The data is small for now, and I kept logging simple for this scope.

-> Keeping `age` up to date with birthdays. There is no date of birth on the interface, so the stored value will go
   stale.

-> A real database like mySQL or PostgreSQL. The readme expects in-memory storage and rules out infrastructure, so
   employees are lost on restart.
