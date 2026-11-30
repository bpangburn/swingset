/*
 * Copyright (C) 2026, Brian E. Pangburn & The Pangburn Group
 * SPDX-License-Identifier: BSD-3-Clause
 */
package com.nqadmin.swingset;

import javax.swing.SwingUtilities;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import com.nqadmin.swingset.utils.SSUtils;

import static org.junit.jupiter.api.Assertions.*;

class LegacyOptionContractTest {
  @BeforeAll
  static void initializeSeeSawDefaults() {
    SSUtils.init();
  }

  @Test
  void comboArrayOverloadsRetainSwingSet4ReturnAndFailureContracts() throws Exception {
    SwingUtilities.invokeAndWait(() -> {
      for (boolean glazed : new boolean[] {false, true}) {
        SSComboBox combo = new SSComboBox(glazed);
        assertTrue(combo.setOptions(new String[] {"One", "Two"}, new int[] {5, 10}));
        combo.setSelectedMapping(10);
        assertEquals("Two", combo.getSelectedOption());

        assertThrows(IllegalArgumentException.class,
            () -> combo.setOptions(new String[] {"One", "Two"}, new int[] {5}));
        assertThrows(NullPointerException.class,
            () -> combo.setOptions((String[]) null, new int[] {5}));

        assertTrue(combo.setOptions(new String[] {"Zero", "One"}, null));
        combo.setSelectedMapping(1);
        assertEquals("One", combo.getSelectedOption());
      }
    });
  }

  @Test
  void listArrayOverloadsRetainSwingSet4ReturnAndFailureContracts() throws Exception {
    SwingUtilities.invokeAndWait(() -> {
      SSList list = new SSList();
      assertTrue(list.setOptions(new String[] {"One", "Two"}, new Integer[] {5, 10}));
      list.setSelectedValues(new Object[] {10});
      assertArrayEquals(new Object[] {10}, list.getSelectedValues());

      assertThrows(IllegalArgumentException.class,
          () -> list.setOptions(new String[] {"One", "Two"}, new Integer[] {5}));
      assertThrows(NullPointerException.class,
          () -> list.setOptions((String[]) null, new Integer[] {5}));

      assertTrue(list.setOptions(new String[] {"Zero", "One"}, null));
      list.setSelectedValues(new Object[] {1});
      assertArrayEquals(new Object[] {1}, list.getSelectedValues());
    });
  }
}
