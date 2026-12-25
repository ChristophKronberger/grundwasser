package at.grundwasser.lambda.history;

import at.grundwasser.importer.*;
import java.util.*;
import java.time.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import software.amazon.awssdk.services.dynamodb.model.*;

class MonthStoreTest {
    @Test void overlapAndCorrections() {
        var data = new HashMap<String, Map<String,AttributeValue>>();
        var store = new MonthStore("test", req -> {
            assertEquals("000001#MONTH",req.item().get("series").s());
            assertEquals("attribute_not_exists(#s) OR #u < :new",req.conditionExpression());
            var key = req.item().get("time").s();
            var old = data.get(key);
            if (old!=null && old.get("updated").s().compareTo(req.expressionAttributeValues().get(":new").s())>=0)
                throw ConditionalCheckFailedException.builder().item(old).build();
            data.put(key,req.item());
        });
        var rows = MonthlySeries.parse(HistoryImportTest.CSV.getBytes(),new Stations("000001"),Instant.EPOCH);
        for (var r : rows) assertEquals("WRITTEN",store.write(r,"a","manifest"));
        String jan = "2032-01-01T00:00";
        assertEquals("0",data.get(jan).get("value").n());
        assertEquals("REPEAT",store.write(rows.getFirst(),"a","manifest"));
        assertEquals("CONFLICT",store.write(rows.getFirst(),"b","manifest"));
        var gap = new Observation(rows.getFirst().key(),null,"gap",Instant.EPOCH.plusMillis(1));
        assertEquals("WRITTEN",store.write(gap,"b","manifest2"));
        assertEquals("OLDER",store.write(rows.getFirst(),"a","manifest"));
        assertFalse(data.get(jan).containsKey("value"));
        assertEquals("GAP",data.get(jan).get("quality").s());
        assertEquals(3,data.size());
        assertEquals("101.25",data.get("2032-03-01T00:00").get("value").n());
    }
}
