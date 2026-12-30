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

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.sql.Types;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import junit.framework.TestCase;
import ca.sqlpower.sql.JDBCDataSourceType;
import ca.sqlpower.sql.PlDotIni;
import ca.sqlpower.util.DefaultUserPrompterFactory;

public class NativeSQLTypesTest extends TestCase {

    private static final String[] PLATFORMS = { "Oracle 8i", "Oracle 9i", "Oracle 10g", "Oracle 11g", "Oracle 12c+",
        "PostgreSQL", "MySQL", "SQL Server 2000", "SQL Server 2005", "SQL Server 2008", "SQL Server (jTDS)",
        "SQL Server 2012+", "DB2", "H2 Database", "HSQLDB" };

    private PlDotIni ini;

    @Override
    protected void setUp() throws Exception {
        ini = new PlDotIni();
        ini.read(getClass().getResourceAsStream("/ca/sqlpower/sql/default_database_types.ini"));
    }

    public void testEveryPlatformHasItsTypes() {
        for (String platform : PLATFORMS) {
            boolean defined = false;
            for (JDBCDataSourceType type : ini.getDataSourceTypes()) defined |= platform.equals(type.getName());
            assertTrue(platform, defined);
            assertTrue(platform, NativeSQLTypes.isKnownPlatform(platform));
            Set<String> names = new HashSet<String>();
            List<UserDefinedSQLType> types = NativeSQLTypes.getTypes(platform, ini.getSQLTypes());
            for (UserDefinedSQLType type : types) {
                assertTrue(platform, NativeSQLTypes.belongsTo(type, platform));
                assertTrue(platform + " repeats " + type.getPhysicalName(platform), names.add(type.getPhysicalName(platform)));
            }
            assertTrue(platform + " " + names, names.size() >= 14);
        }
    }

    public void testListsOnlyHaveTypesThatExist() throws Exception {
        java.lang.reflect.Field field = NativeSQLTypes.class.getDeclaredField("TYPES");
        field.setAccessible(true);
        java.util.Map<?, ?> lists = (java.util.Map<?, ?>) field.get(null);
        assertEquals(PLATFORMS.length, lists.size());
        for (Object platform : lists.keySet()) {
            for (Object name : (List<?>) lists.get(platform)) {
                assertNotNull(platform + ": " + name, ini.getSQLType((String) name));
            }
        }
    }

    public void testPhysicalNames() {
        assertPhysicalName("VARCHAR2", "VARCHAR", "Oracle 12c+");
        assertPhysicalName("SDO_GEOMETRY", "GEOMETRY", "Oracle 12c+");
        assertPhysicalName("XMLTYPE", "SQLXML", "Oracle 10g");
        assertPhysicalName("TIMESTAMPTZ", "TIMESTAMP WITH TIME ZONE", "PostgreSQL");
        assertPhysicalName("JSONB", "JSONB", "PostgreSQL");
        assertPhysicalName("MEDIUMTEXT", "MEDIUMTEXT", "MySQL");
        assertPhysicalName("DOUBLE PRECISION", "FLOAT", "MySQL");
        assertPhysicalName("DATETIME2", "TIMESTAMP", "SQL Server 2012+");
        assertPhysicalName("DATE", "DATE", "SQL Server 2012+");
        assertPhysicalName("VARCHAR(MAX)", "CLOB", "SQL Server 2012+");
        assertPhysicalName("NTEXT", "NCLOB", "SQL Server 2005");
    }

    /**
     * When the database of a project changes, the types that only exist on the
     * old one have to become a type of the new one.
     */
    public void testNativeTypesHaveAnEquivalentOnOtherPlatforms() {
        assertPhysicalName("RAW(16)", "UUID", "Oracle 12c+");
        assertPhysicalName("CHAR(36)", "UUID", "MySQL");
        assertPhysicalName("UNIQUEIDENTIFIER", "UUID", "SQL Server 2012+");
        assertPhysicalName("CLOB", "JSONB", "Oracle 12c+");
        assertPhysicalName("REAL", "BINARY_FLOAT", "PostgreSQL");
        for (UserDefinedSQLType type : ini.getSQLTypes()) {
            if (!NativeSQLTypes.isNative(type)) continue;
            assertNotNull(type.getName(), type.getBasicType());
            assertNotNull(type.getName(), type.getDescription());
        }
    }

    public void testReverseEngineering() throws Exception {
        assertAssigned("JSONB", "jsonb", Types.OTHER, "PostgreSQL");
        assertAssigned("TIMESTAMP WITH TIME ZONE", "timestamptz", Types.TIMESTAMP, "PostgreSQL");
        assertAssigned("UUID", "uuid", Types.OTHER, "PostgreSQL");
        assertAssigned("UUID", "uniqueidentifier", Types.CHAR, "SQL Server 2012+");
        assertAssigned("DATETIME", "datetime", Types.TIMESTAMP, "SQL Server 2005");
        assertAssigned("TIMESTAMP WITH TIME ZONE", "TIMESTAMP(6) WITH TIME ZONE", -101, "Oracle 12c+");
        assertAssigned("INTERVAL DAY TO SECOND", "INTERVAL DAY(2) TO SECOND(6)", -104, "Oracle 12c+");
        assertAssigned("GEOMETRY", "MDSYS.SDO_GEOMETRY", Types.STRUCT, "Oracle 12c+");
        assertAssigned("MEDIUMTEXT", "MEDIUMTEXT", Types.LONGVARCHAR, "MySQL");
        assertAssigned("MYSQL_TIMESTAMP", "TIMESTAMP", Types.TIMESTAMP, "MySQL");
        // the same name in a database where it's not a special type
        assertAssigned("TIMESTAMP", "DATETIME", Types.TIMESTAMP, "MySQL");
        assertAssigned("TIMESTAMP", "TIMESTAMP", Types.TIMESTAMP, "Oracle 12c+");
        assertAssigned("VARCHAR", "VARCHAR2", Types.VARCHAR, "Oracle 12c+");
        assertAssigned("INTEGER", "int4", Types.INTEGER, "PostgreSQL");
        assertAssigned("DATE", "DATE", Types.TIMESTAMP, "Oracle 12c+");
    }

    /** Files saved by older versions have names that don't exist on their platform. */
    public void testOldMistakesInUserFileAreIgnored() throws Exception {
        String old = "[Database Types_1]\r\nName=MySQL\r\nca.sqlpower.sqlobject.SQLTypePhysicalProperties_0="
            + ini.getSQLType("FLOAT").getUUID() + ",DOUBLE PRECISIONS,NOT_APPLICABLE,NOT_APPLICABLE\r\n"
            + "ca.sqlpower.sqlobject.SQLTypePhysicalProperties_1="
            + ini.getSQLType("INTEGER").getUUID() + ",MYINT,NOT_APPLICABLE,NOT_APPLICABLE\r\n";
        ini.read(new ByteArrayInputStream(old.getBytes("ISO-8859-1")));
        assertPhysicalName("DOUBLE PRECISION", "FLOAT", "MySQL");
        assertPhysicalName("MYINT", "INTEGER", "MySQL"); // changes of the user still work
    }

    public void testSaveAndReload() throws Exception {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ini.write(out);
        PlDotIni copy = new PlDotIni();
        copy.read(new ByteArrayInputStream(out.toByteArray()));
        assertEquals(ini.getSQLTypes().size(), copy.getSQLTypes().size());
        for (UserDefinedSQLType type : ini.getSQLTypes()) {
            for (String platform : PLATFORMS) {
                UserDefinedSQLType other = copy.getSQLType(type.getName());
                assertEquals(type.getUUID(), other.getUUID());
                assertEquals(type.getPhysicalName(platform), other.getPhysicalName(platform));
                assertEquals(type.getPrecisionType(platform), other.getPrecisionType(platform));
            }
        }
    }

    private void assertPhysicalName(String expected, String type, String platform) {
        assertEquals(type + " on " + platform, expected, ini.getSQLType(type).getPhysicalName(platform));
    }

    private void assertAssigned(String expected, String nativeName, int jdbcType, String platform) throws Exception {
        SQLColumn column = new SQLColumn();
        column.setName("c");
        column.setType(jdbcType);
        column.setSourceDataTypeName(nativeName);
        SQLColumn.assignTypes(Collections.singletonList(column), ini, platform, new DefaultUserPrompterFactory());
        UserDefinedSQLType type = column.getUserDefinedSQLType().getUpstreamType();
        assertNotNull(nativeName + " on " + platform, type);
        assertEquals(nativeName + " on " + platform, expected, type.getName());
    }
}
