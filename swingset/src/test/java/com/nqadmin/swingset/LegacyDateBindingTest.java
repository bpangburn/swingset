/*
 * Copyright (C) 2026, Brian E. Pangburn & The Pangburn Group
 * SPDX-License-Identifier: BSD-3-Clause
 */
package com.nqadmin.swingset;

import static org.junit.jupiter.api.Assertions.*;

import java.sql.Date;
import java.sql.DriverManager;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;

import javax.swing.SwingUtilities;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import com.nqadmin.rowset.JdbcRowSetImpl;
import com.nqadmin.swingset.formatting.SSDateField;
import com.nqadmin.swingset.formatting.SSTimestampField;
import com.nqadmin.swingset.utils.SSUtils;

import dev.visdb.seesaw.datasources.DbSupport;
import dev.visdb.seesaw.datasources.products.DbSupportFactory;
import dev.visdb.seesaw.formatting.SsDateField;
import dev.visdb.seesaw.formatting.SsFormat;
import dev.visdb.seesaw.navigate.RowsModel;

class LegacyDateBindingTest {
  @BeforeAll
  static void initialize() {
    SSUtils.init();
  }

  @Test
  void customFactoryAndNativeSeeSawValuesStayUnchanged() throws Exception {
    SwingUtilities.invokeAndWait(() -> {
      LocalDate leapDay = LocalDate.of(2024, 2, 29);
      var factory = SsDateField.createFormatterFactory(SsFormat.DATE_YYYYMMDD_STROKE);
      var custom = new SSDateField(factory);
      custom.setValue(leapDay);
      assertSame(factory, custom.getFormatterFactory());
      assertSame(leapDay, custom.getValue());
      var nativeField = new SsDateField(SsFormat.DATE_YYYYMMDD_STROKE);
      nativeField.setValue(leapDay);
      assertEquals(leapDay, assertDoesNotThrow(
          () -> nativeField.getFormatter().stringToValue("2024-02-29")));
    });
  }

  @Test
  void dateAndTimestampRoundTripThroughJdbcRowSet() throws Exception {
    DbSupport previous = SSUtils.getOption(DbSupport.class);
    try (var connection = DriverManager.getConnection("jdbc:h2:mem:legacy_dates");
         var statement = connection.createStatement()) {
      DbSupportFactory.setDbSupportGlobalOption(connection);
      statement.execute("CREATE TABLE events (id INTEGER PRIMARY KEY, d DATE, t TIMESTAMP(9))");
      statement.execute("INSERT INTO events VALUES (1, DATE '2024-02-29', "
          + "TIMESTAMP '2024-02-29 10:15:30.123456789')");
      var rowSet = new JdbcRowSetImpl(connection);
      rowSet.setCommand("SELECT id, d, t FROM events");
      rowSet.execute();
      var dates = new SSDateField[1];
      var times = new SSTimestampField[1];
      var models = new RowsModel[1];
      try {
        SwingUtilities.invokeAndWait(() -> {
          models[0] = SSUtils.findRowsModel(rowSet);
          dates[0] = new SSDateField(SSDateField.YYYYMMDD);
          times[0] = new SSTimestampField();
          models[0].bind(dates[0], "d");
          models[0].bind(times[0], "t");
        });
        SwingUtilities.invokeAndWait(() -> {
          assertEquals(Date.valueOf("2024-02-29"), dates[0].getValue());
          assertEquals(Timestamp.valueOf("2024-02-29 10:15:30.123456789"), times[0].getValue());
          dates[0].setText("2025-01-31");
          assertDoesNotThrow(dates[0]::commitEdit);
          assertInstanceOf(java.util.Date.class, dates[0].getValue());
          models[0].commit();
        });
        try (var rs = statement.executeQuery("SELECT d, t FROM events")) {
          assertTrue(rs.next());
          assertEquals(LocalDate.of(2025, 1, 31), rs.getObject(1, LocalDate.class));
          assertEquals(LocalDateTime.parse("2024-02-29T10:15:30.123456789"),
              rs.getObject(2, LocalDateTime.class));
        }
        SwingUtilities.invokeAndWait(() -> {
          dates[0].setValue(null);
          times[0].setText("2025-01-31 23:45:56");
          assertDoesNotThrow(times[0]::commitEdit);
          assertInstanceOf(java.util.Date.class, times[0].getValue());
          models[0].commit();
        });
        try (var rs = statement.executeQuery("SELECT d, t FROM events")) {
          assertTrue(rs.next());
          assertNull(rs.getDate(1));
          assertEquals(Timestamp.valueOf("2025-01-31 23:45:56"), rs.getTimestamp(2));
        }
      } finally {
        // Drain pending RowSet notifications before the connection closes.
        SwingUtilities.invokeAndWait(() -> {});
        SwingUtilities.invokeAndWait(() -> {});
      }
    } finally {
      SSUtils.setOption(DbSupport.class, previous);
    }
  }
}
