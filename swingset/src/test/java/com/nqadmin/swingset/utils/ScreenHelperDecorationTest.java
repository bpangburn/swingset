/*
 * Copyright (C) 2026, Brian E. Pangburn & The Pangburn Group
 * SPDX-License-Identifier: BSD-3-Clause
 */
package com.nqadmin.swingset.utils;

import static org.junit.jupiter.api.Assertions.*;

import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import dev.visdb.seesaw.decorators.Decorator.DecoratorStyle;
import dev.visdb.seesaw.utils.Globals;
import dev.visdb.seesaw.utils.SsUtils;

class ScreenHelperDecorationTest {
  @BeforeAll
  static void initialize() {
    SSUtils.init();
  }

  @Test
  void registrationPreservesLayoutAndDoesNotNestPanels() throws Exception {
    SwingUtilities.invokeAndWait(() -> {
      var previous = Globals.getOption(DecoratorStyle.class);
      try {
        for (var style : new SSUtils.DecoratorStyle[] {
            SSUtils.DecoratorStyle.BORDER, SSUtils.DecoratorStyle.BACKGROUND}) {
          SSUtils.setDecoratorStyle(style);
          var layout = new GridBagLayout();
          var panel = new JPanel(layout);
          var field = new JTextField();
          var constraints = new GridBagConstraints();
          constraints.gridx = 2;
          assertTrue(SSScreenHelperCommon.registerDecoratorPanel(panel));
          panel.add(field, constraints);
          assertSame(panel, SsUtils.findDecoratorPanel(field));
          assertTrue(SSScreenHelperCommon.registerDecoratorPanel(panel));
          assertSame(panel, field.getParent());
          assertSame(layout, panel.getLayout());
          assertEquals(2, layout.getConstraints(field).gridx);
          assertEquals(1, panel.getComponentCount());

          var nested = new JPanel();
          panel.add(nested);
          assertTrue(SSScreenHelperCommon.registerDecoratorPanel(nested));
          var nestedField = new JTextField();
          nested.add(nestedField);
          assertSame(panel, SsUtils.findDecoratorPanel(nestedField));
        }
      } finally {
        Globals.setOption(DecoratorStyle.class, previous);
      }
    });
  }
}
