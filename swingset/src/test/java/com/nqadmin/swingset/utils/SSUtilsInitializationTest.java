/* SPDX-License-Identifier: BSD-3-Clause */
package com.nqadmin.swingset.utils;

import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Set;
import javax.sql.RowSet;
import javax.sql.rowset.RowSetProvider;
import com.nqadmin.rowset.JdbcRowSetImpl;
import dev.visdb.seesaw.utils.SsComponent;
import dev.visdb.seesaw.utils.SsUtils.KeyInfo;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import dev.visdb.seesaw.datasources.DbSupport;
import dev.visdb.seesaw.datasources.products.H2DbSupport;

import static org.junit.jupiter.api.Assertions.*;

class SSUtilsInitializationTest {
  @BeforeAll
  static void initialize() {
    SSUtils.init();
  }

  @Test
  void registersAndReplacesDatabaseSupportWithoutClosingConnections() throws Exception {
    DbSupport previous = SSUtils.getOption(DbSupport.class);
    try (Connection first = DriverManager.getConnection("jdbc:h2:mem:ssutils_first");
         Connection second = DriverManager.getConnection("jdbc:h2:mem:ssutils_second")) {
      SSUtils.setDatabaseConnection(first);
      DbSupport installed = SSUtils.getOption(DbSupport.class);
      assertInstanceOf(H2DbSupport.class, installed);
      assertSame(first, installed.getSharedConnection());

      assertThrows(SQLException.class, () -> SSUtils.setDatabaseConnection(null));
      assertThrows(SQLException.class, () -> SSUtils.setDatabaseConnection(unknownDatabase()));
      assertSame(installed, SSUtils.getOption(DbSupport.class));

      SSUtils.setDatabaseConnection(second);
      assertSame(second, SSUtils.getOption(DbSupport.class).getSharedConnection());
      assertFalse(first.isClosed());
      assertFalse(second.isClosed());

      first.close();
      assertThrows(SQLException.class, () -> SSUtils.setDatabaseConnection(first));
      assertSame(second, SSUtils.getOption(DbSupport.class).getSharedConnection());
    } finally {
      SSUtils.setOption(DbSupport.class, previous);
    }
  }

  @Test
  void legacyPrimaryKeyLookupUsesTheSourceTable() throws Exception {
    DbSupport previous = SSUtils.getOption(DbSupport.class);
    try (Connection connection = DriverManager.getConnection("jdbc:h2:mem:ssutils_keys");
         var statement = connection.createStatement();
         var rows = new JdbcRowSetImpl(connection)) {
      SSUtils.setDatabaseConnection(connection);
      statement.execute("CREATE TABLE test_keys (id INTEGER, seq INTEGER, PRIMARY KEY (id, seq))");
      rows.setCommand("SELECT id AS key_id, seq FROM test_keys");
      rows.execute();

      var expected = Set.of(new KeyInfo(1, "ID"), new KeyInfo(2, "SEQ"));
      var byIndex = SSUtils.getPrimaryKeyInfoForTable(rows, 1);
      assertEquals(2, byIndex.size());
      assertEquals(expected, Set.copyOf(byIndex));
      assertEquals(expected, Set.copyOf(SSUtils.getPrimaryKeyInfoForTable(rows, "KEY_ID")));

      rows.setCommand("SELECT COUNT(*) FROM test_keys");
      rows.execute();
      assertTrue(SSUtils.getPrimaryKeyInfoForTable(rows, 1).isEmpty());
    } finally {
      SSUtils.setOption(DbSupport.class, previous);
    }
  }

  @Test
  void legacyDefaultKeySetupSkipsUnboundConnectedAndJoinedRowSets() throws Exception {
    assertDoesNotThrow(() -> SSUtils.setupDefaultPrimaryKeys(componentFor(null)));
    try (var connected = RowSetProvider.newFactory().createJdbcRowSet();
         var joined = RowSetProvider.newFactory().createJoinRowSet()) {
      assertDoesNotThrow(() -> SSUtils.setupDefaultPrimaryKeys(componentFor(connected)));
      assertDoesNotThrow(() -> SSUtils.setupDefaultPrimaryKeys(componentFor(joined)));
    }
  }

  private static SsComponent componentFor(RowSet rows) {
    return (SsComponent) Proxy.newProxyInstance(SsComponent.class.getClassLoader(),
        new Class<?>[] { SsComponent.class }, (proxy, method, args) -> {
          if ("getRowSet".equals(method.getName())) {
            return rows;
          }
          throw new AssertionError("Unexpected component operation: " + method.getName());
        });
  }

  private static Connection unknownDatabase() {
    DatabaseMetaData metadata = (DatabaseMetaData) Proxy.newProxyInstance(
        DatabaseMetaData.class.getClassLoader(), new Class<?>[] { DatabaseMetaData.class },
        (proxy, method, args) -> {
          if ("getDatabaseProductName".equals(method.getName())) {
            return "SwingSetTestUnknownDatabase";
          }
          throw new AssertionError("Unexpected metadata operation: " + method.getName());
        });
    return (Connection) Proxy.newProxyInstance(Connection.class.getClassLoader(),
        new Class<?>[] { Connection.class }, (proxy, method, args) -> {
          return switch (method.getName()) {
            case "isClosed" -> false;
            case "getMetaData" -> metadata;
            default -> throw new AssertionError("Unexpected connection operation: " + method.getName());
          };
        });
  }
}
