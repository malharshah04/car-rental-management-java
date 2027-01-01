# Car Rental Desk in Java

A desktop app for a car rental agency that works like the board behind the desk. Every car has a key on a hook. Hand a key over and a slip with the customer's name hangs there until the car comes back.

## Features

- **Board of keys.** The tag has the car's colour and number plate. Keys swing when you touch them. Press one, or drag it down to the counter.
- **Renting.** The car rolls up to the counter. Pick the customer and the days, and the price works itself out.
- **Returning.** Press a slip to take the key back. Late slips turn red, and the fine is Rs 100 for each late day.
- **Cars and customers.** Add, change and remove them.
- **Rental book.** Every rental, with what was paid and when the car came back.
- **Keyboard.** Arrow keys move along the board and Enter picks a key.

## How it works

```mermaid
flowchart TD
    B[Board: press a key or a slip] --> Q{Is the key there?}
    Q -->|yes| H[Hand over: customer and days]
    Q -->|no| T[Take back: late days and fine]
    H --> D[Desk.java checks the rules]
    T --> D
    D --> S[(MySQL: car_desk)]
```

## Libraries

| Library | Used for |
| :-- | :-- |
| Swing and Java2D, part of Java | The window and every drawing |
| mysql-connector-j 26.10.0, in the `lib` folder | Connecting to MySQL |

## Before you run it

- **Import the database.** Run `database/car_desk.sql`. It makes a new database called `car_desk` with eight sample cars.
- **Make the first login.** The app asks for it the first time it opens.
- **Old accounts don't carry over.** The earlier version's `rentcar` database is left alone.

## Start the project

You need JDK 17 or newer and [MySQL](https://dev.mysql.com/downloads/) 8 or newer.

**1. Get the code**

```bash
git clone https://github.com/malharshah04/car-rental-management-java.git
cd car-rental-management-java
```

**2. Make the database**

```bash
mysql -u root -p < database/car_desk.sql
```

Or open `database/car_desk.sql` in MySQL Workbench and run it. In PowerShell `<` doesn't work, so use Workbench or Command Prompt.

**3. Tell the app your MySQL login**

In Command Prompt:

```bat
set DB_USER=root
set DB_PASSWORD=your-password
```

**4. Run it** from the same Command Prompt:

```bat
javac -encoding UTF-8 -cp "lib/*" -d build\classes src\rent\*.java
xcopy /E /I /Y src\rent\fonts build\classes\rent\fonts
java -cp "build\classes;lib/*" rent.App
```

On Mac or Linux:

```bash
export DB_USER=root DB_PASSWORD=your-password
javac -encoding UTF-8 -cp "lib/*" -d build/classes src/rent/*.java
cp -r src/rent/fonts build/classes/rent/
java -cp "build/classes:lib/*" rent.App
```

In NetBeans, choose **File > Open Project**, pick the folder and press **Run**. Set the password with `setx DB_PASSWORD "your-password"` once, then restart NetBeans.

**5. Make the first login.** The app asks for it the first time. After that, staff add their colleagues with **New colleague**.

### What to put where

| Name | What to put | If you leave it out |
| :-- | :-- | :-- |
| `DB_URL` | The database address | `jdbc:mysql://localhost:3306/car_desk` |
| `DB_USER` | Your MySQL user | `root` |
| `DB_PASSWORD` | Your MySQL password | Empty |

| To change | Look in |
| :-- | :-- |
| The fine for a late day | `FINE` in `src/rent/Desk.java` |
| The sample cars | The end of `database/car_desk.sql` |
| The colours | The top of `src/rent/Kit.java` |
| The colours a car can have | `PAINT` in `src/rent/Cars.java` |

Never write your password into the code. There are no other keys.

## Database

`database/car_desk.sql` makes a new database called `car_desk` with all of these tables and eight sample cars.

```mermaid
erDiagram
    CAR ||--o{ RENTAL : "is rented"
    CUSTOMER ||--o{ RENTAL : rents
    STAFF {
        varchar username PK
        varchar name
        binary salt
        binary password
    }
    CAR {
        int id PK
        varchar plate
        varchar make
        varchar model
        enum body
        varchar colour
        int rate
        boolean sold
    }
    CUSTOMER {
        int id PK
        varchar name
        varchar phone
        varchar address
        boolean gone
    }
    RENTAL {
        int id PK
        int car FK
        int customer FK
        date starts
        date due
        int fee
        date returned
        int fine
    }
```

A car is out while it has a rental with no `returned` day, so a key can't be handed out twice. If you used the earlier version, its `rentcar` database is left alone.

## Good to know

- Passwords are stored as PBKDF2 hashes. There is no built-in `admin` login any more.
- Removing a customer erases their phone and address. Old rentals keep the name.
- This is a learning project. Every copy of the app needs the MySQL login, so use it on computers you trust.

## Tests

Use an empty copy of the database, because the test changes it.

```bash
javac -cp "lib/*" -d build/test src/rent/Desk.java tests/DeskTest.java
java -cp "build/test:lib/*" DeskTest
```

## Credits

**Designed and built by [Malhar Shah](https://github.com/malharshah04).**

- The report and the videos in `Project Video and Images` show the first version.
- Fonts: Overpass and Overpass Mono, under the SIL Open Font License.

---

<p align="center">Made with love ❤️ by <a href="https://github.com/malharshah04">Malhar Shah</a></p>
