package com.minidb.storage;

import com.minidb.core.Database;

import java.io.*;

/**
 * Handles persistence of the Database object to and from disk.
 * Demonstrates Java I/O streams and object serialization, plus
 * try-with-resources for safe stream handling.
 */
public class StorageManager {

    /** Serializes the database object to a .db file on disk. */
    public static void save(Database db, String filePath) throws IOException {
        try (ObjectOutputStream out =
                     new ObjectOutputStream(new BufferedOutputStream(new FileOutputStream(filePath)))) {
            out.writeObject(db);
        }
    }

    /** Deserializes a database object from a .db file. Returns null if file doesn't exist. */
    public static Database load(String filePath) throws IOException, ClassNotFoundException {
        File file = new File(filePath);
        if (!file.exists()) {
            return null;
        }
        try (ObjectInputStream in =
                     new ObjectInputStream(new BufferedInputStream(new FileInputStream(filePath)))) {
            return (Database) in.readObject();
        }
    }
}
