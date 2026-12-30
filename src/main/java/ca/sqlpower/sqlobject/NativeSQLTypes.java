/*
 * Copyright (c) 2010, SQL Power Group Inc.
 *
 * This file is part of SQL Power Library.
 *
 * SQL Power Library is free software; you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation; either version 3 of the License, or
 * (at your option) any later version.
 *
 * SQL Power Library is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>. 
 */

package ca.sqlpower.sqlobject;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Knows which data types belong to each database platform, in the order in
 * which a user expects to see them (text, numbers, dates, the rest).
 * <p>
 * Most of the types in the lists are the standard JDBC ones, that have a
 * different physical name on each platform. The others, for example INTERVAL or
 * JSONB, only exist on some platforms: see {@link #isNative(UserDefinedSQLType)}.
 * They all are defined in default_database_types.ini, which also says what the
 * equivalent is on the platforms that don't have them.
 */
public final class NativeSQLTypes {

    /** The UUIDs of the types that only exist on some platforms start with this. */
    private static final String UUID_PREFIX = "a11e5c0d-0000-4000-8000-";

    /** The names of the types of each platform. */
    private static final Map<String, List<String>> TYPES = new HashMap<String, List<String>>();

    static {
        put("Oracle 8i",
                "VARCHAR", "CHAR", "NVARCHAR", "NCHAR", "CLOB", "NCLOB", "LONGVARCHAR",
                "DECIMAL", "FLOAT", "DATE",
                "BLOB", "BINARY", "LONGVARBINARY", "BFILE", "ROWID");
        String[] oracle = {
                "VARCHAR", "CHAR", "NVARCHAR", "NCHAR", "CLOB", "NCLOB",
                "DECIMAL", "FLOAT", "BINARY_FLOAT", "BINARY_DOUBLE",
                "DATE", "TIMESTAMP", "TIMESTAMP WITH TIME ZONE", "TIMESTAMP WITH LOCAL TIME ZONE",
                "INTERVAL YEAR TO MONTH", "INTERVAL DAY TO SECOND",
                "BLOB", "BINARY", "BFILE", "ROWID", "SQLXML", "GEOMETRY" };
        put("Oracle 9i", oracle);
        put("Oracle 10g", oracle);
        put("Oracle 11g", oracle);
        put("Oracle 12c+", oracle);
        put("PostgreSQL",
                "VARCHAR", "CHAR", "CLOB",
                "SMALLINT", "INTEGER", "BIGINT", "DECIMAL", "REAL", "DOUBLE", "MONEY", "BOOLEAN",
                "DATE", "TIME", "TIME WITH TIME ZONE", "TIMESTAMP", "TIMESTAMP WITH TIME ZONE", "INTERVAL",
                "UUID", "JSON", "JSONB", "SQLXML", "BLOB", "BIT", "VARBIT",
                "INET", "CIDR", "MACADDR", "POINT", "TSVECTOR");
        put("MySQL",
                "VARCHAR", "CHAR", "TINYTEXT", "LONGVARCHAR", "MEDIUMTEXT", "CLOB",
                "TINYINT", "SMALLINT", "MEDIUMINT", "INTEGER", "BIGINT", "DECIMAL", "FLOAT4", "DOUBLE", "BOOLEAN",
                "DATE", "TIME", "TIMESTAMP", "MYSQL_TIMESTAMP", "YEAR",
                "JSON", "BINARY", "VARBINARY", "TINYBLOB", "MEDIUMBLOB", "BLOB", "POINT", "GEOMETRY");
        put("SQL Server 2000",
                "VARCHAR", "CHAR", "NVARCHAR", "NCHAR", "CLOB", "NCLOB",
                "TINYINT", "SMALLINT", "INTEGER", "BIGINT", "DECIMAL", "NUMERIC", "MONEY", "SMALLMONEY",
                "DOUBLE", "FLOAT", "BIT", "DATETIME", "SMALLDATETIME",
                "BINARY", "VARBINARY", "BLOB", "UUID", "SQL_VARIANT");
        String[] sqlServer = {
                "VARCHAR", "CHAR", "NVARCHAR", "NCHAR", "CLOB", "NCLOB",
                "TINYINT", "SMALLINT", "INTEGER", "BIGINT", "DECIMAL", "NUMERIC", "MONEY", "SMALLMONEY",
                "DOUBLE", "FLOAT", "BIT", "DATETIME", "SMALLDATETIME",
                "BINARY", "VARBINARY", "BLOB", "UUID", "SQLXML", "ROWVERSION", "SQL_VARIANT" };
        put("SQL Server 2005", sqlServer);
        put("SQL Server 2008", sqlServer);
        put("SQL Server (jTDS)", sqlServer);
        put("SQL Server 2012+",
                "VARCHAR", "CHAR", "NVARCHAR", "NCHAR", "CLOB", "NCLOB",
                "TINYINT", "SMALLINT", "INTEGER", "BIGINT", "DECIMAL", "NUMERIC", "MONEY", "SMALLMONEY",
                "REAL", "DOUBLE", "BIT",
                "DATE", "TIME", "TIMESTAMP", "TIMESTAMP WITH TIME ZONE", "DATETIME", "SMALLDATETIME",
                "BINARY", "VARBINARY", "BLOB", "UUID", "SQLXML", "ROWVERSION",
                "HIERARCHYID", "GEOGRAPHY", "GEOMETRY", "SQL_VARIANT");
        put("DB2",
                "VARCHAR", "CHAR", "CLOB", "NVARCHAR", "NCHAR", "NCLOB",
                "SMALLINT", "INTEGER", "BIGINT", "DECIMAL", "FLOAT", "DOUBLE",
                "DATE", "TIME", "TIMESTAMP", "BLOB", "SQLXML");
        put("H2 Database",
                "VARCHAR", "CHAR", "LONGVARCHAR",
                "TINYINT", "SMALLINT", "INTEGER", "BIGINT", "DECIMAL", "REAL", "DOUBLE", "BOOLEAN",
                "DATE", "TIME", "TIMESTAMP", "TIMESTAMP WITH TIME ZONE",
                "BINARY", "VARBINARY", "LONGVARBINARY", "UUID", "JSON", "GEOMETRY");
        put("HSQLDB",
                "VARCHAR", "CHAR", "LONGVARCHAR",
                "TINYINT", "SMALLINT", "INTEGER", "BIGINT", "DECIMAL", "DOUBLE", "BOOLEAN",
                "DATE", "TIME", "TIMESTAMP", "TIMESTAMP WITH TIME ZONE",
                "BINARY", "VARBINARY", "LONGVARBINARY", "UUID");
    }

    private NativeSQLTypes() {
        // only static methods
    }

    private static void put(String platform, String... typeNames) {
        TYPES.put(platform, Collections.unmodifiableList(Arrays.asList(typeNames)));
    }

    /**
     * Returns true if it's known which types the given platform has.
     */
    public static boolean isKnownPlatform(String platform) {
        return TYPES.containsKey(platform);
    }

    /**
     * Returns true for the types that don't exist on all platforms, as opposed
     * to the standard JDBC types and to the ones defined by the user.
     */
    public static boolean isNative(UserDefinedSQLType type) {
        return type != null && type.getUUID() != null && type.getUUID().startsWith(UUID_PREFIX);
    }

    /**
     * Returns true if the type is one of those that the platform has.
     */
    public static boolean belongsTo(UserDefinedSQLType type, String platform) {
        List<String> names = TYPES.get(platform);
        return type != null && names != null && names.contains(type.getName());
    }

    /**
     * Returns those of the given types that the platform has, in the order in
     * which they should be displayed.
     * 
     * @return A new list. Empty if the platform isn't known.
     */
    public static List<UserDefinedSQLType> getTypes(String platform, Collection<UserDefinedSQLType> types) {
        List<UserDefinedSQLType> found = new ArrayList<UserDefinedSQLType>();
        List<String> names = TYPES.get(platform);
        if (names != null) {
            for (String name : names) {
                for (UserDefinedSQLType type : types) {
                    if (name.equals(type.getName())) {
                        found.add(type);
                        break;
                    }
                }
            }
        }
        return found;
    }
}
