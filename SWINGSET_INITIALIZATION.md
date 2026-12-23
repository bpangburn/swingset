# SwingSet initialization and migration testing

Use the same application source with SwingSet 4.0.15 and SwingSet 5.

```java
import com.nqadmin.swingset.utils.SSUtils;

// At startup, before constructing Swing components:
SSUtils.init();

// After login, with an existing open java.sql.Connection:
SSUtils.setDatabaseConnection(connection);
```

Handle SQLException through the application's normal database error path.
SwingSet 4 validates the connection but does not retain it. SwingSet 5
uses the SeeSaw DbSupport factory to choose a provider and stores the result
as the global database option. The method rejects the generic fallback rather
than silently accepting potentially incorrect database-specific behavior.
An unsuccessful call leaves the previous global option unchanged.

The application owns the supplied connection. Keep it open for shared
database operations and replace it on reconnect before creating new bound
screens. Dispose of old screens before changing the database context.
Continue creating JdbcRowSetImpl instances as before. JdbcRowSetImpl.close()
can close a supplied connection: do not close a shared connection while
other RowSets or database support still need it.

## PostgreSQL

The wrapper includes a NetBeans Lookup registration for SeeSaw's PostgreSQL
sample creator at position 5000. The sample implementation is external:
add the locally built SeeSaw `dbsupport-0.5.2.jar` from
`contrib/dbsupport` to the runtime classpath, together with the normal
SeeSaw runtime dependencies and your PostgreSQL JDBC driver. The sample
module is not currently published to Maven Central, so this PR does not
make it a mandatory Maven dependency or copy its source. The earlier
standalone PostgreSQL registration JAR is no longer needed with this
wrapper. When upstream publishes a registered PostgreSQL provider, revisit
this registration and remove the sample JAR from the application.

The common classpath is a migration testing configuration, not a new
SwingSet 4 dependency requirement. Keep only one version of each dependency
and exactly one SwingSet JAR. Keep the normal SwingSet 4 logging dependencies
alongside the SwingSet 5 runtime set. Remove the temporary jGAS compatibility
JARs; the public SSUtils API replaces them.

## Switching versions

Use the same JDK (21 or 25 for current jGAS migration testing), swap only the
SwingSet JAR, clean the project, recompile, and restart. Do not mix compiled
application classes across the two versions; some legacy classes became
interfaces in the wrapper. Validate the unified dependency set in both
configurations, including logging, annotation processing, database startup
and representative application screens.

The common-classpath configuration and PostgreSQL provider registration
must be verified against the actual jGAS dependency inventory before deployment.
