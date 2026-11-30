/*
 * Copyright (C) 2026, Brian E. Pangburn & The Pangburn Group
 * SPDX-License-Identifier: BSD-3-Clause
 */
package com.nqadmin.swingset;

import java.awt.event.KeyEvent;
import javax.swing.SwingUtilities;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import com.nqadmin.swingset.utils.SSUtils;

import static org.junit.jupiter.api.Assertions.assertEquals;

@SuppressWarnings("deprecation")
class LegacyTextFieldMaskTest {
  @BeforeAll
  static void initializeSeeSawDefaults() {
    SSUtils.init();
  }

  @Test
  void decimalMaskTruncationKeepsCaretInsideDocument() throws Exception {
    SwingUtilities.invokeAndWait(() -> {
      SSTextField field = new SSTextField(SSTextField.DECIMAL, 2);
      field.setText("12.345");
      field.setCaretPosition(field.getText().length());
      KeyEvent event = new KeyEvent(field, KeyEvent.KEY_RELEASED, 0, 0,
          KeyEvent.VK_5, '5');
      for (var listener : field.getKeyListeners()) {
        listener.keyReleased(event);
      }
      assertEquals("12.34", field.getText());
      assertEquals(5, field.getCaretPosition());
    });
  }
}
