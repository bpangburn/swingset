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
package com.nqadmin.swingset;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.lang.reflect.Proxy;
import java.sql.SQLException;
import java.sql.Types;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import javax.sql.RowSet;
import javax.sql.rowset.RowSetMetaDataImpl;

import org.junit.jupiter.api.Test;

/** Regression coverage for JDBC REAL columns (issue #223). */
class SSTableModelRealTest {

	@Test
	void readsRealValuesAndPreservesExistingFloatAndDoubleMappings() throws SQLException {
		final Fixture fixture = new Fixture(Types.REAL, Types.REAL, Types.FLOAT, Types.DOUBLE);
		fixture.values[0] = Float.valueOf(-1.25f);
		fixture.values[1] = null;
		fixture.values[2] = Float.valueOf(2.5f);
		fixture.values[3] = Double.valueOf(3.75);

		assertEquals(Float.class, fixture.model.getColumnClass(0));
		assertEquals(Float.class, fixture.model.getColumnClass(1));
		assertEquals(Float.class, fixture.model.getColumnClass(2));
		assertEquals(Double.class, fixture.model.getColumnClass(3));
		assertEquals(Float.valueOf(-1.25f), fixture.model.getValueAt(0, 0));
		assertNull(fixture.model.getValueAt(0, 1));
		assertEquals(Float.valueOf(2.5f), fixture.model.getValueAt(0, 2));
		assertEquals(Double.valueOf(3.75), fixture.model.getValueAt(0, 3));
	}

	@Test
	void updatesExistingRealCellUsingUpdateFloat() throws SQLException {
		final Fixture fixture = new Fixture(Types.REAL);
		fixture.model.setValueAt(Float.valueOf(-4.5f), 0, 0);

		assertEquals(Arrays.asList(1), fixture.floatUpdates);
		assertEquals(1, fixture.updateRows);
		assertEquals(Float.valueOf(-4.5f), fixture.model.getValueAt(0, 0));
	}

	@Test
	void insertsRealCellWithRealDefaultAndGeneratedKey() throws SQLException {
		final Fixture fixture = new Fixture(Types.REAL, Types.REAL, Types.REAL);
		fixture.model.setDefaultValues(new int[] {1}, new Object[] {Float.valueOf(2.5f)});
		fixture.model.setPrimaryColumn(2);
		fixture.model.setSSDataValue(() -> Float.valueOf(3.75f));

		assertEquals(2, fixture.model.getRowCount());
		fixture.model.setValueAt(Float.valueOf(1.25f), 1, 0);

		assertEquals(Arrays.asList(2, 3, 1), fixture.floatUpdates);
		assertEquals(1, fixture.insertRows);
		assertEquals(3, fixture.model.getRowCount());
		assertEquals(Float.valueOf(1.25f), fixture.values[0]);
		assertEquals(Float.valueOf(2.5f), fixture.values[1]);
		assertEquals(Float.valueOf(3.75f), fixture.values[2]);
	}

	/** Minimal RowSet double for checking the model's typed JDBC calls without a driver. */
	private static class Fixture {
		final Object[] values;
		final List<Integer> floatUpdates = new ArrayList<>();
		final SSTableModel model;
		int updateRows;
		int insertRows;

		Fixture(final int... types) throws SQLException {
			values = new Object[types.length];
			final RowSetMetaDataImpl metadata = new RowSetMetaDataImpl();
			metadata.setColumnCount(types.length);
			for (int i = 0; i < types.length; i++) {
				metadata.setColumnType(i + 1, types[i]);
			}

			final RowSet rowSet = (RowSet) Proxy.newProxyInstance(
					RowSet.class.getClassLoader(), new Class<?>[] {RowSet.class},
					(proxy, method, args) -> {
						switch (method.getName()) {
						case "getMetaData":
							return metadata;
						case "last":
						case "first":
						case "absolute":
							return true;
						case "getRow":
							return 1;
						case "getObject":
							return values[(Integer) args[0] - 1];
						case "getFloat":
							return ((Number) values[(Integer) args[0] - 1]).floatValue();
						case "getDouble":
							return ((Number) values[(Integer) args[0] - 1]).doubleValue();
						case "updateFloat":
							floatUpdates.add((Integer) args[0]);
							values[(Integer) args[0] - 1] = args[1];
							return null;
						case "updateRow":
							updateRows++;
							return null;
						case "insertRow":
							insertRows++;
							return null;
						case "moveToInsertRow":
						case "moveToCurrentRow":
						case "refreshRow":
							return null;
						default:
							throw new AssertionError("Unexpected RowSet call: " + method.getName());
						}
					});
			model = new SSTableModel(rowSet);
		}
	}
}
