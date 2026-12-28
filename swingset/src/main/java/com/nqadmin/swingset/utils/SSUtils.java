/* *****************************************************************************
 * Copyright (C) 2021, Prasanth R. Pasala, Brian E. Pangburn, & The Pangburn Group
 * All rights reserved.
 *
 * Redistribution and use in source and binary forms, with or without
 * modification, are permitted provided that the following conditions are met:
 *
 * 1. Redistributions of source code must retain the above copyright notice,
 *    this list of conditions and the following disclaimer.
 *
 * 2. Redistributions in binary form must reproduce the above copyright notice,
 *    this list of conditions and the following disclaimer in the documentation
 *    and/or other materials provided with the distribution.
 *
 * 3. Neither the name of the copyright holder nor the names of its contributors
 *    may be used to endorse or promote products derived from this software
 *    without specific prior written permission.
 *
 * THIS SOFTWARE IS PROVIDED BY THE COPYRIGHT HOLDERS AND CONTRIBUTORS "AS IS"
 * AND ANY EXPRESS OR IMPLIED WARRANTIES, INCLUDING, BUT NOT LIMITED TO, THE
 * IMPLIED WARRANTIES OF MERCHANTABILITY AND FITNESS FOR A PARTICULAR PURPOSE
 * ARE DISCLAIMED. IN NO EVENT SHALL THE COPYRIGHT HOLDER OR CONTRIBUTORS BE
 * LIABLE FOR ANY DIRECT, INDIRECT, INCIDENTAL, SPECIAL, EXEMPLARY, OR
 * CONSEQUENTIAL DAMAGES (INCLUDING, BUT NOT LIMITED TO, PROCUREMENT OF
 * SUBSTITUTE GOODS OR SERVICES; LOSS OF USE, DATA, OR PROFITS; OR BUSINESS
 * INTERRUPTION) HOWEVER CAUSED AND ON ANY THEORY OF LIABILITY, WHETHER IN
 * CONTRACT, STRICT LIABILITY, OR TORT (INCLUDING NEGLIGENCE OR OTHERWISE)
 * ARISING IN ANY WAY OUT OF THE USE OF THIS SOFTWARE, EVEN IF ADVISED OF THE
 * POSSIBILITY OF SUCH DAMAGE.
 *
 * Contributors:
 *   Prasanth R. Pasala
 *   Brian E. Pangburn
 *   Diego Gil
 *   Man "Bee" Vo
 *   Ernie R. Rael
 * ****************************************************************************/
/* *****************************************************************************
 * The conditions in the above copyright notice apply to this copyright notice.
 * Additions and modifications made by Ernie R. Rael are
 * copyright (C) 2024-2026, Ernie R. Rael. All rights reserved.
 * ****************************************************************************/
package com.nqadmin.swingset.utils;

import java.awt.Container;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

import javax.sql.RowSet;
import javax.sql.rowset.CachedRowSet;
import javax.sql.rowset.JoinRowSet;

import dev.visdb.seesaw.datasources.DbSupport;
import dev.visdb.seesaw.datasources.products.DbSupportBase;
import dev.visdb.seesaw.datasources.products.DbSupportFactory;
import dev.visdb.seesaw.navigate.RowsModel;
import dev.visdb.seesaw.utils.SsComponent;
import dev.visdb.seesaw.utils.SsUtils;
import dev.visdb.seesaw.utils.SsUtils.KeyInfo;


/**
 * General.
 */
public class SSUtils {
  private SSUtils() {}

  /** Initialize the SwingSet runtime once, before creating Swing components. */
  public static void init() {
    dev.visdb.seesaw.SeeSaw.init();
  }

  /**
   * Configure database-specific support using an existing application connection.
   * Call after {@link #init()} and before constructing database-bound screens.
   * SeeSaw retains the connection for shared database operations; the application
   * owns its lifecycle. Individual RowSets still use their own connections.
   * A subsequent successful call replaces the current database support.
   * @param connection an open application connection
   * @throws SQLException if the connection is null, closed, cannot be inspected,
   *         or has no matching database-specific provider
   * @throws IllegalStateException if a provider rejects an unsupported server
   */
  public static void setDatabaseConnection(Connection connection) throws SQLException {
    if (connection == null || connection.isClosed()) {
      throw new SQLException("An open database connection is required.");
    }
    DbSupport support = DbSupportFactory.createDbSupport(connection);
    if (support == null || support.getClass() == DbSupportBase.class) {
      throw new SQLException("No database-specific SeeSaw support for "
          + connection.getMetaData().getDatabaseProductName()
          + "; check the DbSupport provider and classpath.");
    }
    setOption(DbSupport.class, support);
  }

  /** Configure the decorator style before constructing screens. */
  public enum DecoratorStyle { BORDER, BACKGROUND, SIMPLE_VALIDATION }

  public static void setDecoratorStyle(DecoratorStyle style) {
    dev.visdb.seesaw.utils.Globals.setOption(
        dev.visdb.seesaw.decorators.Decorator.DecoratorStyle.class,
        switch (style) {
          case BORDER -> dev.visdb.seesaw.decorators.Decorator.DecoratorStyle.BORDER;
          case BACKGROUND -> dev.visdb.seesaw.decorators.Decorator.DecoratorStyle.BACKGROUND;
          case SIMPLE_VALIDATION -> dev.visdb.seesaw.contrib.simplevalidation.SVUtils.SIMPLE_VALIDATION;
        });
  }

  /** Set a runtime option shared by SwingSet and its underlying implementation. */
  public static <T> void setOption(Class<T> type, T value) {
    dev.visdb.seesaw.utils.Globals.setOption(type, value);
  }

  /** Read a runtime option. */
  public static <T> T getOption(Class<T> type) {
    return dev.visdb.seesaw.utils.Globals.getOption(type);
  }

  /** Component states used when choosing custom border colors. */
  public enum BorderState { CLEAN, FOCUSED_CLEAN, MODIFIED, FOCUSED_MODIFIED, ERROR, FOCUSED_ERROR }

  public static void setBorderColors(java.util.function.Function<BorderState, java.awt.Color> colors) {
    dev.visdb.seesaw.utils.Globals.setOption(
        dev.visdb.seesaw.decorators.BorderDecorator.BorderDecoratorPaint.class,
        new dev.visdb.seesaw.decorators.BorderDecorator.BorderDecoratorPaint() {
          @Override
          public java.awt.Color getBorderColor(dev.visdb.seesaw.decorators.ComponentState state) {
            return colors.apply(BorderState.valueOf(state.name()));
          }
        });
  }

  public static void resetBorderColors() {
    dev.visdb.seesaw.utils.Globals.setOption(
        dev.visdb.seesaw.decorators.BorderDecorator.BorderDecoratorPaint.class,
        new dev.visdb.seesaw.decorators.BorderDecorator.BorderDecoratorPaint());
  }

  public static void addTextValidation(org.netbeans.validation.api.ui.ValidationGroup group,
      com.nqadmin.swingset.SSTextField field, String name) {
    group.addItem(dev.visdb.seesaw.contrib.simplevalidation.SVUtils.setTextDecorator(field, name), false);
  }

  public static void enableDebugBaseComponentValidation() {
    dev.visdb.seesaw.utils.Globals.setOption(
        dev.visdb.seesaw.SsTextField.DebugBaseComponentValidate.class,
        new dev.visdb.seesaw.SsTextField.DebugBaseComponentValidate() {});
  }

  public static void setSimpleValidationBorderEnabled(boolean enabled) {
    dev.visdb.seesaw.utils.Globals.setOption(
        dev.visdb.seesaw.contrib.simplevalidation.SVUtils.SimpleValidationBorderEnable.class,
        new dev.visdb.seesaw.contrib.simplevalidation.SVUtils.SimpleValidationBorderEnable(enabled));
  }

  /** Wrap a screen in the configured component decorator panel. */
  public static javax.swing.JPanel createDecoratorPanel(java.awt.Component uiPanel) {
    return SsUtils.createDecoratorPanel(uiPanel);
  }

  /** Return the UI panel wrapped by a decorator panel, or null if not recognized. */
  public static javax.swing.JPanel getInnerComponent(java.awt.Component decoratorPanel) {
    return SsUtils.getInnerComponent(decoratorPanel);
  }

  /**
   * Temporary for hiding SsCommon; used from SsDBComboBox.
   * @param comp component to update
   */
  public static void updateSsComponent_HACK(SsComponent comp) {
    SsUtils.updateSsComponent_HACK(comp);
  }

  /**
   * Use this if you want a 1-1 correspondence between {@code RowSet} and {@code RowsModel};
   * for 1-1 only this method should be used.
   * If an existing RowsModel for the RowSet is
   * not found, a new RowsModel is created.
   * If {@link RowsModel#create(javax.sql.RowSet) }
   * is used multiple RowsModel can be created for the same RowSet;
   * and see {@link RowsModel#getActiveRowModels(javax.sql.RowSet) }
   * <p>
   * Can also use as a transition aid to RowsModel.
   * @param rs
   * @return
   */
  // TODO: could throw exception if more than one model for specified RowSet.
  public static RowsModel findRowsModel(RowSet rs) {
    return SsUtils.findRowsModel(rs);
  }

  /**
   * Check if the SsComponent's listener is added for debug/logging.
   * @param comp
   * @return true if the listener is added
   */
  public static boolean isSsComponentListenerAddedDebug(SsComponent comp) {
    return SsUtils.isSsComponentListenerAddedDebug(comp);
  }

  /** Put this in the global lookup to create debug row set listeners */
  public static class DebugRowSetListenerFlag {}


  /**
   * Notify the user of something...
   */
  // TODO: add option to flash window/panel...
  public static void beep() {
    SsUtils.beep();
  }

  /**
   * Get the size of a map taking into account possible weak keys.
   *
   * @param map get size of this map
   * @return map size
   */
  @SuppressWarnings("null")
  public static int size(Map<?, ?> map) {
    return SsUtils.size(map);
  }

  /**
   * Returns the lookup's current DbSupport.
   * Very fast; it listens.
   * @return DbSupport
   */
  public static DbSupport dbSupport() {
    return SsUtils.dbSupport();
  }

  /**
   * Setup a {@linkplain CachedRowSet}'s primary keys, use the component's
   * row set to get the database table's keys.
   * If not a CachedRowSet or the key is already set, do nothing.
   * Note a JoinRowSet is skipped; only want to set keys for single table.
   * @param comp component
   */
  // TODO: Could have an array of primary keys, one entry per column.
  //		 Could this be needed for joins?
  public static void setupDefaultPrimaryKeys(SsComponent comp) {
    RowSet rowSet = comp.getRowSet();
    if (rowSet instanceof CachedRowSet && !(rowSet instanceof JoinRowSet)) {
      SsUtils.setupDefaultPrimaryKeys(comp);
    }
  }

  // TODO: keys: should spec catalog/schema?
  /**
   * @param dbMetaData
   * @param catalog
   * @param schema
   * @param tableName
   * @return
   * @throws SQLException
   */
  public static List<KeyInfo> getPrimaryKeyInfoForTable(DatabaseMetaData dbMetaData, String catalog,
                                                        String schema, String tableName)
      throws SQLException {
    return SsUtils.getPrimaryKeyInfoForTable(dbMetaData, catalog, schema, tableName);
  }

  /**
   *
   * @param rs
   * @param columnName
   * @return
   * @throws SQLException
   */

  public static List<KeyInfo> getPrimaryKeyInfoForTable(RowSet rs, String columnName)
      throws SQLException {
    return getPrimaryKeyInfoForTable(rs, rs.findColumn(columnName));
  }
  /**
   * Find {@link KeyInfo} for table associated with the specified column.
   * Use the registered database provider to resolve the column's source table
   * (including PostgreSQL base-table metadata), then query its primary key.
   * If the driver cannot identify the source table, return an empty list rather
   * than guessing. Use the DatabaseMetaData overload with an explicit table
   * in that case.
   * @param rs
   * @param colIdx
   * @return
   * @throws SQLException
   */
  public static List<KeyInfo> getPrimaryKeyInfoForTable(RowSet rs, int colIdx) throws SQLException {
    DbSupport support = dbSupport();
    if (!support.reportsTableNames()) {
      return List.of();
    }
    var source = support.tableColumn(rs.getMetaData(), colIdx);
    if (source.isEmpty()) {
      return List.of();
    }
    var table = source.get();
    return support.runWithConnection(conn -> getPrimaryKeyInfoForTable(
        conn.getMetaData(), table.catalog(), table.schema(), table.table()));
  }

  ////////////////////////////////////////////////////////////////////////////
  //
  // Debug Support
  //

  /**
   * This is for toString() of an SsComponent, rather than the JComponents string.
   * @param comp string for this
   * @return string from component
   */
  public static String ssComponentToString(SsComponent comp) {
    return SsUtils.ssComponentToString(comp);
  }

  /**
   * Return a unique name for an Object, for example "String@89AB".
   * Name is SimpleClassName followed by identityHashCode in hex.
   * Used primarily for debug messages.
   * @param o The Object
   * @return unique name for the object or "null"
   */
  // TODO: put this in utils/SsUtil
  public static String objectID(Object o) {
    return SsUtils.objectID(o);
  }

  /**
   * Return the name of the table where column 1 came from.
   * @param rs
   * @return
   */
  public static String tableName(RowSet rs) {
    return SsUtils.tableName(rs);
  }
  /**
   * @return true if junit is running.
   */
  public static boolean isJunit() {
    return SsUtils.isJunit();
  }

  /** Set when junit tests set up a logger. */
  public static String JUNIT_TEST_LOGGING = SsUtils.JUNIT_TEST_LOGGING;

  /**
   * true if in JUnit and NOT using JUnit logging
   * @return
   */
  public static boolean isJunitPrint() {
    return SsUtils.isJunitPrint();
  }
}
