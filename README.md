# Mini Database Engine (Java)

A lightweight, in-memory relational database engine written in **pure Java**
(no external libraries), controlled through an interactive SQL-like command
shell. Built as a mini/academic project to demonstrate core Java and DBMS
concepts end-to-end — from OOP design to file persistence.

```
minidb> CREATE TABLE students (id INT PRIMARY KEY, name STRING, age INT, active BOOLEAN);
Table 'students' created with 4 column(s).

minidb> INSERT INTO students VALUES (1, "Deepak", 23, true);
1 row inserted into 'students'.

minidb> SELECT * FROM students WHERE age >= 21;
id | name   | age | active
-------------------------
1  | Deepak | 23  | true
(1 row(s))
```

---

## 1. Features

- **DDL**: `CREATE TABLE`, `DROP TABLE`, `DESCRIBE`, `SHOW TABLES`
- **DML**: `INSERT`, `SELECT ... WHERE`, `UPDATE ... SET ... WHERE`, `DELETE ... WHERE`
- **Data types**: `INT`, `STRING`, `DOUBLE`, `BOOLEAN`
- **Constraints**: `PRIMARY KEY` (uniqueness, indexed lookup), `NOT NULL`
- **WHERE clause**: comparison operators `= != > < >= <=`, combinable with `AND`
- **Persistence**: `SAVE` / `LOAD` — the whole database is serialized to a single
  `minidb.data` file on disk and auto-loaded on startup
- **Export**: `EXPORT table TO file.csv` — dump a table to a readable CSV file
- **Interactive shell** (REPL) with multi-line input (commands end in `;`)
- Centralized error handling with custom checked exceptions and clear
  `ERROR: ...` messages instead of stack traces

---

## 2. Java Concepts Demonstrated

This project was deliberately structured to touch a broad range of core Java
and OOP topics, which makes it useful both as a working tool and as
interview/viva preparation material.

| Concept | Where it's used |
|---|---|
| **OOP — Encapsulation** | Private fields with getters in `Column`, `Row`, `Table`, `Database` |
| **OOP — Abstraction** | `Table`/`Database` hide row storage & indexing behind simple methods |
| **Enums with behavior** | `DataType` enum with an abstract method (`isValid`) implemented per-constant |
| **Custom exceptions** | `DatabaseException` hierarchy: `TableNotFoundException`, `TableAlreadyExistsException`, `ConstraintViolationException`, `InvalidQueryException` |
| **Exception handling** | Checked exceptions propagated from storage engine up to the CLI, caught and shown as friendly errors |
| **Collections Framework** | `ArrayList` (row storage), `HashMap`/`LinkedHashMap` (primary-key index, table registry, row field map) |
| **Generics** | `Map<String, Table>`, `Predicate<Row>`, `Map<Object, Row>` |
| **Functional interfaces / Lambdas** | `Predicate<Row>` used to build and combine `WHERE` filters dynamically |
| **File I/O** | `FileWriter`/`BufferedWriter` for CSV export |
| **Object Serialization** | `ObjectOutputStream`/`ObjectInputStream` + `Serializable` to persist the whole DB to disk |
| **String processing / Regex** | `QueryEngine` parses SQL-like text commands using `Pattern`/`Matcher` |
| **Indexing (data structures)** | `HashMap<Object, Row>` gives O(1) primary-key lookup instead of a linear scan |
| **Interpreter-style command dispatch** | `QueryEngine.execute()` routes each command to a dedicated handler method |
| **try-with-resources** | Used throughout `StorageManager` and `CsvExporter` for safe stream handling |
| **Static & instance members, constructors, `toString()`/`equals()`/`hashCode()` overrides** | Across all model classes |

---

## 3. Project Structure

```
minidb-project/
├── README.md
├── pom.xml                      # Maven build, Java 17 target
├── minidb-project.iml           # IntelliJ module file
├── .idea/                       # IntelliJ project settings (JDK 17)
└── src/main/java/com/minidb/
    ├── core/
    │   ├── DataType.java        # enum: INT, STRING, DOUBLE, BOOLEAN (+ validation)
    │   ├── Column.java          # column schema (name, type, PK, nullable)
    │   ├── Row.java             # a single record (LinkedHashMap of values)
    │   ├── Table.java           # rows + schema + PK index + CRUD logic
    │   └── Database.java        # named collection of tables
    ├── engine/
    │   └── QueryEngine.java     # parses & executes SQL-like commands
    ├── storage/
    │   ├── StorageManager.java  # binary save/load (Java serialization)
    │   └── CsvExporter.java     # human-readable CSV export
    ├── exceptions/
    │   ├── DatabaseException.java
    │   ├── TableAlreadyExistsException.java
    │   ├── TableNotFoundException.java
    │   ├── ConstraintViolationException.java
    │   └── InvalidQueryException.java
    └── util/
        └── Main.java            # CLI entry point / REPL loop
```

**Architecture at a glance:**

```
        ┌────────────┐        parses text        ┌───────────────┐
 user → │  Main (CLI) │ ─────────────────────────▶ │  QueryEngine  │
        └────────────┘                             └───────┬───────┘
                                                             │ operates on
                                                             ▼
                                                     ┌───────────────┐
                                                     │   Database    │
                                                     │  (tables map) │
                                                     └───────┬───────┘
                                                             │ has-many
                                                             ▼
                                                     ┌───────────────┐
                                                     │     Table     │
                                                     │ rows + PK idx │
                                                     └───────┬───────┘
                                                             │ has-many
                                                             ▼
                                                        ┌────────┐
                                                        │  Row   │
                                                        └────────┘

        StorageManager  ──▶ serializes/deserializes the whole Database object
        CsvExporter     ──▶ writes a single Table out as CSV
```

---

## 4. How to Compile & Run

Requires **JDK 17**. No external dependencies — this is a plain console
(REPL) application; Maven is only used as an optional build wrapper.

### Option A — Import into Eclipse IDE (recommended)

1. `File → Import... → General → Existing Projects into Workspace`.
2. Point it at the project root (the folder containing `.project`). Eclipse
   detects it automatically as a Java project — no wizard steps needed.
3. The bundled `.classpath` already points the source folder at
   `src/main/java` and binds a **JavaSE-17** execution environment; the
   bundled `.settings/org.eclipse.jdt.core.prefs` sets the compiler
   compliance level to **17** as well, so there's nothing to configure by
   hand. If Eclipse doesn't already have a JDK 17 installation registered
   (`Window → Preferences → Java → Installed JREs`), point it at your local
   JDK 17 and select it as the environment for `JavaSE-17`.
4. Run it as a normal console app: right-click
   `src/main/java/com/minidb/util/Main.java` → `Run As → Java Application`.
   Output and input both go through the Eclipse **Console** view, exactly
   like running it from a terminal.

### Option B — Open in IntelliJ IDEA

1. `File → Open...` and select the project root (the folder containing
   `pom.xml`). IntelliJ will detect it as a Maven project and import it
   automatically — module language level is already set to **17** via
   `.idea/misc.xml` / `minidb-project.iml`.
2. Make sure Project Structure (`Ctrl+Alt+Shift+S`) has a JDK 17 SDK
   selected.
3. Run `com.minidb.util.Main` directly (right-click → `Run 'Main.main()'`),
   or use the bundled **Main** run configuration — both are pre-wired to the
   correct main class.

### Option C — Command line with Maven

```bash
# From the project root
mvn compile
mvn exec:java

# or build a runnable jar
mvn package
java -jar target/minidb.jar
```

### Option D — Plain javac/java (no Maven/IDE)

```bash
mkdir -p out
javac --release 17 -d out $(find src/main/java -name "*.java")
java -cp out com.minidb.util.Main
```

On exit and re-launch, the engine automatically tries to `LOAD` a previously
`SAVE`d `minidb.data` file from the current directory, so your data survives
across sessions.

---

## 5. Command Reference & Examples

All commands are terminated with a semicolon `;` (you can split a long
command across multiple lines and it will only run once `;` is seen).
Keywords are case-insensitive.

### Create a table
```sql
CREATE TABLE students (
  id INT PRIMARY KEY,
  name STRING,
  age INT,
  active BOOLEAN
);
```

### Insert rows
```sql
INSERT INTO students VALUES (1, "Deepak", 23, true);
INSERT INTO students VALUES (2, "Asha", 21, true);
```

### Query rows
```sql
SELECT * FROM students;
SELECT * FROM students WHERE age > 21;
SELECT * FROM students WHERE active = true AND age >= 21;
```

### Update rows
```sql
UPDATE students SET age = 24 WHERE id = 1;
UPDATE students SET age = 25, active = false WHERE id = 2;
```

### Delete rows
```sql
DELETE FROM students WHERE id = 2;
```

### Inspect schema / tables
```sql
DESCRIBE students;
SHOW TABLES;
```

### Persistence & export
```sql
SAVE;                              -- writes minidb.data to disk
LOAD;                               -- reloads database state from disk
EXPORT students TO students.csv;    -- dumps the table as CSV
```

### Drop a table
```sql
DROP TABLE students;
```

### Shell utilities
```sql
HELP;   -- show all commands
EXIT;   -- or QUIT — leave the shell (unsaved changes are lost unless you SAVE)
```

---

## 6. Design Notes / Talking Points (for viva / interview)

- **Why a Predicate\<Row\> for WHERE clauses?** Instead of hard-coding
  comparison logic per query, each parsed condition is compiled into a
  `java.util.function.Predicate<Row>` lambda. Multiple `AND` conditions are
  combined by chaining predicates, which cleanly demonstrates functional
  composition in Java without needing a full query-planner.
- **Why HashMap for the primary key index?** A naive `SELECT ... WHERE id = X`
  would otherwise require scanning every row (`O(n)`). Maintaining a
  `Map<Object, Row>` alongside the row list gives `O(1)` average-case lookup
  by primary key, similar in spirit to how real databases use B-Tree/hash
  indexes on primary keys.
- **Why two persistence mechanisms?** `StorageManager` uses Java's built-in
  binary serialization so the *entire* database (all tables, all rows) can be
  saved/restored in one call — this is the engine's real "disk" format.
  `CsvExporter` is a separate, human-readable export path (text I/O vs binary
  I/O), useful for opening data in Excel or sharing it.
  before checking `NOT NULL`/uniqueness, so a bad `INSERT`/`UPDATE` never
  partially corrupts the table.
- **Extensibility**: because parsing (`QueryEngine`) is separate from storage
  (`core` package), you could swap the text-command parser for a real SQL
  grammar, or swap the in-memory `ArrayList` storage for a file-backed B-Tree,
  without touching the other layer.

---

## 7. Possible Extensions

- JOIN support across two tables
- ORDER BY / LIMIT clauses
- Secondary (non-PK) indexes
- A simple JDBC-style Java API on top of `QueryEngine`, in addition to the CLI
- Transaction support (BEGIN / COMMIT / ROLLBACK) using an in-memory undo log

---

## 8. License

Free to use and modify for learning, academic submission, or portfolio purposes.
