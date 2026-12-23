/*
 * Copyright (C) 2003-2026, Prasanth R. Pasala, Brian E. Pangburn,
 * The Pangburn Group, & Ernie R. Rael
 * SPDX-License-Identifier: BSD-3-Clause
 */
package com.nqadmin.swingset.formatting;

import javax.swing.JFormattedTextField.AbstractFormatterFactory;
import javax.swing.SwingConstants;

import dev.visdb.seesaw.formatting.SsFormat;
import dev.visdb.seesaw.formatting.SsNumericField;
import dev.visdb.seesaw.utils.SsComponent.ValidationCheck;

/** SwingSet 4 numeric field backed by SeeSaw formatters. */
@SuppressWarnings("serial")
public class SSNumericField extends SSFormattedTextField {
  private Integer decimals;
  private Integer precision;

  /** Creates a numeric field using default precision. */
  public SSNumericField() {
    this(SsNumericField.createFormatterFactory(SsFormat.CUSTOM, null, null));
  }

  /** Creates a numeric field with the supplied precision and decimals. */
  public SSNumericField(int precision, int decimals) {
    this(SsNumericField.createFormatterFactory(SsFormat.CUSTOM, precision, decimals));
    this.precision = precision;
    this.decimals = decimals;
  }

  /** Creates a numeric field using the supplied formatter factory. */
  public SSNumericField(AbstractFormatterFactory factory) {
    super(factory);
    super.setHorizontalAlignment(SwingConstants.RIGHT);
    SSNumberFormatters.applyDigits(this);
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
    super.setFormatterFactory(
        SsNumericField.createFormatterFactory(SsFormat.CUSTOM, precision, decimals));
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
