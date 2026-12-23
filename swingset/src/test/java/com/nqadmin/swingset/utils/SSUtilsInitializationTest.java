/* SPDX-License-Identifier: BSD-3-Clause */
package com.nqadmin.swingset.utils;

import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.sql.SQLException;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class SSUtilsInitializationTest {
    @Test
    void initializationIsSafeToRepeat() {
        assertDoesNotThrow(SSUtils::init);
        assertDoesNotThrow(SSUtils::init);
    }

    @Test
    void connectionIsCheckedButNotOwnedOrModified() {
        Connection connection = connection(false);
        assertDoesNotThrow(() -> SSUtils.setDatabaseConnection(connection));
        assertThrows(SQLException.class, () -> SSUtils.setDatabaseConnection(null));
        assertThrows(SQLException.class, () -> SSUtils.setDatabaseConnection(connection(true)));
    }

    private static Connection connection(boolean closed) {
        return (Connection) Proxy.newProxyInstance(Connection.class.getClassLoader(),
                new Class<?>[] { Connection.class }, (proxy, method, args) -> {
                    if ("isClosed".equals(method.getName())) {
                        return closed;
                    }
                    throw new AssertionError("Unexpected connection operation: " + method.getName());
                });
    }
}
