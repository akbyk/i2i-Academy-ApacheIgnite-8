package com.akbyk;

import org.apache.ignite.client.IgniteClient;
import org.apache.ignite.sql.IgniteSql;
import org.apache.ignite.sql.ResultSet;
import org.apache.ignite.sql.SqlRow;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class Main {

    public static void main(String[] args) {

        // Step 3: Connect to the local Ignite 3 node via the thin client
        try (IgniteClient client = IgniteClient.builder()
                .addresses("127.0.0.1:10800")
                .build()) {

            System.out.println("Connected to Ignite: " + client.connections());

            IgniteSql sql = client.sql();

            // Step 4: Create the Subscriber table
            sql.execute(null,
                    "CREATE TABLE IF NOT EXISTS Subscriber (" +
                            "customerId VARCHAR PRIMARY KEY, " +
                            "dataUsage DOUBLE, " +
                            "smsUsage INT, " +
                            "callUsage INT)");
            System.out.println("Table Subscriber ready.");

            // Step 5: Initialization - clear the table so every run starts fresh
            sql.execute(null, "DELETE FROM Subscriber");
            System.out.println("Table cleared.");

            // Step 6: Insert 5 dummy subscribers with baseline (0) values
            for (int i = 1; i <= 5; i++) {
                String customerId = "CUST-00" + i;
                sql.execute(null,
                        "INSERT INTO Subscriber (customerId, dataUsage, smsUsage, callUsage) VALUES (?, ?, ?, ?)",
                        customerId, 0.0, 0, 0);
            }
            System.out.println("Inserted 5 baseline subscribers.");

            // Step 7: Simulation - retrieve, add random usage, then update
            List<Subscriber> subscribers = readAllSubscribers(sql);
            Random random = new Random();

            for (Subscriber s : subscribers) {
                double newData = s.getDataUsage() + (random.nextDouble() * 5);        // + 0-5 GB
                int newSms = s.getSmsUsage() + random.nextInt(20);                     // + 0-19 SMS
                int newCall = s.getCallUsage() + random.nextInt(60);                   // + 0-59 minutes

                sql.execute(null,
                        "UPDATE Subscriber SET dataUsage = ?, smsUsage = ?, callUsage = ? WHERE customerId = ?",
                        newData, newSms, newCall, s.getCustomerId());
            }
            System.out.println("Simulated usage updates applied.");

            // Step 8: Print final state of all 5 subscribers
            System.out.println("\n--- Final Subscriber State ---");
            List<Subscriber> finalState = readAllSubscribers(sql);
            for (Subscriber s : finalState) {
                System.out.println(s);
            }
        }
    }

    private static List<Subscriber> readAllSubscribers(IgniteSql sql) {
        List<Subscriber> result = new ArrayList<>();
        try (ResultSet<SqlRow> rs = sql.execute(null, "SELECT customerId, dataUsage, smsUsage, callUsage FROM Subscriber")) {
            while (rs.hasNext()) {
                SqlRow row = rs.next();
                Subscriber s = new Subscriber(
                        row.stringValue("customerId"),
                        row.doubleValue("dataUsage"),
                        row.intValue("smsUsage"),
                        row.intValue("callUsage")
                );
                result.add(s);
            }
        }
        return result;
    }
}