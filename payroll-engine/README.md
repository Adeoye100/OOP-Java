# Mini Java Swing Payroll & Tax Engine

A Java 17 Swing desktop app for running payroll and checking illustrative tax brackets. It uses only the JDK standard library, with no Maven, Gradle, or external JARs.

## Concepts in the code

1. Encapsulation: every model and UI field is `private`, exposed through getters and validated setters.
2. Three-level inheritance: `Person` -> `Employee` -> `Manager`.
3. Inherited identity fields: `Employee` and `Manager` pass `id` and `name` up to `Person` via `super(...)`.
4. Role-specific attributes: `Employee` adds `jobTitle`, `department`, `salary`, and `bonus`; `Manager` adds `teamSize` and overrides `getStatus()`.
5. Conditional setter validation: setters reject `null` or blank strings, non-positive or non-finite salaries, raises above `MAX_RAISE_RATE = 0.25` (exempting initial assignment from `0.0`), negative or non-finite bonuses, and negative `teamSize`.
6. Bracket checks with `>=`: `TaxCalculator.rateFor` tests thresholds highest-first so exact boundary values land in the higher tier.
7. Single-level ternary operator: the Manager surcharge is computed with `status.trim().equals(MANAGER_STATUS) ? MANAGER_SURCHARGE_RATE : 0.0`.
8. Compound assignments (`+=` and `-=`): `PayrollService` adds bonus with `+=` and subtracts tax with `-=`.
9. Three-stage calculation loop: `PayrollService.run` reads salary and role in stage `(a)`, computes gross pay and tax rate in stage `(b)`, then computes tax and net pay in stage `(c)`.

## Compile and run on Linux

Tested on Ubuntu (`x86_64`) with OpenJDK 17 (`javac 17.0.21.1`). Run these commands from `payroll-engine/`:

```bash
cd payroll-engine
mkdir -p out
javac -d out src/model/*.java src/service/*.java src/ui/*.java src/app/*.java
```

Start the Swing window:

```bash
java -cp out app.Main
```

Run the console self-check:

```bash
java -cp out app.SelfCheck
```

## Class diagram

```text
+-----------------------+
|      model.Person     |
+-----------------------+
| - id: String          |
| - name: String        |
+-----------------------+
| + getId / setId       |
| + getName / setName   |
+-----------------------+
            ^
            | extends
+-------------------------------+       uses       +-------------------------+
|         model.Employee        |<-----------------|  service.PayrollService |
+-------------------------------+                  +-------------------------+
| + MAX_RAISE_RATE = 0.25       |                  | + run(List<Employee>)   |
| - jobTitle: String            |                  +-------------------------+
| - department: String          |                               |
| - salary: double              |                               | queries
| - bonus: double               |                               v
+-------------------------------+                  +-------------------------+
| + getStatus(): "Employee"     |                  |  service.TaxCalculator  |
| + getters / validated setters |                  +-------------------------+
+-------------------------------+                  | + rateFor(gross,status) |
            ^                                      +-------------------------+
            | extends
+-----------------------+                          +-------------------------+
|     model.Manager     |                          |    model.Payslip (rec)  |
+-----------------------+                          +-------------------------+
| - teamSize: int       |                          | - name: String          |
| + getTeamSize()       |                          | - gross, tax, net: dbl  |
| + setTeamSize(int)    |                          +-------------------------+
| + getStatus():"Manager"|                         | + format(): String      |
+-----------------------+                          +-------------------------+

+-----------------------+       launches       +-------------------------+
|       app.Main        |--------------------->|      ui.MainFrame       |
+-----------------------+  invokeLater (EDT)   +-------------------------+
                                               | - CURRENCY = "NGN"      |
+-----------------------+                      | - Swing form, table,    |
|     app.SelfCheck     |                      |   payslips & status bar |
+-----------------------+                      +-------------------------+
```

## Illustrative tax disclaimer

The tax brackets (`>= 300000.0` at 30%, `>= 100000.0` at 20%, `>= 50000.0` at 10%, `< 50000.0` at 5%) and the `5%` Manager surcharge are illustrative numbers for a class project. They do not match real tax law in any jurisdiction.

## Monetary precision

Money is stored as `double` here to fit the project brief. Production payroll software should use `java.math.BigDecimal` or integer minor units (such as kobo or cents) instead, as recommended in *Effective Java* (3rd ed.), Item 60 (*Avoid `float` and `double` if exact answers are required*).

## Assumptions

- Setters in `Person`, `Employee`, and `TaxCalculator.rateFor` trim input strings after rejecting `null` and `isBlank()`, so direct callers get the same cleaned values as the UI.
- `Employee.setSalary` applies the 25% raise limit (`MAX_RAISE_RATE = 0.25`) only when increasing an existing positive salary. Initial assignment from `0.0` is exempt, and lowering a salary to another positive value is allowed.
- Displayed amounts (`%.2f`) format with `Locale.US` so decimal points stay consistent across host locales.
- `Base Salary` and `Bonus` require explicit numbers. Leaving a numeric box blank triggers `NumberFormatException` and shows a message in the status bar instead of silently defaulting to zero.
- The Swing form collects ID, name, job title, department, role, base salary, and bonus without a `Team Size` box. Managers created in the UI use the 6-argument `Manager` constructor, which sets `teamSize` to `0`, while `Manager.getTeamSize()` and `setTeamSize(int)` still enforce `>= 0` in the model.
- The UI includes a live tax preview (via `TaxCalculator.rateFor`), a roster filter box, `+10% Raise` and `+25% Max` pre-fill buttons, a `Fill Sample` preset button, a Net/Tax summary bar, and a `Copy Payslips` button backed by the system clipboard.
- Selecting a table row does not overwrite `Base Salary`, so you can either pick a row first or type the new salary first before clicking `Update Salary`.
- `PayrollService.run(List<Employee>)` rejects `null` elements inside a non-empty list, along with `null` or empty lists.
- At a gross pay of `99999.00` in the 10% bracket, tax is `9999.90` and exact net pay (`gross - tax`) is `89999.10`.
