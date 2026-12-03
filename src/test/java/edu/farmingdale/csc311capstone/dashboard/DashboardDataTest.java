package edu.farmingdale.csc311capstone.dashboard;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

import java.time.Duration;

class DashboardDataTest {
    @Test
    void noFakePlayerOrHistory() {
        var d = DashboardData.unavailable();
        assertTrue(d.player().isEmpty());
        assertTrue(d.history().isEmpty());
        assertTrue(d.rankings().isEmpty());
        assertFalse(d.historyAvailable());
        assertFalse(d.rankingsAvailable());
    }

    @Test
    void noMutableHistory() {
        assertThrows(
                UnsupportedOperationException.class,
                () -> DashboardData.unavailable().history().clear());
    }

    @Test
    void durationFormatsHoursAndMinutes() {
        assertEquals("2h 5m", DisplayFormats.duration(Duration.ofMinutes(125)));
        assertEquals("0m", DisplayFormats.duration(Duration.ZERO));
        assertEquals("—", DisplayFormats.duration(null));
    }

    @Test
    void statisticsUseStableNumberFormatting() {
        assertEquals("12,450", DisplayFormats.number(12450));
    }

    @Test
    void nonWinOutcomesArePreserved() {
        assertEquals("Time expired", DisplayFormats.outcome("Time expired"));
        assertEquals("Completed", DisplayFormats.outcome(null));
        assertEquals("Won", DisplayFormats.outcome("Won"));
    }

    @Test void identityUsesTheActualDatabasePrimaryKeyOrRemainsUnresolved() throws Exception {
        assertResolved(java.util.List.of("existingPlayerKey"),false,true);
        assertResolved(java.util.List.of(),false,false);
        assertResolved(java.util.List.of("keyA","keyB"),false,false);
        assertResolved(java.util.List.of("existingPlayerKey"),true,false);
    }
    private void assertResolved(java.util.List<String> keys,boolean duplicate,boolean verified)throws Exception {
        java.sql.DatabaseMetaData metadata=proxy(java.sql.DatabaseMetaData.class,(method,args)->
                method.equals("getPrimaryKeys")?rows(keys.stream().map(k->java.util.Map.of("COLUMN_NAME",k)).toList()):null);
        var row=java.util.Map.of("username","alpha","existingPlayerKey","fixture-existing-id");
        java.sql.PreparedStatement statement=proxy(java.sql.PreparedStatement.class,(method,args)->
                method.equals("executeQuery")?rows(duplicate?java.util.List.of(row,row):java.util.List.of(row)):null);
        java.sql.Connection connection=proxy(java.sql.Connection.class,(method,args)->switch(method){
            case "getMetaData"->metadata;case "getCatalog"->"fixture";case "prepareStatement"->statement;default->null;
        });
        var resolve=edu.farmingdale.csc311capstone.Database.DatabaseConnect.class
                .getDeclaredMethod("resolvePlayer",java.sql.Connection.class,String.class);resolve.setAccessible(true);
        var player=(edu.farmingdale.csc311capstone.GameResult.Player)resolve.invoke(null,connection,"alpha");
        assertEquals(verified?edu.farmingdale.csc311capstone.GameResult.Identity.VERIFIED:
                edu.farmingdale.csc311capstone.GameResult.Identity.UNRESOLVED,player.identity());
        assertEquals(verified?"fixture-existing-id":null,player.playerId());
    }
    private static java.sql.ResultSet rows(java.util.List<java.util.Map<String,String>> rows) {
        int[] index={-1};
        return proxy(java.sql.ResultSet.class,(method,args)->switch(method){
            case "next"->++index[0]<rows.size();case "getString"->rows.get(index[0]).get(args[0].toString());default->null;
        });
    }
    @SuppressWarnings("unchecked")
    private static <T>T proxy(Class<T> type,java.util.function.BiFunction<String,Object[],Object> handler) {
        return (T)java.lang.reflect.Proxy.newProxyInstance(type.getClassLoader(),new Class<?>[]{type},
                (instance,method,args)->handler.apply(method.getName(),args));
    }
}
