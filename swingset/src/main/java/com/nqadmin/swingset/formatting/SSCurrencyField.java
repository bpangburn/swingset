/*
 * Copyright (C) 2003-2026, Prasanth R. Pasala, Brian E. Pangburn,
 * The Pangburn Group, & Ernie R. Rael
 * SPDX-License-Identifier: BSD-3-Clause
 */
package com.nqadmin.swingset.formatting;

import java.util.Locale;

import javax.swing.JFormattedTextField.AbstractFormatterFactory;
import javax.swing.SwingConstants;

import dev.visdb.seesaw.formatting.SsCurrencyField;
import dev.visdb.seesaw.formatting.SsFormat;
import dev.visdb.seesaw.utils.SsComponent.ValidationCheck;

/** SwingSet 4 currency field backed by SeeSaw formatters. */
@SuppressWarnings("serial")
public class SSCurrencyField extends SSFormattedTextField {
  private Integer decimals;
  private Integer precision;
  private Locale editorLocale;
  private Locale displayLocale;

  /** Creates a currency field using default precision and locale. */
  public SSCurrencyField() {
    this(SsCurrencyField.createFormatterFactory(SsFormat.CUSTOM, null, null, null, null));
  }

  /** Creates a currency field with the supplied precision and decimals. */
  public SSCurrencyField(int precision, int decimals) {
    this(precision, decimals, null, null);
  }

  /** Creates a localized currency field. */
  public SSCurrencyField(
      int precision, int decimals, Locale editorLocale, Locale displayLocale) {
    this(SsCurrencyField.createFormatterFactory(
        SsFormat.CUSTOM, precision, decimals, editorLocale, displayLocale));
    this.precision = precision;
    this.decimals = decimals;
    this.editorLocale = editorLocale;
    this.displayLocale = displayLocale;
  }

  /** Creates a currency field using the supplied formatter factory. */
  public SSCurrencyField(AbstractFormatterFactory factory) {
    super(factory);
    super.setHorizontalAlignment(SwingConstants.RIGHT);
    SSNumberFormatters.applyDigits(this);
    super.setValue(Double.valueOf(0.0));
  }

  /** @return maximum fraction digits */
  public int getDecimals() {
    return SSNumberFormatters.getFractionDigits(this);
  }

  /** @return maximum integer digits */
  public int getPrecision() {
    return SSNumberFormatters.getIntegerDigits(this);
  }

  /** Sets maximum fraction digits. */
  public void setDecimals(int decimals) {
    if (!SSNumberFormatters.setDigits(this, false, decimals)) {
      this.decimals = decimals < 0 ? null : decimals;
      resetFormatterFactory();
    }
  }

  /** Sets maximum integer digits. */
  public void setPrecision(int precision) {
    if (!SSNumberFormatters.setDigits(this, true, precision)) {
      this.precision = precision < 0 ? null : precision;
      resetFormatterFactory();
    }
  }

  private void resetFormatterFactory() {
    super.setFormatterFactory(SsCurrencyField.createFormatterFactory(
        SsFormat.CUSTOM, precision, decimals, editorLocale, displayLocale));
    SSNumberFormatters.applyDigits(this);
    decorate();
  }

  /** Clear to null when allowed, otherwise to zero, as in SeeSaw NumberField. */
  @Override
  public void cleanField() {
    SSNumberFormatters.cleanField(this);
  }

  /** Reapply display formatting when the bound column metadata changes. */
  @Override
  public void metadataChange() {
    super.metadataChange();
    SSNumberFormatters.applyDigits(this);
  }

  /** Validate nullability and digit limits using SeeSaw's severity API. */
  @Override
  public ValidationCheck componentValidate() {
    ValidationCheck check = super.componentValidate();
    return check.isError() ? check : check.worse(SSNumberFormatters.validate(this));
  }
}
