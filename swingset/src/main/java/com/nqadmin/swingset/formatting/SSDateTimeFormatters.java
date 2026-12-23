/*
 * Copyright (C) 2026, Brian E. Pangburn & The Pangburn Group
 * SPDX-License-Identifier: BSD-3-Clause
 */
package com.nqadmin.swingset.formatting;

import java.text.ParseException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import javax.swing.JFormattedTextField.AbstractFormatter;
import javax.swing.JFormattedTextField.AbstractFormatterFactory;
import javax.swing.text.DefaultFormatterFactory;

import dev.visdb.seesaw.datasources.DateTime;
import dev.visdb.seesaw.datasources.RSC;
import dev.visdb.seesaw.formatting.MaskFormatterFactory;
import dev.visdb.seesaw.formatting.MaskFormatterFactory.SSMaskFormatter;

/** Adapts SeeSaw's date validation to the legacy formatted-field hierarchy. */
final class SSDateTimeFormatters {
  private SSDateTimeFormatters() {}

  static DefaultFormatterFactory adapt(DefaultFormatterFactory factory) {
    if (!(factory instanceof MaskFormatterFactory source)
        || !(source.getDefaultFormatter() instanceof SSMaskFormatter formatter)) {
      return factory;
    }

    // SeeSaw's stock validator requires instanceof DateTimeField. These wrappers
    // deliberately retain SSFormattedTextField as their common legacy base.
    return new MaskFormatterFactory.Builder<>(formatter.getMask())
        .ssFormat(source.getSSFormat())
        .converter(new LegacyConverter(formatter.getConverter()))
        .validCharacters(formatter.getValidCharacters())
        .placeholderCharacter(formatter.getPlaceholderCharacter())
        .valueContainsLiterals(formatter.getValueContainsLiteralCharacters())
        .stringValidator(SSDateTimeFormatters::validate)
        .build();
  }

  // RowSet reads call setValue directly, bypassing stringToValue. Only adapt
  // our own factories so custom formatters can still work with java.time.
  static Object adaptValue(AbstractFormatterFactory factory, Object value) {
    return factory instanceof MaskFormatterFactory mask
        && mask.getConverter() instanceof LegacyConverter ? legacyValue(value) : value;
  }

  private static Object legacyValue(Object value) {
    return switch (value) {
      case LocalDate date -> java.sql.Date.valueOf(date);
      case LocalDateTime timestamp -> java.sql.Timestamp.valueOf(timestamp);
      case null, default -> value;
    };
  }

  /** Keep SeeSaw's strict parsing and return SwingSet 4 Date-compatible values. */
  @SuppressWarnings("serial")
  private static final class LegacyConverter extends AbstractFormatter {
    private final AbstractFormatter delegate;

    LegacyConverter(AbstractFormatter delegate) {
      this.delegate = delegate;
    }

    @Override
    public Object stringToValue(String text) throws ParseException {
      return legacyValue(delegate.stringToValue(text));
    }

    @Override
    public String valueToString(Object value) throws ParseException {
      return delegate.valueToString(value);
    }
  }

  private static boolean validate(List<String> strings, RSC component) {
    if (!(component instanceof SSFormattedTextField field)) {
      return false;
    }
    if (!DateTime.isHandledDateTimeComp(component)) {
      // Unbound fields have already been checked by the strict converter.
      return true;
    }
    if (!field.containsUserText() && DateTime.dateTimeColumnValidate("", component)) {
      return true;
    }
    return strings.stream().anyMatch(text -> DateTime.dateTimeColumnValidate(text, component));
  }
}
