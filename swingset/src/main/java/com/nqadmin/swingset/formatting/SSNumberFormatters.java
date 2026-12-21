/*
 * Copyright (C) 2026, Brian E. Pangburn & The Pangburn Group
 * SPDX-License-Identifier: BSD-3-Clause
 */
package com.nqadmin.swingset.formatting;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.math.RoundingMode;
import java.sql.JDBCType;
import java.text.DecimalFormat;
import java.text.NumberFormat;
import java.util.function.Consumer;
import java.util.function.ToIntFunction;

import javax.swing.JFormattedTextField.AbstractFormatter;
import javax.swing.JFormattedTextField.AbstractFormatterFactory;
import javax.swing.text.DefaultFormatterFactory;
import javax.swing.text.NumberFormatter;

import dev.visdb.seesaw.datasources.ColumnInfo;
import dev.visdb.seesaw.datasources.RowSetOps;
import dev.visdb.seesaw.formatting.NumberField;
import dev.visdb.seesaw.formatting.SsNumberFormatter;
import dev.visdb.seesaw.utils.SsComponent.ValidationCheck;

/** Numeric-field support for wrappers retaining the SwingSet 4 field hierarchy. */
final class SSNumberFormatters {
  private SSNumberFormatters() {}

  // Shared compatibility behavior for fields that retain SSFormattedTextField
  // instead of extending Seesaw's NumberField hierarchy.
  static void cleanField(SSFormattedTextField field) {
    field.setValue(field.getAllowNull() ? null : Integer.valueOf(0));
  }

  // Keep application limits separate from database limits. SeeSaw's public
  // ValidationCheck API handles severity, decoration and write eligibility.
  private record Limits(Integer integerDigits, Integer fractionDigits,
                        Integer significantDigits, RoundingMode rounding) {
    private static final Limits NONE = new Limits(null, null);

    Limits(Integer integerDigits, Integer fractionDigits) {
      this(integerDigits, fractionDigits, null, null);
    }

    static Limits from(ColumnInfo info) {
      return new Limits(info.integerDigits().orElse(null), info.fractionDigits().orElse(null),
          info.significantDigits().orElse(null), info.rounding().orElse(null));
    }

    String roundingText() {
      if (rounding == null)
        return "DB may round";
      return rounding == RoundingMode.DOWN ? "DB truncates" : "DB rounds";
    }
  }

  private static Limits columnLimits(SSFormattedTextField field) {
    if (field.getRowSet() == null || field.getColumnName() == null || field.getColumnIndex() <= 0)
      return Limits.NONE;
    return RowSetOps.columnInfo(field.getRowSet(), field.getColumnIndex())
        .filter(info -> info.type() == JDBCType.DECIMAL || info.type() == JDBCType.NUMERIC)
        .map(Limits::from).orElse(Limits.NONE);
  }

  private static SsNumberFormatter editFormatter(AbstractFormatterFactory factory) {
    return factory instanceof DefaultFormatterFactory defaults
        && defaults.getEditFormatter() instanceof SsNumberFormatter formatter
        ? formatter : null;
  }

  private static Limits applicationLimits(SSFormattedTextField field) {
    SsNumberFormatter formatter = editFormatter(field.getFormatterFactory());
    return formatter == null ? Limits.NONE
        : new Limits(formatter.getIntegerDigits(), formatter.getFractionDigits());
  }

  static ValidationCheck validate(SSFormattedTextField field) {
    Object value = field.getValue();
    if (value == null)
      return ValidationCheck.errorUnless(field.getAllowNull(),
          () -> field.getDisplayColumnName() + ": null not allowed");
    BigDecimal number = decimalValue(value);
    if (number == null)
      return ValidationCheck.OK; // Base validation handles parsing/type errors.

    Limits app = applicationLimits(field);
    Limits column = columnLimits(field);
    BigDecimal shown = number;
    if (field.getFormatterFactory() instanceof DefaultFormatterFactory factory) {
      DecimalFormat display = decimalFormat(factory.getDisplayFormatter());
      if (display != null)
        shown = number.multiply(BigDecimal.valueOf(display.getMultiplier()));
    }

    String error = digitError(shown, app);
    if (error == null)
      error = digitError(number, new Limits(column.integerDigits(), null));
    if (error != null)
      return ValidationCheck.error(field.getDisplayColumnName() + ": " + error);
    String warning = digitError(number, new Limits(null, column.fractionDigits()));
    // Rounding can carry into the integer part, e.g. 999.995 in NUMERIC(5,2).
    // Check the predicted result without changing the value sent to the driver.
    if (warning != null && column.rounding() != null) {
      if (column.rounding() == RoundingMode.UNNECESSARY)
        return ValidationCheck.error(field.getDisplayColumnName() + ": " + warning);
      BigDecimal rounded = number.setScale(column.fractionDigits(), column.rounding());
      String overflow = digitError(rounded, new Limits(column.integerDigits(), null));
      if (overflow != null)
        return ValidationCheck.error(field.getDisplayColumnName() + ": " + overflow
            + " after rounding");
    }
    if (warning == null && column.significantDigits() != null && number.signum() != 0) {
      int digits = number.stripTrailingZeros().precision();
      if (digits > column.significantDigits())
        warning = digits + " significant digits, max " + column.significantDigits();
    }
    return warning == null ? ValidationCheck.OK
        : ValidationCheck.warning(field.getDisplayColumnName() + ": " + warning
            + "; " + column.roundingText());
  }

  private static BigDecimal decimalValue(Object value) {
    return switch (value) {
      case BigDecimal decimal -> decimal;
      case BigInteger integer -> new BigDecimal(integer);
      case Byte b -> BigDecimal.valueOf(b.longValue());
      case Short n -> BigDecimal.valueOf(n.longValue());
      case Integer n -> BigDecimal.valueOf(n.longValue());
      case Long n -> BigDecimal.valueOf(n);
      case Float n when Float.isFinite(n) -> new BigDecimal(n.toString());
      case Double n when Double.isFinite(n) -> new BigDecimal(n.toString());
      case null, default -> null;
    };
  }

  private static String digitError(BigDecimal number, Limits limits) {
    BigDecimal stripped = number.stripTrailingZeros();
    long integerDigits = stripped.signum() == 0 ? 0
        : Math.max(0L, (long) stripped.precision() - stripped.scale());
    int fractionDigits = Math.max(0, stripped.scale());
    if (limits.integerDigits() != null && integerDigits > limits.integerDigits())
      return integerDigits + " integer digits, max " + limits.integerDigits();
    if (limits.fractionDigits() != null && fractionDigits > limits.fractionDigits())
      return fractionDigits + " decimals, max " + limits.fractionDigits();
    return null;
  }

  static int getIntegerDigits(SSFormattedTextField field) {
    return getDigits(field, true, NumberFormat::getMaximumIntegerDigits);
  }

  static int getFractionDigits(SSFormattedTextField field) {
    return getDigits(field, false, NumberFormat::getMaximumFractionDigits);
  }

  private static int getDigits(SSFormattedTextField field, boolean integer,
      ToIntFunction<NumberFormat> fallback) {
    AbstractFormatterFactory factory = field.getFormatterFactory();
    SsNumberFormatter formatter = editFormatter(factory);
    if (formatter == null)
      return getParameter(factory, fallback);
    Integer digits = integer ? formatter.getIntegerDigits() : formatter.getFractionDigits();
    if (digits == null) {
      Limits column = columnLimits(field);
      digits = integer ? column.integerDigits() : column.fractionDigits();
    }
    return digits == null ? -1 : digits;
  }

  // Update the existing SeeSaw factory rather than replacing it: this retains
  // caller-provided locale, formatters and the other digit limit.
  static boolean setDigits(SSFormattedTextField field, boolean integer, int digits) {
    if (!(field.getFormatterFactory() instanceof DefaultFormatterFactory factory)
        || editFormatter(factory) == null)
      return false;
    Integer limit = digits < 0 ? null : digits;
    forEachNumberFormatter(factory, formatter -> {
      if (integer)
        formatter.setIntegerDigits(limit);
      else
        formatter.setFractionDigits(limit);
    });
    applyDigits(field);
    field.decorate();
    return true;
  }

  private static void forEachNumberFormatter(DefaultFormatterFactory factory,
      Consumer<SsNumberFormatter> action) {
    for (AbstractFormatter formatter : new AbstractFormatter[] {
        factory.getEditFormatter(), factory.getDisplayFormatter(), factory.getDefaultFormatter()}) {
      if (formatter instanceof SsNumberFormatter numberFormatter)
        action.accept(numberFormatter);
    }
  }

  private static DecimalFormat decimalFormat(AbstractFormatter formatter) {
    return formatter instanceof NumberFormatter number
        && number.getFormat() instanceof DecimalFormat decimal ? decimal : null;
  }

  // Apply the same edit/display distinction as SeeSaw NumberField. Plain Swing
  // custom formatters are left alone. Integer formatters already have their
  // own integer-only parsing/display behavior.
  static void applyDigits(SSFormattedTextField field) {
    if (field instanceof SSIntegerField
        || !(field.getFormatterFactory() instanceof DefaultFormatterFactory factory)
        || editFormatter(factory) == null)
      return;
    Limits app = applicationLimits(field);
    Limits column = columnLimits(field);
    Integer fraction = app.fractionDigits() != null
        ? app.fractionDigits() : column.fractionDigits();
    DecimalFormat edit = decimalFormat(factory.getEditFormatter());
    DecimalFormat display = decimalFormat(factory.getDisplayFormatter());
    boolean currency = field instanceof SSCurrencyField;
    if (edit != null) {
      edit.setMinimumFractionDigits(currency
          ? currencyDigits(display != null ? display : edit, fraction) : 0);
      edit.setMaximumFractionDigits(NumberField.ALL_FRACTION_DIGITS);
    }
    for (AbstractFormatter formatter : new AbstractFormatter[] {
        factory.getDisplayFormatter(), factory.getDefaultFormatter()}) {
      DecimalFormat format = decimalFormat(formatter);
      if (formatter instanceof SsNumberFormatter && format != null && format != edit) {
        Integer limit = app.fractionDigits() != null ? app.fractionDigits()
            : format.getMultiplier() == 1 ? column.fractionDigits() : null;
        format.setRoundingMode(RoundingMode.HALF_UP);
        int digits = currency ? currencyDigits(format, limit)
            : limit != null ? limit : NumberField.ALL_FRACTION_DIGITS;
        format.setMinimumFractionDigits(currency ? digits : 0);
        format.setMaximumFractionDigits(digits);
      }
    }
  }

  private static int currencyDigits(DecimalFormat format, Integer limit) {
    int digits = limit != null ? limit
        : format.getCurrency() != null ? format.getCurrency().getDefaultFractionDigits() : -1;
    return digits < 0 ? 2 : digits;
  }

  private static int getParameter(AbstractFormatterFactory factory, ToIntFunction<NumberFormat> parameter) {
    if (factory instanceof DefaultFormatterFactory defaults) {
      AbstractFormatter edit = defaults.getEditFormatter();
      if (edit == null)
        edit = defaults.getDefaultFormatter();
      if (edit instanceof NumberFormatter formatter
          && formatter.getFormat() instanceof NumberFormat format)
        return parameter.applyAsInt(format);
    }
    return -1;
  }
}
