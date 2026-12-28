# SwingSet

SwingSet is an open source Java Swing toolkit that provides data-aware replacements and helpers for building database-backed Swing user interfaces.

See [IDE_SETUP.md](IDE_SETUP.md) for Eclipse m2e / NetBeans import instructions, Java 25 development settings, and tracked IDE configuration.

This repository is a multi-module Maven project:

| Module | Description |
| --- | --- |
| [`swingset`](swingset/) | Core SwingSet library components. |
| [`swingset-demo`](swingset-demo/) | Sample/demo application showing the SwingSet components with an in-memory H2 database. |

## SwingSet 5 date picker

`com.nqadmin.swingset.formatting.SSLGoodDatePicker` exposes Seesaw's database-aware LGoodDatePicker integration through SwingSet. It supports JDBC `DATE` columns and uses `java.time.LocalDate` for date values. The built-in `SSDateField` and `SSTimestampField` formatters retain SwingSet 4's `java.util.Date` contract. They use `java.sql.Date` and `java.sql.Timestamp` for parsed values and database reads. Caller-supplied formatter factories keep their own conversion rules.

```java
import com.nqadmin.swingset.formatting.SSLGoodDatePicker;

SSLGoodDatePicker picker = new SSLGoodDatePicker(rowsModel, "effective_date");
```

A no-argument constructor is also available for subsequent binding via the existing rows model. The LGoodDatePicker integration is a transitive dependency of SwingSet; Maven applications do not need a separate dependency declaration. See TestBaseComponents in the demo for a working example.

## Grid insertion

SwingSet supplies a default insert handler when the application omits one or clears it with `null`. If a connected `JdbcRowSet` cannot see the newly inserted row, the handler re-executes the query. Applications with filtered or specially ordered results should supply their own `SSDataGridHandler` to handle refresh and row positioning. A custom handler replaces the default.

## Quick build

Use JDK 25 and Maven 3.9.6 or newer (CI uses 3.9.16). Until SeeSaw 0.5.2 is published, build SeeSaw locally first. CI builds the required SeeSaw modules at a fixed upstream commit on every run; see [the build setup action](.github/actions/setup-wrapper-build/action.yml) for the pin. The full local build below also produces the contributed database-support samples for jGAS testing. Newer SeeSaw revisions may use the same Maven version.

```bash
git clone https://github.com/visdb-dev/seesaw.git
git -C seesaw checkout --detach 062de97ffc0e38c77b26209c078b13a1fee5b324
(cd seesaw && mvn -B -ntp -DskipTests -Dmaven.javadoc.skip=true clean install)

git clone --branch SS-5-WRAPPER https://github.com/bpangburn/swingset.git
cd swingset
mvn -B -ntp clean verify
```

The built artifacts will be written to each module's `target/` directory.

## More information

- Demo documentation: [`swingset-demo/README.md`](swingset-demo/README.md)
- Issues: <https://github.com/bpangburn/swingset/issues>
- Contact: `swingset#NO-SPAM#@pangburngroup.com`

## License

SwingSet is distributed under the BSD 3-Clause License. See [`LICENSE.md`](LICENSE.md).
