# SQL Guestbook — Instructions
# Note: This README was generated with AI assistance (Claude) based on my instructions.

--------- Description -----------

This program implements a simple guestbook connected to a MySQL database using JDBC.
Users can submit entries which are stored in the database and displayed in the GUI.


-------- Requirements --------

* Java (JDK 8 or later)
* MySQL Server running
* Database and table created


--------- Database Setup ---------

Create the database:
    CREATE DATABASE guestbook;

Use the database:
    USE guestbook;

Create the table:
    CREATE TABLE guestbook (
        id INT AUTO_INCREMENT PRIMARY KEY,
        name VARCHAR(100),
        email VARCHAR(100),
        homepage VARCHAR(200),
        comment TEXT,
        created TIMESTAMP DEFAULT CURRENT_TIMESTAMP
    );


-------- Running the Program -------

Default (uses built-in database settings, my connection to my own database):
java -jar SQLGuestbook.jar

Custom database connection:
java -jar SQLGuestbook.jar <host> <database> <username> <password>

Example:
java -jar SQLGuestbook.jar localhost guestbook Chris Chris_Database98