/*******************************************************************************
 * Copyright (C) 2003-2021, Prasanth R. Pasala, Brian E. Pangburn, & The Pangburn Group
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
 ******************************************************************************/
/* *****************************************************************************
 * The conditions in the above copyright notice apply to this copyright notice.
 * Additions and modifications made by Ernie R. Rael are
 * copyright (C) 2026, Ernie R. Rael. All rights reserved.
 * ****************************************************************************/
package com.nqadmin.swingset;

import java.sql.SQLException;

import javax.sql.RowSet;
import javax.sql.rowset.JdbcRowSet;

import dev.visdb.seesaw.navigate.RowsModel;
import dev.visdb.seesaw.table.SsDataGridAdapter;
import dev.visdb.seesaw.table.SsDataGridHandler;
import dev.visdb.seesaw.table.SsTableModel;

/**
 * See {@link SsTableModel}.
 */
@SuppressWarnings("serial")
public class SSTableModel extends SsTableModel {
  private transient RowSet rows;
  private final transient SsDataGridHandler defaultHandler = new SsDataGridAdapter() {
    @Override
    public void performPostInsertOps(int row) {
      // Some connected RowSets (including H2) do not see their own inserts.
      // Never re-execute a disconnected RowSet or discard its pending edits.
      if (rows instanceof JdbcRowSet jdbc) {
        try {
          if (!jdbc.absolute(row + 1))
            jdbc.execute();
        } catch (SQLException ex) {
          // The insert already succeeded. Do not prompt the caller to retry it.
          System.getLogger(SSTableModel.class.getName()).log(System.Logger.Level.ERROR,
              "Row inserted, but the grid could not refresh its query.", ex);
        }
      }
    }
  };

  /** SwingSet 4 applications can insert without registering a handler. */
  public SSTableModel() {
    super.setSsDataGridHandler(defaultHandler);
  }

  /** Keep the default handler bound to the same RowSet as the table. */
  @Override
  public void setRowsModel(RowsModel model) {
    rows = model.getRowSet();
    super.setRowsModel(model);
  }

  /**
   * Install an application handler or restore the legacy default with null.
   * Custom handlers are responsible for refreshing their own query after insertion.
   */
  @Override
  public void setSsDataGridHandler(SsDataGridHandler handler) {
    super.setSsDataGridHandler(handler == null ? defaultHandler : handler);
  }

  /** SwingSet 4 spelling of {@link #setSsDataGridHandler}. */
  public void setSSDataGridHandler(SSDataGridHandler dataGridHandler) {
    setSsDataGridHandler(dataGridHandler);
  }
}
