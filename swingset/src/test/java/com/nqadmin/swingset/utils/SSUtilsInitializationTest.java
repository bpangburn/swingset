/* SPDX-License-Identifier: BSD-3-Clause */
package com.nqadmin.swingset.utils;

import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.DriverManager;
import java.sql.SQLException;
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
