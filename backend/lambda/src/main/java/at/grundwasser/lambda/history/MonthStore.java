package at.grundwasser.lambda.history;

import at.grundwasser.importer.Observation;
import java.time.format.DateTimeFormatterBuilder;
import java.util.*;
import java.util.function.Consumer;
import software.amazon.awssdk.services.dynamodb.model.*;
import static software.amazon.awssdk.services.dynamodb.model.AttributeValue.*;

record MonthStore(String table, Consumer<PutItemRequest> put) {
    // Fixed precision keeps lexical comparison chronological even for fractional seconds.
    static final java.time.format.DateTimeFormatter UTC = new DateTimeFormatterBuilder().appendInstant(9).toFormatter();

    String write(Observation row, String hash, String manifest) {
        var item = new HashMap<String, AttributeValue>();
        item.put("series",fromS(row.key().station()+"#MONTH"));
        item.put("time",fromS(row.key().time().toString()));
        item.put("updated",fromS(UTC.format(row.retrieved())));
        item.put("source",fromS("eHYD"));
        item.put("unit",fromS("m ü.A."));
        item.put("status",fromS(row.status()));
        item.put("sha256",fromS(hash));
        item.put("manifest",fromS(manifest));
        item.put("quality",fromS(row.value()==null ? "GAP" : "SOURCE"));
        if (row.value()!=null) item.put("value",fromN(row.value().toPlainString()));
        try {
            put.accept(PutItemRequest.builder().tableName(table).item(item)
                    .conditionExpression("attribute_not_exists(#s) OR #u < :new")
                    .expressionAttributeNames(Map.of("#s","series","#u","updated"))
                    .expressionAttributeValues(Map.of(":new",item.get("updated")))
                    .returnValuesOnConditionCheckFailure(ReturnValuesOnConditionCheckFailure.ALL_OLD).build());
            return "WRITTEN";
        } catch (ConditionalCheckFailedException e) {
            var old = e.item();
            if (!old.containsKey("updated")) throw e;
            if (!old.get("updated").equals(item.get("updated"))) return "OLDER";
            return item.get("sha256").equals(old.get("sha256")) ? "REPEAT" : "CONFLICT";
        }
    }
}
