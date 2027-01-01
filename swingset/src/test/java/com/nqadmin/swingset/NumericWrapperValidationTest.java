/*
 * Copyright (C) 2026, Brian E. Pangburn & The Pangburn Group
 * SPDX-License-Identifier: BSD-3-Clause
 */
package com.nqadmin.swingset;

import static org.junit.jupiter.api.Assertions.*;

import java.math.BigDecimal;
import java.sql.DriverManager;
import java.text.ParseException;
import java.util.Locale;

import javax.swing.SwingUtilities;
import javax.swing.text.DefaultFormatterFactory;
import javax.swing.text.NumberFormatter;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import com.nqadmin.rowset.JdbcRowSetImpl;
import com.nqadmin.swingset.formatting.SSCurrencyField;
import com.nqadmin.swingset.formatting.SSFormattedTextField;
import com.nqadmin.swingset.formatting.SSIntegerField;
import com.nqadmin.swingset.formatting.SSNumericField;
import com.nqadmin.swingset.utils.SSUtils;

import dev.visdb.seesaw.datasources.DbSupport;
import dev.visdb.seesaw.datasources.products.DbSupportFactory;
import dev.visdb.seesaw.formatting.SsFormat;
import dev.visdb.seesaw.formatting.SsNumericField;
import dev.visdb.seesaw.navigate.RowsModel;
import dev.visdb.seesaw.utils.SsComponent.ValidationCheck;

class NumericWrapperValidationTest {
  @BeforeAll
  static void initialize() {
    SSUtils.init();
  }

  private static BigDecimal decimal(String value) {
    return new BigDecimal(value);
  }

  private static DefaultFormatterFactory factory(SSFormattedTextField field) {
    return (DefaultFormatterFactory) field.getFormatterFactory();
  }

  @Test
  void explicitLimitsRejectWithoutTruncatingAndRetainLegacyType() throws Exception {
    SwingUtilities.invokeAndWait(() -> {
      SSFormattedTextField field = new SSNumericField(3, 2);
      BigDecimal value = decimal("12345.678");
      field.setValue(value);
      assertEquals(value, field.getValue());
      assertTrue(field.componentValidate().isError());
      assertTrue(field.componentValidate().msg().contains("5 integer digits"));
      field.setValue(decimal("12.345"));
      assertTrue(field.componentValidate().isError());
      assertTrue(field.componentValidate().msg().contains("3 decimals"));
      field.setValue(decimal("-12.300"));
      assertTrue(field.componentValidate().isOk());

      SSFormattedTextField integer = new SSIntegerField(3);
      integer.setValue(1234);
      assertTrue(integer.componentValidate().isError());
      assertEquals(1234, ((Number) integer.getValue()).intValue());
      integer.setValue(-123);
      assertTrue(integer.componentValidate().isOk());

      SSFormattedTextField currency = new SSCurrencyField(3, 2);
      currency.setValue(decimal("12.345"));
      assertTrue(currency.componentValidate().isError());
      currency.setValue(decimal("12.30"));
      assertTrue(currency.componentValidate().isOk());
    });
  }

  @Test
  void editAndDisplayFormatsPreservePrecisionAndLocale() throws Exception {
    SwingUtilities.invokeAndWait(() -> {
      var numeric = new SSNumericField(SsNumericField.createFormatterFactory(
          SsFormat.CUSTOM, 3, 2, Locale.US));
      var value = decimal("12345.678");
      var factory = factory(numeric);
      assertEquals("12,345.678", assertDoesNotThrow(
          () -> factory.getEditFormatter().valueToString(value)));
      assertEquals("12,345.68", assertDoesNotThrow(
          () -> factory.getDisplayFormatter().valueToString(value)));
      numeric.setPrecision(7);
      numeric.setDecimals(4);
      assertSame(factory, numeric.getFormatterFactory());
      assertEquals(7, numeric.getPrecision());
      assertEquals(4, numeric.getDecimals());
      assertEquals("12,345.6789", assertDoesNotThrow(
          () -> factory.getDisplayFormatter().valueToString(decimal("12345.6789"))));

      var currency = new SSCurrencyField(9, 2, Locale.GERMANY, Locale.US);
      var currencyFactory = factory(currency);
      assertEquals("$3.10", assertDoesNotThrow(
          () -> currencyFactory.getDisplayFormatter().valueToString(decimal("3.1"))));
      assertEquals("3,10", assertDoesNotThrow(
          () -> currencyFactory.getEditFormatter().valueToString(decimal("3.1"))));
      assertEquals("1,005", assertDoesNotThrow(
          () -> currencyFactory.getEditFormatter().valueToString(decimal("1.005"))));
      currency.setDecimals(3);
      assertSame(currencyFactory, currency.getFormatterFactory());
      assertEquals("3,100", assertDoesNotThrow(
          () -> currencyFactory.getEditFormatter().valueToString(decimal("3.1"))));

      var unlimited = new SSNumericField(SsNumericField.createFormatterFactory(
          SsFormat.CUSTOM, null, null, Locale.US));
      assertEquals("3.14159265", assertDoesNotThrow(
          () -> factory(unlimited).getDisplayFormatter().valueToString(decimal("3.14159265"))));
    });
  }

  @Test
  void localizedCurrencyTextEditRejectsInvalidSuffixAndRecovers() throws Exception {
    SwingUtilities.invokeAndWait(() -> {
      // Select Swing's actual edit formatter without requiring a display server.
      // The verifier below tests the focus-transfer gate, not native focus events.
      var currency = new SSCurrencyField(3, 2, Locale.GERMANY, Locale.US) {
        @Override
        public boolean hasFocus() {
          return true;
        }
      };
      currency.setValue(decimal("12.34"));
      assertSame(factory(currency).getEditFormatter(), currency.getFormatter());

      currency.setText("12,34x");
      assertThrows(ParseException.class, currency::commitEdit);
      assertFalse(currency.isEditValid());
      assertFalse(currency.getInputVerifier().verify(currency));
      assertEquals(decimal("12.34"), currency.getValue());

      currency.setText("12,34567890123456789");
      assertDoesNotThrow(currency::commitEdit);
      assertTrue(currency.isEditValid()); // Syntactically valid, but exceeds app scale.
      assertEquals(decimal("12.34567890123456789"), currency.getValue());
      assertTrue(currency.componentValidate().isError());
      assertFalse(currency.getInputVerifier().verify(currency));

      currency.setText("12,30");
      assertDoesNotThrow(currency::commitEdit);
      assertEquals(decimal("12.30"), currency.getValue());
      assertTrue(currency.componentValidate().isOk());
      assertTrue(currency.getInputVerifier().verify(currency));
      assertTrue(currency.allValidate().isValid());
    });
  }

  @Test
  void plainSwingFormatterIsNotReconfiguredOnConstruction() throws Exception {
    SwingUtilities.invokeAndWait(() -> {
      var format = java.text.NumberFormat.getNumberInstance(Locale.US);
      format.setMaximumIntegerDigits(8);
      format.setMaximumFractionDigits(5);
      var factory = new DefaultFormatterFactory(new NumberFormatter(format));
      var field = new SSNumericField(factory);
      assertSame(factory, field.getFormatterFactory());
      assertEquals(8, field.getPrecision());
      assertEquals(5, field.getDecimals());
      assertEquals(5, format.getMaximumFractionDigits());
    });
  }

  @Test
  void databaseLimitsWarnForScaleAndRejectIntegerOverflow() throws Exception {
    try (var connection = DriverManager.getConnection("jdbc:h2:mem:numeric_wrapper");
         var statement = connection.createStatement()) {
      statement.execute("CREATE TABLE amounts (id INTEGER PRIMARY KEY,"
          + " amount NUMERIC(5,2), rate DECFLOAT(4))");
      statement.execute("INSERT INTO amounts VALUES (1, 123.45, 1.25)");
      var rowSet = new JdbcRowSetImpl(connection);
      rowSet.setCommand("SELECT id, amount, rate FROM amounts");
      rowSet.execute();
      var field = new SSNumericField[1];
      var model = new RowsModel[1];
      var rate = new SSNumericField[1];
      DbSupport previous = SSUtils.getOption(DbSupport.class);
      try {
        DbSupportFactory.setDbSupportGlobalOption(connection);
        SwingUtilities.invokeAndWait(() -> {
          field[0] = new SSNumericField(SsNumericField.createFormatterFactory(
              SsFormat.CUSTOM, null, null, Locale.US));
          model[0] = SSUtils.findRowsModel(rowSet);
          model[0].bind(field[0], "amount");
          rate[0] = new SSNumericField();
          model[0].bind(rate[0], "rate");
        });
        SwingUtilities.invokeAndWait(() -> {
          var numeric = field[0];
          assertEquals(3, numeric.getPrecision());
          assertEquals(2, numeric.getDecimals());
          assertEquals(-1, rate[0].getPrecision());
          assertEquals(-1, rate[0].getDecimals());
          rate[0].setValue(decimal("0.0012345"));
          assertTrue(rate[0].componentValidate().isWarning());
          assertTrue(rate[0].componentValidate().msg().contains("5 significant digits"));
          rate[0].setValue(decimal("0.0012340"));
          assertTrue(rate[0].componentValidate().isOk());
          numeric.setValue(decimal("1234.5"));
          assertTrue(numeric.componentValidate().isError());
          assertTrue(model[0].hasError(numeric));
        });
        SwingUtilities.invokeAndWait(() -> {
          var numeric = field[0];
          // Exercise the document/formatter path as well as programmatic setValue.
          numeric.setText("-999.995");
          assertDoesNotThrow(numeric::commitEdit);
          assertTrue(numeric.componentValidate().isError());
          assertTrue(numeric.componentValidate().msg().contains("after rounding"));
          assertFalse(numeric.getInputVerifier().verify(numeric));
          assertTrue(model[0].hasError(numeric));
          assertEquals(0, decimal("123.45").compareTo(
              assertDoesNotThrow(() -> rowSet.getBigDecimal("amount"))));

          numeric.setText("1.235");
          assertDoesNotThrow(numeric::commitEdit);
          ValidationCheck warning = numeric.componentValidate();
          assertTrue(warning.isWarning(), warning.toString());
          assertFalse(model[0].hasError(numeric));
          assertTrue(numeric.allValidate().isValid());
          assertTrue(numeric.allValidate().hasWarning());
          assertTrue(numeric.getInputVerifier().verify(numeric));
          assertEquals(decimal("1.235"), numeric.getValue());
          model[0].commit();
        });
        try (var result = statement.executeQuery("SELECT amount, rate FROM amounts WHERE id = 1")) {
          assertTrue(result.next());
          assertEquals(decimal("1.24"), result.getBigDecimal(1));
          assertEquals(0, decimal("0.001234").compareTo(result.getBigDecimal(2)));
        }
        SwingUtilities.invokeAndWait(() -> {
          var numeric = field[0];
          numeric.setValue(decimal("1.23"));
          assertTrue(numeric.componentValidate().isOk());
          assertFalse(model[0].hasError(numeric));
          numeric.setDecimals(2);
          numeric.setValue(decimal("1.234"));
          assertTrue(numeric.componentValidate().isError());
          numeric.setValue(decimal("1.23"));
        });
      } finally {
        SwingUtilities.invokeAndWait(() -> {});
        SwingUtilities.invokeAndWait(() -> {});
        SSUtils.setOption(DbSupport.class, previous);
      }
    }
  }
}
