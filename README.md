# Car Rental Management System

A Java desktop app for a car rental agency. It keeps track of cars, customers, rentals, returns and late fines in a MySQL database.

Videos of the app and its database are in the `Project Video and Images` folder.

## How it works

```mermaid
flowchart TD
    S[Start page] --> L[Login]
    S --> N[Register an admin]
    L --> M[Main menu]
    M --> C[Cars]
    M --> U[Customers]
    M --> R[Rent a car]
    M --> T[Return a car]
    R -->|car becomes unavailable| DB[(MySQL: rentcar)]
    T -->|works out the late fine| DB
    C --> DB
    U --> DB
    L --> DB
```

## Libraries

Both are included in the `lib` folder, so there is nothing to download.

| Library | Used for |
| :-- | :-- |
| mysql-connector-java 5.1.48 | Connecting Java to MySQL |
| jcalendar 1.4 | Date picker |

## Start the project

You need JDK 8 or newer, MySQL and [NetBeans](https://netbeans.apache.org).

**1. Get the code**

```bash
git clone https://github.com/malharshah04/semester-5-miniproject-dbms.git
cd semester-5-miniproject-dbms
```

**2. Create the database**

```bash
mysql -u root -p < database/rentcar.sql
```

In MySQL Workbench, open the file and run it. In Windows PowerShell, `<` doesn't work, so use Workbench or Command Prompt.

**3. Set your MySQL login**

The app uses `root` with no password. If yours is different, set `DB_USER` and `DB_PASSWORD` in your environment, or change the defaults in `src/Rent/Database.java`.

If MySQL 8 refuses the connection, it is because this older connector needs the older login method. Run this in MySQL with your own password:

```sql
ALTER USER 'root'@'localhost' IDENTIFIED WITH mysql_native_password BY 'your-password';
```

MySQL 9 removed that method, so use MySQL 8 or MariaDB.

**4. Run it**

In NetBeans, choose **File > Open Project**, select the folder and press **Run**. Log in with `admin` and `admin123`.

## Database

```mermaid
erDiagram
    CUSTOMER ||--o{ RENTAL : rents
    CARREGISTRATION ||--o{ RENTAL : "is rented"
    CUSTOMER ||--o{ RETURNCAR : returns
    CARREGISTRATION ||--o{ RETURNCAR : "is returned"
    LOGIN {
        int login_id PK
        varchar username
        varchar password
    }
    CARREGISTRATION {
        int id PK
        varchar car_no
        varchar make
        varchar model
        varchar available
    }
    CUSTOMER {
        int id PK
        varchar cust_id
        varchar name
        tinytext address
        varchar mobile
    }
    RENTAL {
        int id PK
        varchar car_id
        varchar cust_id
        int fee
        varchar date
        varchar due
    }
    RETURNCAR {
        int id PK
        varchar carid
        varchar custid
        varchar return_date
        int elap
        int fine
    }
```

This is a learning project: passwords are stored as plain text, so don't use real ones.

### Where each value goes

Set these before you start the app, or change the same names in `src/Rent/Database.java`.

| Name | What to put | If you leave it out |
| :-- | :-- | :-- |
| `DB_URL` | The database address | `jdbc:mysql://localhost:3306/rentcar` |
| `DB_USER` | Your MySQL user | `root` |
| `DB_PASSWORD` | Your MySQL password | Empty |

In Command Prompt, run `set DB_PASSWORD=your-password` and start the app from the same window. To use NetBeans, run `setx DB_PASSWORD "your-password"` once and restart NetBeans.

### Full schema

These are all the tables. You don't need to paste this anywhere, because `database/rentcar.sql` creates them for you.

<details>
<summary>Show the SQL</summary>

```sql
CREATE TABLE IF NOT EXISTS login (
  login_id INT AUTO_INCREMENT PRIMARY KEY,
  username VARCHAR(255),
  password VARCHAR(255)
);

CREATE TABLE IF NOT EXISTS carregistration (
  id        INT AUTO_INCREMENT PRIMARY KEY,
  car_no    VARCHAR(255),
  make      VARCHAR(255),
  model     VARCHAR(255),
  available VARCHAR(255)
);

CREATE TABLE IF NOT EXISTS customer (
  id      INT AUTO_INCREMENT PRIMARY KEY,
  cust_id VARCHAR(255),
  name    VARCHAR(255),
  address TINYTEXT,
  mobile  VARCHAR(15)
);

CREATE TABLE IF NOT EXISTS rental (
  id      INT AUTO_INCREMENT PRIMARY KEY,
  car_id  VARCHAR(255),
  cust_id VARCHAR(255),
  fee     INT,
  date    VARCHAR(255),
  due     VARCHAR(255)
);

CREATE TABLE IF NOT EXISTS returncar (
  id          INT AUTO_INCREMENT PRIMARY KEY,
  carid       VARCHAR(255),
  custid      VARCHAR(255),
  return_date VARCHAR(255),
  elap        INT,
  fine        INT
);
```

</details>

## Credits

The original source files name `afroz` as their author. Licensed under the Apache License 2.0, see `LICENSE`.

---

<p align="center">Made with love ❤️ by <a href="https://github.com/malharshah04">Malhar Shah</a></p>
