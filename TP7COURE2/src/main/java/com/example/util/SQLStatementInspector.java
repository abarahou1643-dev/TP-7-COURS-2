package com.example.util;

import org.hibernate.resource.jdbc.spi.StatementInspector;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class SQLStatementInspector implements StatementInspector {
    private static final Logger logger = LoggerFactory.getLogger(SQLStatementInspector.class);
    private static final ThreadLocal<Integer> queryCount = ThreadLocal.withInitial(() -> 0);

    @Override
    public String inspect(String sql) {
        incrementQueryCount();

        // Log de la requête SQL avec le compteur
        logger.info("SQL Query #{}: {}", queryCount.get(), sql);

        return sql;
    }

    public static void incrementQueryCount() {
        queryCount.set(queryCount.get() + 1);
    }

    public static int getQueryCount() {
        return queryCount.get();
    }

    public static void reset() {
        queryCount.set(0);
    }

    public static void printStatistics() {
        int count = getQueryCount();
        logger.info("SQL Statistics - Total Queries Executed: {}", count);
    }
}