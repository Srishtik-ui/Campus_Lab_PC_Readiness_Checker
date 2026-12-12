# Campus Lab PC Readiness Checker

Java + JDBC + MySQL | Beginner walkthrough for Windows

Given a student count and a list of required tools, the app checks each computer and recommends the lab with the most ready seats that can fit the class. A ready PC must be working and have every selected tool. The inventory is entered in MySQL. The app reads your records, so update them when a PC is repaired or software is installed.

## 1. Set up your tools

- In PowerShell, run `javac -version`. You need a JDK version 17 or newer.
- Install [MySQL Community Server](https://dev.mysql.com/downloads/mysql/) and start the server on port 3306. Open a MySQL client such as Workbench and connect as your local MySQL admin.
- Get [MySQL Connector/J](https://dev.mysql.com/downloads/connector/j/). Extract its JDBC JAR, copy it next to `LabReadiness.java`, and name that copy `mysql-connector-j.jar`.

## 2. Create the database

Open and run `schema.sql` once in your MySQL client. Then open and run `sample-data.sql` once. Both files are included.

- `labs` stores the rooms.
- `computers` stores the PCs, their lab IDs, and working or repair status.
- `software` stores the names of tools such as Python.
- `computer_software` stores one row per installed tool on a PC.

As your MySQL admin, replace the example password below with your own local password and run these commands. The Java app only needs read access.

```sql
CREATE USER 'lab_app'@'localhost' IDENTIFIED BY 'ChooseYourOwnLocalPassword';
GRANT SELECT ON lab_readiness.* TO 'lab_app'@'localhost';
```

## 3. Compile and run

In PowerShell, change into the extracted folder. Use the same password you set in MySQL. Keep it out of the source code.

```powershell
$env:LAB_DB_PASSWORD = Read-Host "Enter the lab_app password" -MaskInput
javac --release 17 LabReadiness.java
java -cp ".;mysql-connector-j.jar" LabReadiness
```

If your PowerShell version lacks `-MaskInput`, use PowerShell 7 or set the password in your IDE's run configuration instead. If Java reports "No suitable driver", check the JAR filename and current directory. If it reports a connection error, check whether MySQL is running and listening on port 3306. For a different port, set `LAB_DB_URL` to your JDBC URL.

## 4. Read the Java code in this order

1. `main` opens a database connection using JDBC.
2. `run` loads the software menu and validates the selected IDs and student count.
3. `readLabs` uses a prepared statement to pass the selected IDs into the SQL query. A left join gives each required tool one row per PC. When `installed_id` is NULL, that PC is missing the tool. Empty labs stay visible in the report.
4. `Computer.isReady()` makes the rule easy to find.

```java
boolean isReady() {
    return "WORKING".equals(status) && missing.isEmpty();
}
```

5. `printReport` counts ready PCs and recommends the eligible lab with the most seats.

## 5. Try the sample and make it your own

Run the app, enter `1,2` for Python and Jupyter, and enter `2` students. Lab A should have 0 ready seats, because A-01 has only Python and A-02 has only Jupyter. Lab B should have 2 ready seats and be recommended. B-03 stays excluded while its status is REPAIR, even though both tools are installed. Lab C should show 0 seats.

Now record an installation in MySQL and run the app again. Lab A should show 1 ready seat.

```sql
USE lab_readiness;
INSERT INTO computer_software (computer_id, software_id)
VALUES (101, 2);
```

Next, try asking for 3 seats. Before marking B-03 as working, the app should say no single lab can fit the class. Update B-03 and rerun to see Lab B qualify.

```sql
UPDATE computers SET status = 'WORKING' WHERE id = 203;
```

