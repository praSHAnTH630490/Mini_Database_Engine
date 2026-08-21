package com.minidb.util;

import com.minidb.engine.QueryEngine;
import com.minidb.exceptions.DatabaseException;

import java.util.Scanner;

/**
 * Command-line entry point for the Mini Database Engine.
 * Provides an interactive shell (REPL) similar to the `mysql` CLI.
 */
public class Main {

    private static final String DB_FILE = "minidb.data";
    private static final String BANNER =
            "==========================================\n" +
            "   Mini Database Engine (Java) - v1.0\n" +
            "   Type HELP for commands, EXIT to quit\n" +
            "==========================================";

    private static final String HELP_TEXT =
            "Available commands:\n" +
            "  CREATE TABLE name (col TYPE [PRIMARY KEY] [NOT NULL], ...)\n" +
            "  INSERT INTO name VALUES (v1, v2, ...)\n" +
            "  SELECT * FROM name [WHERE col OP value [AND ...]]\n" +
            "  UPDATE name SET col=value[, ...] [WHERE ...]\n" +
            "  DELETE FROM name [WHERE ...]\n" +
            "  DROP TABLE name\n" +
            "  DESCRIBE name\n" +
            "  SHOW TABLES\n" +
            "  EXPORT name TO file.csv\n" +
            "  SAVE            (persist database to disk)\n" +
            "  LOAD            (reload database from disk)\n" +
            "  HELP            (show this message)\n" +
            "  EXIT / QUIT     (leave the shell)\n" +
            "Data types: INT, STRING, DOUBLE, BOOLEAN\n" +
            "Comparison operators in WHERE: = != > < >= <=";

    public static void main(String[] args) {
        System.out.println(BANNER);

        QueryEngine engine = new QueryEngine("minidb", DB_FILE);
        Scanner scanner = new Scanner(System.in);

        // Try auto-loading an existing database file on startup
        try {
            String loadMsg = engine.execute("LOAD");
            System.out.println(loadMsg);
        } catch (DatabaseException e) {
            System.out.println("(starting with a fresh database)");
        }

        StringBuilder buffer = new StringBuilder();
        while (true) {
            System.out.print(buffer.length() == 0 ? "minidb> " : "     -> ");
            String line = scanner.nextLine();

            if (buffer.length() == 0 &&
                    (line.equalsIgnoreCase("exit") || line.equalsIgnoreCase("quit"))) {
                System.out.println("Goodbye!");
                break;
            }
            if (buffer.length() == 0 && line.equalsIgnoreCase("help")) {
                System.out.println(HELP_TEXT);
                continue;
            }

            buffer.append(line).append(" ");

            // Commands must end with ';' to execute (allows multi-line input)
            if (!line.trim().endsWith(";")) {
                continue;
            }

            String command = buffer.toString().trim();
            buffer.setLength(0);

            try {
                String result = engine.execute(command);
                if (!result.isEmpty()) {
                    System.out.println(result);
                }
            } catch (DatabaseException e) {
                System.out.println("ERROR: " + e.getMessage());
            } catch (Exception e) {
                System.out.println("UNEXPECTED ERROR: " + e.getMessage());
            }
        }

        scanner.close();
    }
}
