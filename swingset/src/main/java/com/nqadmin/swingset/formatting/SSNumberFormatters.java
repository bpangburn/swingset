/*
 * Copyright (C) 2026, Brian E. Pangburn & The Pangburn Group
 * SPDX-License-Identifier: BSD-3-Clause
 */
package com.nqadmin.swingset.formatting;

import java.text.NumberFormat;
import java.util.function.ToIntFunction;

import javax.swing.JFormattedTextField.AbstractFormatterFactory;
import javax.swing.text.DefaultFormatterFactory;
import javax.swing.text.NumberFormatter;

import dev.visdb.seesaw.formatting.SsNumberFormatter;
import dev.visdb.seesaw.utils.SsComponent.ValidationCheck;

/** Reads the actual formatter settings instead of maintaining stale defaults. */
final class SSNumberFormatters {
  private SSNumberFormatters() {}

  // Shared compatibility behavior for fields that retain SSFormattedTextField
  // instead of extending Seesaw's NumberField hierarchy.
  static void cleanField(SSFormattedTextField field) {
    field.setValue(field.getAllowNull() ? null : Integer.valueOf(0));
  }

  static ValidationCheck validate(SSFormattedTextField field) {
    return ValidationCheck.errorUnless(field.getValue() != null || field.getAllowNull(),
        () -> field.getDisplayColumnName() + ": null not allowed");
  }

  static int getIntegerDigits(AbstractFormatterFactory factory) {
    return getDigits(factory, true, NumberFormat::getMaximumIntegerDigits);
  }

  static int getFractionDigits(AbstractFormatterFactory factory) {
    return getDigits(factory, false, NumberFormat::getMaximumFractionDigits);
  }

  private static int getDigits(AbstractFormatterFactory factory, boolean integer,
      ToIntFunction<NumberFormat> fallback) {
    if (factory instanceof DefaultFormatterFactory defaults
        && defaults.getEditFormatter() instanceof SsNumberFormatter formatter) {
      Integer digits = integer ? formatter.getIntegerDigits() : formatter.getFractionDigits();
      return digits == null ? -1 : digits;
    }
    // A caller-supplied standard Swing formatter has no separate limit metadata.
    return getParameter(factory, fallback);
  }

  private static int getParameter(AbstractFormatterFactory factory, ToIntFunction<NumberFormat> parameter) {
    if (factory instanceof DefaultFormatterFactory defaults
        && defaults.getEditFormatter() instanceof NumberFormatter formatter
        && formatter.getFormat() instanceof NumberFormat format) {
      return parameter.applyAsInt(format);
    }
    return -1;
  }
}
